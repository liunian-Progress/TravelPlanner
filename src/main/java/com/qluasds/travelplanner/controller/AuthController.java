package com.qluasds.travelplanner.controller;

import com.qluasds.travelplanner.domain.dto.LoginRequest;
import com.qluasds.travelplanner.domain.dto.RegisterRequest;
import com.qluasds.travelplanner.domain.dto.TokenResponse;
import com.qluasds.travelplanner.service.api.AuthService;
import io.swagger.v3.oas.annotations.Operation;
import io.swagger.v3.oas.annotations.tags.Tag;
import jakarta.annotation.Resource;
import org.springframework.http.ResponseEntity;
import org.springframework.web.bind.annotation.PostMapping;
import org.springframework.web.bind.annotation.RequestBody;
import org.springframework.web.bind.annotation.RequestMapping;
import org.springframework.web.bind.annotation.RestController;

import java.util.Map;

@RestController
@RequestMapping("/auth")
@Tag(name = "用户认证", description = "用户注册、登录、登出")
public class AuthController {

    @Resource
    private AuthService authService;

    @Operation(summary = "用户注册")
    @PostMapping("/register")
    public ResponseEntity<?> register(@RequestBody RegisterRequest request) {
        try {
            TokenResponse response = authService.register(request);
            return ResponseEntity.ok(Map.of(
                    "code", 0,
                    "message", "注册成功",
                    "data", response
            ));
        } catch (IllegalArgumentException e) {
            return ResponseEntity.badRequest().body(Map.of(
                    "code", 1,
                    "message", e.getMessage()
            ));
        }
    }

    @Operation(summary = "用户登录")
    @PostMapping("/login")
    public ResponseEntity<?> login(@RequestBody LoginRequest request) {
        try {
            TokenResponse response = authService.login(request);
            return ResponseEntity.ok(Map.of(
                    "code", 0,
                    "message", "登录成功",
                    "data", response
            ));
        } catch (IllegalArgumentException e) {
            return ResponseEntity.badRequest().body(Map.of(
                    "code", 1,
                    "message", e.getMessage()
            ));
        }
    }

    @Operation(summary = "用户登出")
    @PostMapping("/logout")
    public ResponseEntity<?> logout(@RequestBody Map<String, String> body) {
        String token = body.get("token");
        authService.logout(token);
        return ResponseEntity.ok(Map.of(
                "code", 0,
                "message", "登出成功"
        ));
    }
}
