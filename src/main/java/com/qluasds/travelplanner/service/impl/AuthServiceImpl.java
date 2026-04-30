package com.qluasds.travelplanner.service.impl;

import com.baomidou.mybatisplus.core.conditions.query.LambdaQueryWrapper;
import com.qluasds.travelplanner.domain.dto.LoginRequest;
import com.qluasds.travelplanner.domain.dto.RegisterRequest;
import com.qluasds.travelplanner.domain.dto.TokenResponse;
import com.qluasds.travelplanner.domain.entity.User;
import com.qluasds.travelplanner.mapper.UserMapper;
import com.qluasds.travelplanner.service.api.AuthService;
import jakarta.annotation.Resource;
import lombok.extern.slf4j.Slf4j;
import org.springframework.data.redis.core.StringRedisTemplate;
import org.springframework.stereotype.Service;

import java.nio.charset.StandardCharsets;
import java.security.MessageDigest;
import java.security.NoSuchAlgorithmException;
import java.time.Duration;
import java.util.HexFormat;
import java.util.UUID;

@Service
@Slf4j
public class AuthServiceImpl implements AuthService {

    private static final String TOKEN_PREFIX = "auth:token:";
    private static final Duration TOKEN_TTL = Duration.ofDays(7);

    @Resource
    private UserMapper userMapper;

    @Resource
    private StringRedisTemplate stringRedisTemplate;

    @Override
    public TokenResponse register(RegisterRequest request) {
        if (request.getUsername() == null || request.getUsername().isBlank()) {
            throw new IllegalArgumentException("用户名不能为空");
        }
        if (request.getPassword() == null || request.getPassword().isBlank()) {
            throw new IllegalArgumentException("密码不能为空");
        }
        if (request.getUsername().length() < 2 || request.getUsername().length() > 20) {
            throw new IllegalArgumentException("用户名长度需在2-20个字符");
        }
        if (request.getPassword().length() < 4 || request.getPassword().length() > 50) {
            throw new IllegalArgumentException("密码长度需在4-50个字符");
        }

        LambdaQueryWrapper<User> query = new LambdaQueryWrapper<>();
        query.eq(User::getUsername, request.getUsername());
        if (userMapper.selectCount(query) > 0) {
            throw new IllegalArgumentException("用户名已存在");
        }

        User user = User.builder()
                .username(request.getUsername())
                .password(hashPassword(request.getPassword()))
                .build();
        userMapper.insert(user);

        return generateTokenResponse(user);
    }

    @Override
    public TokenResponse login(LoginRequest request) {
        if (request.getUsername() == null || request.getUsername().isBlank()) {
            throw new IllegalArgumentException("用户名不能为空");
        }
        if (request.getPassword() == null || request.getPassword().isBlank()) {
            throw new IllegalArgumentException("密码不能为空");
        }

        LambdaQueryWrapper<User> query = new LambdaQueryWrapper<>();
        query.eq(User::getUsername, request.getUsername());
        User user = userMapper.selectOne(query);

        if (user == null) {
            throw new IllegalArgumentException("用户名或密码错误");
        }

        if (!user.getPassword().equals(hashPassword(request.getPassword()))) {
            throw new IllegalArgumentException("用户名或密码错误");
        }

        return generateTokenResponse(user);
    }

    @Override
    public void logout(String token) {
        stringRedisTemplate.delete(TOKEN_PREFIX + token);
    }

    @Override
    public Long validateToken(String token) {
        if (token == null || token.isBlank()) {
            return null;
        }

        String key = TOKEN_PREFIX + token;
        String userIdStr = stringRedisTemplate.opsForValue().get(key);

        if (userIdStr == null) {
            return null;
        }

        stringRedisTemplate.expire(key, TOKEN_TTL);
        return Long.valueOf(userIdStr);
    }

    private TokenResponse generateTokenResponse(User user) {
        String token = UUID.randomUUID().toString().replace("-", "");

        String key = TOKEN_PREFIX + token;
        stringRedisTemplate.opsForValue().set(key, user.getId().toString(), TOKEN_TTL);

        log.info("用户 {} (id={}) 生成新令牌", user.getUsername(), user.getId());

        return new TokenResponse(token, user.getUsername(), user.getId());
    }

    private String hashPassword(String password) {
        try {
            MessageDigest md = MessageDigest.getInstance("SHA-256");
            byte[] hash = md.digest(password.getBytes(StandardCharsets.UTF_8));
            return HexFormat.of().formatHex(hash);
        } catch (NoSuchAlgorithmException e) {
            throw new RuntimeException("密码加密失败", e);
        }
    }
}
