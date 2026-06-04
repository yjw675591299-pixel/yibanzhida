package com.atguigu.java.ai.langchain4j.service;

import com.atguigu.java.ai.langchain4j.entity.AppUser;
import com.baomidou.mybatisplus.extension.service.IService;

public interface AppUserService extends IService<AppUser> {
    AppUser findByUsername(String username);
}
