package com.qluasds.travelplanner.service.impl;

import cn.hutool.core.util.StrUtil;
import com.qluasds.travelplanner.agent.PlnnerManus;
import com.qluasds.travelplanner.agent.model.AgentState;
import com.qluasds.travelplanner.constant.ApiConstants;
import com.qluasds.travelplanner.domain.dto.ChatMessageDTO;
import com.qluasds.travelplanner.pojo.vo.AgentRequestVO;
import com.qluasds.travelplanner.pojo.vo.AgentResponseVO;
import com.qluasds.travelplanner.service.api.AgentService;
import lombok.extern.slf4j.Slf4j;
import org.springframework.ai.chat.messages.Message;
import org.springframework.beans.factory.annotation.Autowired;
import org.springframework.stereotype.Service;
import org.springframework.web.servlet.mvc.method.annotation.SseEmitter;

import java.io.IOException;
import java.time.LocalDateTime;
import java.util.HashMap;
import java.util.List;
import java.util.Map;
import java.util.UUID;
import java.util.concurrent.ConcurrentHashMap;

/**
 * 智能体服务实现类
 */
@Service
@Slf4j
public class AgentServiceImpl implements AgentService {

    @Autowired
    private PlnnerManus plnnerManus;
    
    private final Map<String, SseEmitter> activeEmitters = new ConcurrentHashMap<>();

    private final Map<String, List<Message>> sessionContexts = new ConcurrentHashMap<>();

    @Override
    public String executeTask(String prompt) {
        log.info("执行智能体任务（同步模式）：{}", prompt);
        
        try {
            plnnerManus.clearPriorContext();
            plnnerManus.reset();
            String result = plnnerManus.run(prompt);
            log.info("智能体任务执行完成，状态：{}", plnnerManus.getState());
            return result;
        } catch (Exception e) {
            log.error("智能体任务执行失败", e);
            throw new RuntimeException("执行失败：" + e.getMessage(), e);
        }
    }

    @Override
    public AgentResponseVO executeAdvancedTask(AgentRequestVO request) {
        log.info("执行智能体任务（高级同步模式）：{}", request);
        
        try {
            long startTime = System.currentTimeMillis();
            
            String sessionId = request.getSessionId();
            if (sessionId != null && StrUtil.isNotBlank(sessionId)) {
                List<Message> priorMessages = sessionContexts.get(sessionId);
                if (priorMessages != null && !priorMessages.isEmpty()) {
                    plnnerManus.setPriorContext(priorMessages);
                    log.info("[Session: {}] 恢复 {} 条历史消息", sessionId, priorMessages.size());
                }
            }

            plnnerManus.reset();
            applyCustomParameters(request);
            String result = plnnerManus.run(request.getPrompt());
            
            long executionTime = System.currentTimeMillis() - startTime;

            if (sessionId != null && StrUtil.isNotBlank(sessionId)) {
                if (!plnnerManus.isInfoComplete()) {
                    List<Message> snapshot = plnnerManus.getMessageListSnapshot();
                    sessionContexts.put(sessionId, snapshot);
                    log.info("[Session: {}] 信息不完整，保存 {} 条消息等待用户补充", sessionId, snapshot.size());
                } else {
                    sessionContexts.remove(sessionId);
                    plnnerManus.clearPriorContext();
                    log.info("[Session: {}] 信息完整，清除会话上下文", sessionId);
                }
            }

            saveExecutionHistory(request, result);
            
            AgentResponseVO response = AgentResponseVO.success(
                    result, 
                    plnnerManus.getState(),
                    request.getSessionId() != null ? request.getSessionId() : "none",
                    executionTime
            );
            
            log.info("高级智能体任务执行完成，状态：{}，耗时：{}ms", plnnerManus.getState(), executionTime);
            
            return response;
        } catch (Exception e) {
            log.error("高级智能体任务执行失败", e);
            return AgentResponseVO.error("执行失败：" + e.getMessage(), plnnerManus.getState());
        }
    }

    @Override
    public SseEmitter executeTaskStream(String prompt) {
        log.info("执行智能体任务（流式模式）：{}", prompt);
        
        String sessionId = UUID.randomUUID().toString();
        
        try {
            plnnerManus.clearPriorContext();
            plnnerManus.reset();
            
            // 执行流式任务
            SseEmitter emitter = plnnerManus.runStream(prompt);
            
            // 保存emitter以便可能的手动关闭
            activeEmitters.put(sessionId, emitter);
            
            // 设置完成后的回调以移除引用
            emitter.onCompletion(() -> {
                activeEmitters.remove(sessionId);
                log.debug("SSE会话已完成并从活跃列表中移除: {}", sessionId);
            });
            
            // 设置超时回调以移除引用
            emitter.onTimeout(() -> {
                activeEmitters.remove(sessionId);
                log.warn("SSE会话超时并从活跃列表中移除: {}", sessionId);
            });
            
            // 设置错误回调
            emitter.onError(e -> {
                activeEmitters.remove(sessionId);
                log.error("SSE会话发生错误并从活跃列表中移除: {}", sessionId, e);
            });
            
            return emitter;
        } catch (Exception e) {
            log.error("流式智能体任务初始化失败", e);
            SseEmitter emitter = new SseEmitter(5000L);
            try {
                emitter.send(SseEmitter.event().name(ApiConstants.EVENT_ERROR).data("初始化失败: " + e.getMessage()));
                emitter.complete();
            } catch (Exception ex) {
                log.error("无法发送错误消息", ex);
            }
            return emitter;
        }
    }

    @Override
    public SseEmitter executeAdvancedTaskStream(AgentRequestVO request) {
        log.info("执行智能体任务（高级流式模式）：{}", request);
        
        String sessionId = request.getSessionId() != null ? 
                request.getSessionId() : UUID.randomUUID().toString();
        
        try {
            if (request.getSessionId() != null && StrUtil.isNotBlank(request.getSessionId())) {
                List<Message> priorMessages = sessionContexts.get(request.getSessionId());
                if (priorMessages != null && !priorMessages.isEmpty()) {
                    plnnerManus.setPriorContext(priorMessages);
                    log.info("[Session: {}] 恢复 {} 条历史消息", request.getSessionId(), priorMessages.size());
                }
            }

            plnnerManus.reset();
            applyCustomParameters(request);
            SseEmitter emitter = plnnerManus.runStream(request.getPrompt());
            
            emitter.onCompletion(() -> {
                if (request.getSessionId() != null && StrUtil.isNotBlank(request.getSessionId())) {
                    if (!plnnerManus.isInfoComplete()) {
                        List<Message> snapshot = plnnerManus.getMessageListSnapshot();
                        sessionContexts.put(request.getSessionId(), snapshot);
                        log.info("[Session: {}] 信息不完整，保存 {} 条消息等待用户补充", request.getSessionId(), snapshot.size());
                    } else {
                        sessionContexts.remove(request.getSessionId());
                        plnnerManus.clearPriorContext();
                        log.info("[Session: {}] 信息完整，清除会话上下文", request.getSessionId());
                    }
                }
                activeEmitters.remove(sessionId);
                log.debug("高级SSE会话已完成并从活跃列表中移除: {}", sessionId);
            });
            
            emitter.onTimeout(() -> {
                activeEmitters.remove(sessionId);
                log.warn("高级SSE会话超时并从活跃列表中移除: {}", sessionId);
            });
            
            emitter.onError(e -> {
                activeEmitters.remove(sessionId);
                log.error("高级SSE会话发生错误并从活跃列表中移除: {}", sessionId, e);
            });
            
            activeEmitters.put(sessionId, emitter);
            return emitter;
        } catch (Exception e) {
            log.error("高级流式智能体任务初始化失败", e);
            SseEmitter emitter = new SseEmitter(5000L);
            try {
                emitter.send(SseEmitter.event().name(ApiConstants.EVENT_ERROR).data("初始化失败: " + e.getMessage()));
                emitter.complete();
            } catch (Exception ex) {
                log.error("无法发送错误消息", ex);
            }
            return emitter;
        }
    }

    @Override
    public AgentResponseVO getAgentStatus() {
        Map<String, Object> status = new HashMap<>();
        status.put("name", plnnerManus.getName());
        status.put("state", plnnerManus.getState().toString());
        status.put("currentStep", plnnerManus.getCurrentStep());
        status.put("maxSteps", plnnerManus.getMaxSteps());
        status.put("availableTools", plnnerManus.getAvailableToolsList().size());
        status.put("activeConnections", activeEmitters.size());
        
        AgentResponseVO response = new AgentResponseVO()
                .setStatus(ApiConstants.STATUS_SUCCESS)
                .setResult(status.toString())
                .setAgentState(plnnerManus.getState().toString());
        
        return response;
    }

    @Override
    public AgentResponseVO resetAgent() {
        try {
            plnnerManus.clearPriorContext();
            plnnerManus.reset();
            sessionContexts.clear();
            return AgentResponseVO.success(
                    "智能体已重置", 
                    plnnerManus.getState(),
                    "none"
            );
        } catch (Exception e) {
            log.error("重置智能体失败", e);
            return AgentResponseVO.error("重置失败: " + e.getMessage(), plnnerManus.getState());
        }
    }

    @Override
    public AgentResponseVO closeStream(String sessionId) {
        if (activeEmitters.containsKey(sessionId)) {
            SseEmitter emitter = activeEmitters.get(sessionId);
            try {
                emitter.send(SseEmitter.event().name(ApiConstants.EVENT_CLOSE).data("手动关闭连接"));
                emitter.complete();
                activeEmitters.remove(sessionId);
                
                return AgentResponseVO.success(
                        "流式连接已关闭", 
                        AgentState.IDLE, 
                        sessionId
                );
            } catch (IOException e) {
                log.error("关闭流式连接失败", e);
                return AgentResponseVO.error("关闭连接失败: " + e.getMessage(), plnnerManus.getState());
            }
        } else {
            return AgentResponseVO.warning("指定的会话ID不存在或已关闭");
        }
    }
    
    @Override
    public boolean saveAgentHistory(String sessionId, ChatMessageDTO message) {
        // 这里可以实现保存历史记录的逻辑，例如存储到数据库
        // 当前为简化实现，仅记录日志
        log.info("保存智能体执行历史：sessionId={}, message={}", sessionId, message);
        return true;
    }
    
    /**
     * 应用自定义参数到智能体
     * 
     * @param request 智能体请求对象
     */
    private void applyCustomParameters(AgentRequestVO request) {
        // 设置最大步骤数（如果提供）
        if (request.getMaxSteps() != null && request.getMaxSteps() > 0) {
            plnnerManus.setMaxSteps(request.getMaxSteps());
        }
        
        // 设置自定义系统提示（如果提供）
        if (request.getSystemPrompt() != null && !request.getSystemPrompt().isEmpty()) {
            plnnerManus.setSystemPrompt(request.getSystemPrompt());
        }
    }
    
    /**
     * 保存执行历史记录
     * 
     * @param request 请求对象
     * @param result 执行结果
     */
    private void saveExecutionHistory(AgentRequestVO request, String result) {
        // 创建消息DTO
        ChatMessageDTO messageDTO = new ChatMessageDTO()
                .setSessionId(request.getSessionId() != null ? request.getSessionId() : UUID.randomUUID().toString())
                .setRole("assistant")
                .setContent(result)
                .setCreateTime(LocalDateTime.now())
                .setType("text");
        
        // 保存历史记录
        saveAgentHistory(messageDTO.getSessionId(), messageDTO);
    }
} 
