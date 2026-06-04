package com.hotel.management.controller;

import com.hotel.management.config.JwtUtils;
import com.hotel.management.config.StaffUserDetails;
import com.hotel.management.dto.ApiResponse;
import com.hotel.management.dto.LoginRequest;
import com.hotel.management.dto.LoginResponse;
import jakarta.validation.Valid;
import lombok.RequiredArgsConstructor;
import org.springframework.http.ResponseEntity;
import org.springframework.security.authentication.AuthenticationManager;
import org.springframework.security.authentication.UsernamePasswordAuthenticationToken;
import org.springframework.security.core.Authentication;
import org.springframework.web.bind.annotation.*;

@RestController
@RequestMapping("/api/auth")
@RequiredArgsConstructor
public class AuthController {

    private final AuthenticationManager authenticationManager;
    private final JwtUtils jwtUtils;

    /**
     * 员工登录
     * POST /api/auth/login
     * Body: { "username": "admin", "password": "123456" }
     */
    @PostMapping("/login")
    public ResponseEntity<ApiResponse<LoginResponse>> login(
            @Valid @RequestBody LoginRequest request) {

        Authentication authentication = authenticationManager.authenticate(
                new UsernamePasswordAuthenticationToken(
                        request.getUsername(), request.getPassword()));

        StaffUserDetails userDetails = (StaffUserDetails) authentication.getPrincipal();

        // ★ Access Token 和 Refresh Token 都携带角色信息
        String accessToken = jwtUtils.generateToken(
                userDetails.getUsername(), userDetails.getRole());
        String refreshToken = jwtUtils.generateRefreshToken(
                userDetails.getUsername(), userDetails.getRole());

        LoginResponse loginResponse = LoginResponse.builder()
                .accessToken(accessToken)
                .refreshToken(refreshToken)
                .tokenType("Bearer")
                .expiresIn(86400000L)
                .username(userDetails.getUsername())
                .name(userDetails.getName())
                .role(userDetails.getRole())
                .build();

        return ResponseEntity.ok(ApiResponse.success("登录成功", loginResponse));
    }

    /**
     * 刷新 Token
     * POST /api/auth/refresh
     * Header: Authorization: Bearer <refresh_token>
     */
    @PostMapping("/refresh")
    public ResponseEntity<ApiResponse<LoginResponse>> refresh(
            @RequestHeader("Authorization") String authHeader) {

        if (authHeader == null || !authHeader.startsWith("Bearer ")) {
            return ResponseEntity.badRequest()
                    .body(ApiResponse.error("无效的 Refresh Token"));
        }

        String refreshToken = authHeader.substring(7);

        // ★ 先校验是否是 refresh 类型的 token，防止用 access token 来刷新
        if (!jwtUtils.isRefreshToken(refreshToken) || !jwtUtils.validateToken(refreshToken)) {
            return ResponseEntity.status(401)
                    .body(ApiResponse.error("Refresh Token 已过期或无效"));
        }

        // ★ 从 Refresh Token 中直接读取角色，无需查询数据库
        String username = jwtUtils.getUsernameFromToken(refreshToken);
        String role = jwtUtils.getRoleFromToken(refreshToken);

        String newAccessToken = jwtUtils.generateToken(username, role);

        LoginResponse loginResponse = LoginResponse.builder()
                .accessToken(newAccessToken)
                .refreshToken(refreshToken)
                .tokenType("Bearer")
                .expiresIn(86400000L)
                .username(username)
                .role(role)
                .build();

        return ResponseEntity.ok(ApiResponse.success("Token 刷新成功", loginResponse));
    }
}
