package com.atguigu.java.ai.langchain4j.service;

import com.atguigu.java.ai.langchain4j.entity.PatientProfile;
import com.baomidou.mybatisplus.extension.service.IService;

public interface PatientProfileService extends IService<PatientProfile> {
    PatientProfile getByUserId(Long userId);

    PatientProfile saveOrUpdateProfile(PatientProfile profile);
}
