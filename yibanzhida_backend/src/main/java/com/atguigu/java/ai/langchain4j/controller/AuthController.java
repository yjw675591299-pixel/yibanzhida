package com.atguigu.java.ai.langchain4j.controller;

import com.atguigu.java.ai.langchain4j.dto.AuthLoginRequest;
import com.atguigu.java.ai.langchain4j.dto.AuthRegisterRequest;
import com.atguigu.java.ai.langchain4j.service.AuthService;
import io.swagger.v3.oas.annotations.Operation;
import io.swagger.v3.oas.annotations.tags.Tag;
import jakarta.servlet.http.HttpServletRequest;
import org.springframework.web.bind.annotation.GetMapping;
import org.springframework.web.bind.annotation.PostMapping;
import org.springframework.web.bind.annotation.RequestBody;
import org.springframework.web.bind.annotation.RequestMapping;
import org.springframework.web.bind.annotation.RestController;

import java.util.Map;

@Tag(name = "认证")
@RestController
@RequestMapping("/auth")
public class AuthController {

    private final AuthService authService;

    public AuthController(AuthService authService) {
        this.authService = authService;
    }

    @Operation(summary = "注册")
    @PostMapping("/register")
    public Map<String, Object> register(@RequestBody AuthRegisterRequest request) {
        return authService.register(request);
    }

    @Operation(summary = "登录")
    @PostMapping("/login")
    public Map<String, Object> login(@RequestBody AuthLoginRequest request) {
        return authService.login(request);
    }

    @Operation(summary = "当前登录用户")
    @GetMapping("/me")
    public Map<String, Object> me(HttpServletRequest request) {
        return authService.me(request);
    }

    @Operation(summary = "退出登录")
    @PostMapping("/logout")
    public Map<String, Object> logout(HttpServletRequest request) {
        authService.logout(request);
        return Map.of("success", true, "message", "已退出登录");
    }
}
