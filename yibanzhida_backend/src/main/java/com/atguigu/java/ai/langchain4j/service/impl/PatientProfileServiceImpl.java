package com.atguigu.java.ai.langchain4j.service.impl;

import com.atguigu.java.ai.langchain4j.entity.PatientProfile;
import com.atguigu.java.ai.langchain4j.mapper.PatientProfileMapper;
import com.atguigu.java.ai.langchain4j.service.PatientProfileService;
import com.baomidou.mybatisplus.core.conditions.query.LambdaQueryWrapper;
import com.baomidou.mybatisplus.extension.service.impl.ServiceImpl;
import org.springframework.stereotype.Service;

@Service
public class PatientProfileServiceImpl extends ServiceImpl<PatientProfileMapper, PatientProfile> implements PatientProfileService {
    @Override
    public PatientProfile getByUserId(Long userId) {
        return getOne(new LambdaQueryWrapper<PatientProfile>().eq(PatientProfile::getUserId, userId).last("LIMIT 1"));
    }

    @Override
    public PatientProfile saveOrUpdateProfile(PatientProfile profile) {
        PatientProfile existing = getByUserId(profile.getUserId());
        if (existing != null) {
            profile.setId(existing.getId());
            updateById(profile);
            return getById(existing.getId());
        }
        save(profile);
        return profile;
    }
}
