package com.atguigu.java.ai.langchain4j.service.impl;

import com.atguigu.java.ai.langchain4j.entity.AppUser;
import com.atguigu.java.ai.langchain4j.mapper.AppUserMapper;
import com.atguigu.java.ai.langchain4j.service.AppUserService;
import com.baomidou.mybatisplus.core.conditions.query.LambdaQueryWrapper;
import com.baomidou.mybatisplus.extension.service.impl.ServiceImpl;
import org.springframework.stereotype.Service;

@Service
public class AppUserServiceImpl extends ServiceImpl<AppUserMapper, AppUser> implements AppUserService {
    @Override
    public AppUser findByUsername(String username) {
        return getOne(new LambdaQueryWrapper<AppUser>().eq(AppUser::getUsername, username).last("LIMIT 1"));
    }
}
