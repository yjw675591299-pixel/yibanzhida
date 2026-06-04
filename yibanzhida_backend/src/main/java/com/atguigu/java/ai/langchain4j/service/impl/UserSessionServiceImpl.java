package com.atguigu.java.ai.langchain4j.service.impl;

import com.atguigu.java.ai.langchain4j.entity.UserSession;
import com.atguigu.java.ai.langchain4j.mapper.UserSessionMapper;
import com.atguigu.java.ai.langchain4j.service.UserSessionService;
import com.baomidou.mybatisplus.core.conditions.query.LambdaQueryWrapper;
import com.baomidou.mybatisplus.extension.service.impl.ServiceImpl;
import org.springframework.stereotype.Service;

@Service
public class UserSessionServiceImpl extends ServiceImpl<UserSessionMapper, UserSession> implements UserSessionService {
    @Override
    public UserSession findByToken(String token) {
        return getOne(new LambdaQueryWrapper<UserSession>().eq(UserSession::getToken, token).last("LIMIT 1"));
    }
}
