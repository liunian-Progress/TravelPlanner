package com.qluasds.travelplanner.llm.chatmemory;

import com.qluasds.travelplanner.config.RequestContext;
import org.springframework.ai.chat.memory.ChatMemory;
import org.springframework.ai.chat.messages.Message;
import org.springframework.data.redis.core.RedisTemplate;
import org.springframework.stereotype.Component;

import java.time.Duration;
import java.util.List;
import java.util.concurrent.ConcurrentHashMap;
import java.util.concurrent.ConcurrentMap;

@Component
public class RedisChatMemory implements ChatMemory {
    private static final String REDIS_KEY_PREFIX = "chatmemory:";
    private static final Duration TTL = Duration.ofDays(7);
    private final RedisTemplate<String, Message> redisTemplate;

    /**
     * 缓存 get() 时捕获的 userId，供 add() 在 reactor 线程上使用。
     * get() 在 MessageChatMemoryAdvisor.before() 中调用（请求线程或 reactor 线程），
     * add() 在 after() 中调用（可能为 reactor 线程，ThreadLocal 已失效）。
     * 若 get() 时 ThreadLocal 也为 null，则回退到 "anonymous"。
     */
    private final ConcurrentMap<String, Long> conversationUserMap = new ConcurrentHashMap<>();

    public RedisChatMemory(RedisTemplate<String, Message> redisTemplate) {
        this.redisTemplate = redisTemplate;
    }

    private String buildKey(String conversationId) {
        Long userId = resolveUserId(conversationId);
        String uid = userId != null ? userId.toString() : "anonymous";
        return REDIS_KEY_PREFIX + uid + ":" + conversationId;
    }

    private Long resolveUserId(String conversationId) {
        Long cached = conversationUserMap.get(conversationId);
        if (cached != null) return cached;
        return RequestContext.getUserId();
    }

    @Override
    public void add(String conversationId, List<Message> messages) {
        String key = buildKey(conversationId);
        redisTemplate.opsForList().rightPushAll(key, messages);
        redisTemplate.expire(key, TTL);
    }

    @Override
    public List<Message> get(String conversationId) {
        Long userId = RequestContext.getUserId();
        if (userId != null) {
            conversationUserMap.put(conversationId, userId);
        }

        String key = buildKey(conversationId);
        redisTemplate.expire(key, TTL);
        List<Message> serializedMessages = redisTemplate.opsForList().range(key, -10, -1);
        if (serializedMessages != null) {
            return serializedMessages;
        }
        return List.of();
    }

    @Override
    public void clear(String conversationId) {
        conversationUserMap.remove(conversationId);
        redisTemplate.delete(buildKey(conversationId));
    }

}
