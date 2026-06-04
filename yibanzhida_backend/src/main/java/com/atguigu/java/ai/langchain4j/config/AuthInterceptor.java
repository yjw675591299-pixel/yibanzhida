package com.atguigu.java.ai.langchain4j.config;

import com.atguigu.java.ai.langchain4j.entity.AppUser;
import com.atguigu.java.ai.langchain4j.service.AuthService;
import jakarta.servlet.http.HttpServletRequest;
import jakarta.servlet.http.HttpServletResponse;
import org.springframework.stereotype.Component;
import org.springframework.web.servlet.HandlerInterceptor;

@Component
public class AuthInterceptor implements HandlerInterceptor {

    private final AuthService authService;

    public AuthInterceptor(AuthService authService) {
        this.authService = authService;
    }

    @Override
    public boolean preHandle(HttpServletRequest request, HttpServletResponse response, Object handler) {
        AppUser user = authService.resolveOptionalUser(request);
        if (user != null) {
            request.setAttribute("currentUser", user);
        }
        return true;
    }
}
