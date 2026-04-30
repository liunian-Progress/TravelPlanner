package com.qluasds.travelplanner.service.api;

import com.qluasds.travelplanner.domain.dto.LoginRequest;
import com.qluasds.travelplanner.domain.dto.RegisterRequest;
import com.qluasds.travelplanner.domain.dto.TokenResponse;

public interface AuthService {

    TokenResponse register(RegisterRequest request);

    TokenResponse login(LoginRequest request);

    void logout(String token);

    Long validateToken(String token);
}
