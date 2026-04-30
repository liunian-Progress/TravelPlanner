package com.qluasds.travelplanner.service.impl;

import com.fasterxml.jackson.core.JsonProcessingException;
import com.fasterxml.jackson.databind.ObjectMapper;
import com.fasterxml.jackson.datatype.jsr310.JavaTimeModule;
import com.qluasds.travelplanner.config.RequestContext;
import com.qluasds.travelplanner.domain.dto.ChatHistoryVO;
import com.qluasds.travelplanner.service.api.ChatHistoryService;
import jakarta.annotation.Resource;
import lombok.extern.slf4j.Slf4j;
import org.springframework.data.redis.core.StringRedisTemplate;
import org.springframework.stereotype.Service;

import java.time.Duration;
import java.time.LocalDateTime;
import java.util.ArrayList;
import java.util.List;
import java.util.Set;
import java.util.stream.Collectors;

@Service
@Slf4j
public class ChatHistoryServiceImpl implements ChatHistoryService {

    private static final String HISTORY_PREFIX = "chat:history:";
    private static final String SESSIONS_KEY_PREFIX = "chat:sessions:";
    private static final Duration HISTORY_TTL = Duration.ofDays(7);

    @Resource
    private StringRedisTemplate stringRedisTemplate;

    private final ObjectMapper objectMapper = new ObjectMapper().registerModule(new JavaTimeModule());

    @Override
    public void saveMessage(String chatId, String role, String content) {
        Long userId = RequestContext.getUserId();
        saveMessage(userId, chatId, role, content);
    }

    @Override
    public void saveMessage(Long userId, String chatId, String role, String content) {
        if (userId == null) return;

        ChatHistoryVO.ChatMessageVO msg = new ChatHistoryVO.ChatMessageVO(role, content, LocalDateTime.now());

        try {
            String json = objectMapper.writeValueAsString(msg);
            String key = HISTORY_PREFIX + userId + ":" + chatId;
            stringRedisTemplate.opsForList().rightPush(key, json);
            stringRedisTemplate.expire(key, HISTORY_TTL);

            String sessionsKey = SESSIONS_KEY_PREFIX + userId;
            stringRedisTemplate.opsForSet().add(sessionsKey, chatId);
            stringRedisTemplate.expire(sessionsKey, HISTORY_TTL);
        } catch (JsonProcessingException e) {
            log.error("保存聊天历史失败", e);
        }
    }

    @Override
    public void saveMessages(String chatId, List<ChatHistoryVO.ChatMessageVO> messages) {
        Long userId = RequestContext.getUserId();
        if (userId == null) return;

        try {
            String key = HISTORY_PREFIX + userId + ":" + chatId;
            String[] jsons = messages.stream().map(m -> {
                try {
                    return objectMapper.writeValueAsString(m);
                } catch (JsonProcessingException e) {
                    return null;
                }
            }).toArray(String[]::new);

            stringRedisTemplate.opsForList().rightPushAll(key, jsons);
            stringRedisTemplate.expire(key, HISTORY_TTL);

            String sessionsKey = SESSIONS_KEY_PREFIX + userId;
            stringRedisTemplate.opsForSet().add(sessionsKey, chatId);
            stringRedisTemplate.expire(sessionsKey, HISTORY_TTL);
        } catch (Exception e) {
            log.error("保存聊天历史失败", e);
        }
    }

    @Override
    public List<ChatHistoryVO.ChatMessageVO> getMessages(String chatId) {
        Long userId = RequestContext.getUserId();
        if (userId == null) return List.of();

        String key = HISTORY_PREFIX + userId + ":" + chatId;
        List<String> jsons = stringRedisTemplate.opsForList().range(key, 0, -1);

        if (jsons == null || jsons.isEmpty()) return List.of();

        return jsons.stream().map(json -> {
            try {
                return objectMapper.readValue(json, ChatHistoryVO.ChatMessageVO.class);
            } catch (JsonProcessingException e) {
                return null;
            }
        }).filter(m -> m != null).collect(Collectors.toList());
    }

    @Override
    public List<ChatHistoryVO.ChatSessionVO> getSessions() {
        Long userId = RequestContext.getUserId();
        if (userId == null) return List.of();

        String sessionsKey = SESSIONS_KEY_PREFIX + userId;
        Set<String> chatIds = stringRedisTemplate.opsForSet().members(sessionsKey);

        if (chatIds == null || chatIds.isEmpty()) return List.of();

        List<ChatHistoryVO.ChatSessionVO> sessions = new ArrayList<>();
        for (String chatId : chatIds) {
            String key = HISTORY_PREFIX + userId + ":" + chatId;
            Long size = stringRedisTemplate.opsForList().size(key);
            long count = size != null ? size : 0;

            String title = chatId;
            if (chatId.contains("_")) {
                int idx = chatId.lastIndexOf("_");
                if (idx > 0) {
                    title = chatId.substring(0, idx);
                }
            }

            sessions.add(new ChatHistoryVO.ChatSessionVO(chatId, title, LocalDateTime.now(), (int) count));
        }

        return sessions;
    }

    @Override
    public void recordSession(String chatId, String title) {
        Long userId = RequestContext.getUserId();
        if (userId == null) return;

        String sessionsKey = SESSIONS_KEY_PREFIX + userId;
        stringRedisTemplate.opsForSet().add(sessionsKey, chatId);
        stringRedisTemplate.expire(sessionsKey, HISTORY_TTL);
    }
}
