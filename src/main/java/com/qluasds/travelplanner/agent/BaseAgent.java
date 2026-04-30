package com.qluasds.travelplanner.agent;

import cn.hutool.core.collection.CollUtil;
import cn.hutool.core.util.StrUtil;
import cn.hutool.json.JSONObject;
import cn.hutool.json.JSONUtil;
import com.qluasds.travelplanner.agent.model.AgentState;
import lombok.Data;
import lombok.extern.slf4j.Slf4j;
import org.springframework.ai.chat.client.ChatClient;
import org.springframework.ai.chat.messages.AssistantMessage;
import org.springframework.ai.chat.messages.Message;
import org.springframework.ai.chat.messages.ToolResponseMessage;
import org.springframework.ai.chat.messages.UserMessage;
import org.springframework.web.servlet.mvc.method.annotation.SseEmitter;

import java.io.IOException;
import java.util.ArrayList;
import java.util.Collections;
import java.util.List;
import java.util.concurrent.CompletableFuture;
import java.util.concurrent.TimeUnit;

/**
 * 抽象基础代理类，用于管理代理状态和执行流程。
 * <p>
 * 提供状态转换、内存管理和基于步骤的执行循环的基础功能。
 * 子类必须实现step方法。
 */
@Data
@Slf4j
public abstract class BaseAgent {

    // 核心属性
    private String name;

    // 提示词
    private String systemPrompt;
    private String nextStepPrompt;

    // 代理状态
    private AgentState state = AgentState.IDLE;

    // 执行步骤控制
    private int currentStep = 0;
    private int maxSteps = 10;

    // LLM 大模型
    private ChatClient chatClient;

    // Memory 记忆（需要自主维护会话上下文）
    private List<Message> messageList = new ArrayList<>();

    // 会话上下文：跨请求保留的对话历史，reset()时不清除
    private List<Message> priorContext = new ArrayList<>();

    // 信息完整性检查是否通过（true=完整，false=不完整需要用户补充）
    private boolean infoComplete = true;

    private static final String INFO_CHECK_PROMPT = """
            请分析以下用户消息，判断是否已包含规划旅游所需的全部关键信息。
            需要检查的6项关键信息：
            1. 出发地（出发城市名称）
            2. 目的地（旅游城市名称）
            3. 出发日期（可以是具体日期如"2026-05-01"，也可以是相对日期如"明天"、"后天"、"下周五"）
            4. 游玩天数（如"3天"、"一周"）
            5. 出行人数（如"2人"、"一个人"、"独自"）
            6. 预算（大致花费金额，如"2000元"、"5000"）

            请只输出一行JSON，不要包含任何其他文字：
            如果所有信息都齐全：{"complete":true}
            如果有信息缺失：{"complete":false,"missing":["出发地","目的地"],"prompt":"您好！还需要补充以下信息才能开始规划：\\n\\n出发地、目的地\\n\\n请您补充后重新发送。例如：从济南出发去苏州，明天出发，玩3天，2人，预算2000元"}

            注意：prompt字段是给用户看的友好提示，要明确告诉用户还缺什么，并给出一个完整示例。""";

    /**
     * 运行代理
     *
     * @param userPrompt 用户提示词
     * @return 执行结果（LLM根据所有中间数据生成的格式化报告）
     * @throws IllegalArgumentException 如果提示词为空或代理状态不正确
     * @throws RuntimeException 如果执行过程中出现错误
     */
    public String run(String userPrompt) {
        validateBeforeRun(userPrompt);

        this.state = AgentState.RUNNING;
        this.infoComplete = true;

        if (!priorContext.isEmpty()) {
            messageList.addAll(priorContext);
        }
        messageList.add(new UserMessage(userPrompt));

        try {
            String infoCheck = checkInfoCompletenessWithLLM(messageList);
            if (infoCheck != null) {
                this.state = AgentState.FINISHED;
                this.infoComplete = false;
                return infoCheck;
            }

            for (int i = 0; i < maxSteps && state != AgentState.FINISHED; i++) {
                currentStep = i + 1;
                log.info("[Agent: {}] Executing step {}/{}", name, currentStep, maxSteps);
                step();
                TimeUnit.MILLISECONDS.sleep(100);
            }

            if (currentStep >= maxSteps && state != AgentState.FINISHED) {
                state = AgentState.FINISHED;
                log.warn("[Agent: {}] Reached max steps ({})", name, maxSteps);
            }

            if (onlyTerminateCalled()) {
                return collectAssistantTexts();
            }

            return generateFinalReport();
        } catch (Exception e) {
            state = AgentState.ERROR;
            log.error("[Agent: {}] Error executing agent", name, e);
            return "执行错误: " + e.getMessage();
        } finally {
            this.cleanup();
        }
    }

    /**
     * 用LLM检查消息列表中是否已包含规划旅游所需的6项关键信息
     * 返回null表示信息完整，否则返回给用户的提示语
     */
    private String checkInfoCompletenessWithLLM(List<Message> messages) {
        StringBuilder context = new StringBuilder();
        for (Message msg : messages) {
            String text = msg.getText();
            if (StrUtil.isNotBlank(text)) {
                context.append(text).append("\n");
            }
        }

        String checkPrompt = INFO_CHECK_PROMPT + "\n\n用户消息内容：\n" + context;

        try {
            String response = chatClient.prompt()
                    .user(checkPrompt)
                    .call()
                    .content();

            log.info("[Agent: {}] LLM info check response: {}", name, StrUtil.sub(response, 0, 300));

            String jsonStr = response.trim();
            if (jsonStr.startsWith("```")) {
                jsonStr = jsonStr.replaceAll("```\\w*\\n?", "").replaceAll("```", "").trim();
            }

            JSONObject result = JSONUtil.parseObj(jsonStr);
            if (result.getBool("complete", false)) {
                log.info("[Agent: {}] All required info present", name);
                return null;
            }

            String prompt = result.getStr("prompt", "");
            if (StrUtil.isBlank(prompt)) {
                prompt = "您好！部分关键信息缺失，请补充后重新发送。";
            }
            log.info("[Agent: {}] Missing info, prompt: {}", name, StrUtil.sub(prompt, 0, 200));
            return prompt;

        } catch (Exception e) {
            log.error("[Agent: {}] LLM info check failed, falling back to proceed", name, e);
            return null;
        }
    }

    private boolean onlyTerminateCalled() {
        for (Message msg : messageList) {
            // Check ToolResponseMessage directly — getText() is always empty for them
            if (msg instanceof ToolResponseMessage trm) {
                for (var response : trm.getResponses()) {
                    if (!"doTerminate".equals(response.name())) {
                        return false;
                    }
                }
                continue;
            }
            String text = msg.getText();
            if (text != null && (text.contains("searchHotel") || text.contains("searchFlight")
                    || text.contains("searchTrains") || text.contains("searchWeb")
                    || text.contains("mapPlan") || text.contains("generateItinerary")
                    || text.contains("ToolCall"))) {
                return false;
            }
        }
        return true;
    }

    private String collectAssistantTexts() {
        StringBuilder sb = new StringBuilder();
        for (Message msg : messageList) {
            String text = msg.getText();
            if (StrUtil.isNotBlank(text) 
                    && !text.contains("doTerminate")
                    && !text.contains("任务结束")
                    && !text.equals(FORMAT_REPORT_PROMPT)) {
                sb.append(text).append("\n");
            }
        }
        String result = sb.toString().trim();
        return result.isEmpty() ? "Agent已完成，但未产生可用结果。" : result;
    }

    private static final String FORMAT_REPORT_PROMPT = """
            ⚠️ FIRST: IGNORE all intermediate process text in the conversation above (分析、状态、步骤、规划、当前、首先、接下来、还需、任务状态等). Extract ONLY the data returned by tools.
            
            请基于以上工具调用返回的真实数据，生成一份完整、详细的旅游规划报告。严格按照以下模板结构输出，每个部分都必须包含具体数据（车次号、票价、酒店名、景点门票、餐厅名、人均消费等真实信息）：

            一、📋 行程概览
            用一句话概括：出发地→目的地，日期，天数，人数，预算。

            二、🚄 交通：出发地→目的地（推荐车次）
            推荐：车次号 出发时间 出发站→到达时间 到达站，座位类型约 价格 元
            备选：车次号 出发时间 出发站→到达时间 到达站，约 价格 元
            到站：到达站 → 市内交通方式 → 住宿区，约 N 分钟，费用 N 元

            三、🏨 住宿（N 晚，总价 元）
            区域：推荐住宿区域及理由（靠近哪些景点）
            推荐：
            酒店名：类型（青旅/经济/精品），价格 元/晚，特点描述
            酒店名：类型，价格 元/晚，特点描述
            入住：出发当天中午；退房：最后一天中午

            四、📅 每日行程（轻松不赶、经典+小众）
            Day1（出发当天）：
            时间 活动（地点，门票价格，游玩时长）：简短描述亮点
            
            Day2：
            时间 活动（地点，门票价格，游玩时长）：简短描述亮点
            
            Day3：
            时间 活动（地点，门票价格，游玩时长）：简短描述亮点
            返程：推荐车次号 出发时间 出发站→到达时间 到达站，约 价格 元

            五、📝 预约与避坑（必看）
            列出所有需要提前预约的景点、预约渠道、放号时间
            列出交通/餐饮/购物方面的实用避坑建议

            六、🧳 行李与穿搭
            行李建议（背包/行李箱、必备物品）
            穿搭建议（根据季节温度推荐衣物、鞋子）

            ---
            硬性要求：
            - 只从工具返回数据中提取信息，不可编造
            - 车次信息必须包含真实车次号、出发/到达站名、出发/到达时间、票价
            - 每个景点必须附上真实门票价格和游玩时长
            - 餐厅必须具体到店名和人均消费
            - 市内交通要写明具体路线（地铁几号线、公交几路）和费用
            - 直接输出报告内容，不要开场白
            - 查不到的数据标注"暂未查到实时数据"
            - 🚫 禁止提及：工具名、步骤号、中间过程叙述""";

    /**
     * 根据消息历史中的所有工具调用结果，让LLM生成格式化的旅游规划报告（流式输出到SSE）
     */
    private String generateFinalReportStream(SseEmitter sseEmitter) {
        try {
            log.info("[Agent: {}] Generating final formatted report", name);
            sseEmitter.send("[STATUS] 正在生成最终规划报告...");

            List<Message> filtered = filterProcessMessages(messageList);
            log.info("[Agent: {}] Filtered {} → {} messages for final report", name, messageList.size(), filtered.size());
            filtered.add(new UserMessage(FORMAT_REPORT_PROMPT));

            StringBuilder buffer = new StringBuilder();
            chatClient.prompt()
                    .messages(filtered)
                    .stream()
                    .content()
                    .doOnNext(chunk -> {
                        buffer.append(chunk);
                        try {
                            sseEmitter.send(chunk);
                        } catch (IOException e) {
                            log.error("[Agent: {}] Failed to send report chunk", name, e);
                        }
                    })
                    .doOnError(error -> log.error("[Agent: {}] Error streaming final report", name, error))
                    .blockLast();

            return buffer.toString();
        } catch (Exception e) {
            log.error("[Agent: {}] Failed to generate final report", name, e);
            return convertMessagesToText();
        }
    }

    /**
     * 根据消息历史中的所有工具调用结果，让LLM生成格式化的旅游规划报告（同步版本）
     */
    private String generateFinalReport() {
        try {
            log.info("[Agent: {}] Generating final formatted report (sync)", name);

            List<Message> filtered = filterProcessMessages(messageList);
            log.info("[Agent: {}] Filtered {} → {} messages for final report", name, messageList.size(), filtered.size());
            filtered.add(new UserMessage(FORMAT_REPORT_PROMPT));
            return chatClient.prompt()
                    .messages(filtered)
                    .call()
                    .content();
        } catch (Exception e) {
            log.error("[Agent: {}] Failed to generate final report", name, e);
            return convertMessagesToText();
        }
    }

    /**
     * 过滤掉中间过程叙述消息，只保留用户输入和工具返回数据
     */
    private static List<Message> filterProcessMessages(List<Message> messages) {
        List<Message> filtered = new ArrayList<>();
        for (Message msg : messages) {
            // ToolResponseMessage.getText() is always empty — the data is in getResponses().
            // Convert to UserMessage so the LLM can actually read the tool output.
            if (msg instanceof ToolResponseMessage trm) {
                StringBuilder toolData = new StringBuilder();
                for (var response : trm.getResponses()) {
                    String name = response.name();
                    if ("doTerminate".equals(name)) continue;
                    toolData.append("[工具返回: ").append(name).append("]\n");
                    toolData.append(response.responseData()).append("\n");
                }
                if (!toolData.isEmpty()) {
                    filtered.add(new UserMessage(toolData.toString()));
                }
                continue;
            }
            // Keep AssistantMessage that has tool calls (structural, needed by LLM context)
            if (msg instanceof AssistantMessage assistantMsg) {
                if (CollUtil.isNotEmpty(assistantMsg.getToolCalls())) {
                    filtered.add(msg);
                    continue;
                }
            }

            String text = msg.getText();
            if (StrUtil.isBlank(text)) {
                continue;
            }
            if (text.equals(FORMAT_REPORT_PROMPT)) {
                continue;
            }
            if (text.contains("doTerminate") || text.contains("任务结束")) {
                continue;
            }
            if (text.contains("SILENT MODE")) {
                continue;
            }
            String[] processPatterns = {
                "当前任务状态分析", "当前状态", "规划步骤", "任务状态分析",
                "还需查询", "首先，我来", "现在查询", "现在搜索",
                "已获取所有必要信息", "接下来需要", "信息汇总",
                "Based on user travel needs",
                "我来帮您规划", "旅行基本信息", "首先，我来查询"
            };
            boolean isProcess = false;
            for (String pattern : processPatterns) {
                if (text.contains(pattern)) {
                    isProcess = true;
                    break;
                }
            }
            if (!isProcess) {
                filtered.add(msg);
            }
        }
        return filtered;
    }

    /**
     * 兜底：如果LLM格式化失败，把对话历史拼成纯文本返回
     */
    private String convertMessagesToText() {
        StringBuilder sb = new StringBuilder();
        for (Message msg : messageList) {
            String text = msg.getText();
            if (StrUtil.isNotBlank(text)) {
                sb.append(text).append("\n\n");
            }
        }
        return sb.toString();
    }

    /**
     * 运行代理（流式输出）
     *
     * @param userPrompt 用户提示词
     * @return SSE事件发射器
     */
    public SseEmitter runStream(String userPrompt) {
        SseEmitter sseEmitter = new SseEmitter(300000L);
        
        CompletableFuture.runAsync(() -> {
            try {
                validateBeforeRun(userPrompt);
                
                this.state = AgentState.RUNNING;
                this.infoComplete = true;

                if (!priorContext.isEmpty()) {
                    messageList.addAll(priorContext);
                }
                messageList.add(new UserMessage(userPrompt));

                String infoCheck = checkInfoCompletenessWithLLM(messageList);
                if (infoCheck != null) {
                    sseEmitter.send(infoCheck);
                    sseEmitter.complete();
                    this.state = AgentState.FINISHED;
                    this.infoComplete = false;
                    return;
                }
                
                sseEmitter.send("[STATUS] " + name + " 开始执行...");
                
                for (int i = 0; i < maxSteps && state != AgentState.FINISHED; i++) {
                    currentStep = i + 1;
                    log.info("[Agent: {}] Executing step {}/{}", name, currentStep, maxSteps);
                    sseEmitter.send("[STATUS] 正在执行第 " + currentStep + " 步...");
                    step();
                    TimeUnit.MILLISECONDS.sleep(100);
                }
                
                if (currentStep >= maxSteps && state != AgentState.FINISHED) {
                    state = AgentState.FINISHED;
                }

                sseEmitter.send("[STATUS] 正在生成最终规划报告...");

                String fullOutput;
                if (onlyTerminateCalled()) {
                    fullOutput = collectAssistantTexts();
                    sseEmitter.send(fullOutput);
                } else {
                    fullOutput = generateFinalReportStream(sseEmitter);
                }
                // 提取 Excel 文件路径（如果报告已包含）
                String excelPath = extractExcelPath(fullOutput);
                if (excelPath != null) {
                    sseEmitter.send(SseEmitter.event().name("excel").data(excelPath));
                }
                sseEmitter.send(SseEmitter.event().name("done").data("[DONE]"));
                sseEmitter.complete();

            } catch (Exception e) {
                state = AgentState.ERROR;
                log.error("[Agent: {}] {}", name, e.getMessage(), e);
                try {
                    sseEmitter.send(SseEmitter.event().name("error").data("执行错误：" + e.getMessage()));
                    sseEmitter.complete();
                } catch (IOException ex) {
                    sseEmitter.completeWithError(ex);
                }
            } finally {
                this.cleanup();
            }
        });

        configureEmitterCallbacks(sseEmitter);
        return sseEmitter;
    }

    /**
     * 配置SSE发射器的回调处理
     * 
     * @param sseEmitter SSE发射器
     */
    private void configureEmitterCallbacks(SseEmitter sseEmitter) {
        // 设置超时回调
        sseEmitter.onTimeout(() -> {
            this.state = AgentState.ERROR;
            log.warn("[Agent: {}] SSE connection timeout", name);
            this.cleanup();
        });
        
        // 设置完成回调
        sseEmitter.onCompletion(() -> {
            if (this.state == AgentState.RUNNING) {
                this.state = AgentState.FINISHED;
            }
            log.info("[Agent: {}] SSE connection completed", name);
            this.cleanup();
        });
        
        // 设置错误回调
        sseEmitter.onError((ex) -> {
            this.state = AgentState.ERROR;
            log.error("[Agent: {}] SSE connection error", name, ex);
            this.cleanup();
        });
    }

    /**
     * 验证运行前的参数和状态
     *
     * @param userPrompt 用户提示词
     * @throws IllegalArgumentException 如果验证失败
     */
    private void validateBeforeRun(String userPrompt) {
        if (this.state != AgentState.IDLE) {
            String error = "Cannot run agent from state: " + this.state;
            log.error("[Agent: {}] {}", name, error);
            throw new IllegalArgumentException(error);
        }
        
        if (StrUtil.isBlank(userPrompt)) {
            String error = "Cannot run agent with empty user prompt";
            log.error("[Agent: {}] {}", name, error);
            throw new IllegalArgumentException(error);
        }
        
        if (chatClient == null) {
            String error = "Chat client is not initialized";
            log.error("[Agent: {}] {}", name, error);
            throw new IllegalStateException(error);
        }
    }

    /**
     * 定义单个步骤
     *
     * @return 步骤执行结果
     */
    public abstract String step();

    /**
     * 获取消息历史列表（不可修改版本，安全）
     * 
     * @return 不可修改的消息列表
     */
    public List<Message> getMessageHistory() {
        return Collections.unmodifiableList(messageList);
    }

    /**
     * 获取当前消息列表的可修改副本（用于会话上下文保存）
     */
    public List<Message> getMessageListSnapshot() {
        return new ArrayList<>(messageList);
    }

    /**
     * 设置跨请求的会话上下文
     */
    public void setPriorContext(List<Message> priorContext) {
        this.priorContext = priorContext != null ? new ArrayList<>(priorContext) : new ArrayList<>();
    }

    /**
     * 清除跨请求的会话上下文
     */
    public void clearPriorContext() {
        this.priorContext.clear();
    }

    /**
     * 判断信息是否完整（LLM检查已通过）
     */
    public boolean isInfoComplete() {
        return infoComplete;
    }

    /**
     * 重置代理状态，准备新的执行。
     * priorContext不清除，由外部管理（会话结束后清除）。
     */
    public void reset() {
        this.state = AgentState.IDLE;
        this.currentStep = 0;
        this.messageList.clear();
        this.infoComplete = true;
        log.info("[Agent: {}] Reset to idle state", name);
    }

    /**
     * 从输出文本中提取 Excel 文件路径
     */
    private String extractExcelPath(String output) {
        if (StrUtil.isBlank(output)) return null;
        for (String line : output.split("\n")) {
            if (line.contains("saved to:") || line.contains("文件下载路径：") || line.contains("Excel file saved to:")) {
                String path = line.replaceAll(".*saved to:\\s*", "").replaceAll(".*文件下载路径：\\s*", "").replaceAll(".*文件.*?:\\s*", "").trim();
                if (path.length() > 5) return path;
            }
        }
        // Check ToolResponseMessage directly — getText() is always empty for them
        for (Message msg : messageList) {
            if (msg instanceof ToolResponseMessage trm) {
                for (var response : trm.getResponses()) {
                    String data = response.responseData();
                    if (data != null && (data.contains("saved to:") || data.contains("文件下载路径："))) {
                        for (String line : data.split("\n")) {
                            if (line.contains("saved to:") || line.contains("文件下载路径：")) {
                                String path = line.replaceAll(".*saved to:\\s*", "").replaceAll(".*文件下载路径：\\s*", "").trim();
                                if (path.length() > 5) return path;
                            }
                        }
                    }
                }
            } else {
                String text = msg.getText();
                if (StrUtil.isNotBlank(text) && (text.contains("saved to:") || text.contains("文件下载路径："))) {
                    for (String line : text.split("\n")) {
                        if (line.contains("saved to:") || line.contains("文件下载路径：")) {
                            String path = line.replaceAll(".*saved to:\\s*", "").replaceAll(".*文件下载路径：\\s*", "").trim();
                            if (path.length() > 5) return path;
                        }
                    }
                }
            }
        }
        return null;
    }

    /**
     * 清理资源
     */
    protected void cleanup() {
        // 基类提供基本清理，子类可以扩展
        log.debug("[Agent: {}] Cleaning up resources", name);
    }
}
