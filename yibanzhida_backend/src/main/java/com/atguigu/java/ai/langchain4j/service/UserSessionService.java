package com.atguigu.java.ai.langchain4j.service;

import com.atguigu.java.ai.langchain4j.entity.UserSession;
import com.baomidou.mybatisplus.extension.service.IService;

public interface UserSessionService extends IService<UserSession> {
    UserSession findByToken(String token);
}
