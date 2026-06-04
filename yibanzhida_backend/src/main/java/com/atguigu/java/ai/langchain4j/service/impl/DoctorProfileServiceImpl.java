package com.atguigu.java.ai.langchain4j.service.impl;

import com.atguigu.java.ai.langchain4j.entity.DoctorProfile;
import com.atguigu.java.ai.langchain4j.mapper.DoctorProfileMapper;
import com.atguigu.java.ai.langchain4j.service.DoctorProfileService;
import com.baomidou.mybatisplus.core.conditions.query.LambdaQueryWrapper;
import com.baomidou.mybatisplus.extension.service.impl.ServiceImpl;
import org.springframework.stereotype.Service;
import org.springframework.util.StringUtils;

import java.util.Collections;
import java.util.List;

@Service
public class DoctorProfileServiceImpl extends ServiceImpl<DoctorProfileMapper, DoctorProfile> implements DoctorProfileService {

    @Override
    public DoctorProfile getByUserId(Long userId) {
        return getOne(new LambdaQueryWrapper<DoctorProfile>()
                .eq(DoctorProfile::getUserId, userId)
                .last("LIMIT 1"));
    }

    @Override
    public DoctorProfile findByScheduleDoctorName(String scheduleDoctorName) {
        if (!StringUtils.hasText(scheduleDoctorName)) {
            return null;
        }
        return getOne(new LambdaQueryWrapper<DoctorProfile>()
                .eq(DoctorProfile::getScheduleDoctorName, scheduleDoctorName.trim())
                .last("LIMIT 1"));
    }

    @Override
    public DoctorProfile findByBoundDoctorName(String boundDoctorName) {
        if (!StringUtils.hasText(boundDoctorName)) {
            return null;
        }
        DoctorProfile exactBinding = findByScheduleDoctorName(boundDoctorName);
        if (exactBinding != null) {
            return exactBinding;
        }
        return getOne(new LambdaQueryWrapper<DoctorProfile>()
                .eq(DoctorProfile::getFullName, boundDoctorName.trim())
                .last("LIMIT 1"));
    }

    @Override
    public List<DoctorProfile> findLoginCandidatesByName(String loginName) {
        if (!StringUtils.hasText(loginName)) {
            return Collections.emptyList();
        }
        String normalized = loginName.trim();
        return list(new LambdaQueryWrapper<DoctorProfile>()
                .and(query -> query.eq(DoctorProfile::getScheduleDoctorName, normalized)
                        .or()
                        .eq(DoctorProfile::getFullName, normalized)));
    }

    @Override
    public boolean isScheduleDoctorNameAvailable(String scheduleDoctorName, Long excludeUserId) {
        if (!StringUtils.hasText(scheduleDoctorName)) {
            return false;
        }
        LambdaQueryWrapper<DoctorProfile> query = new LambdaQueryWrapper<DoctorProfile>()
                .eq(DoctorProfile::getScheduleDoctorName, scheduleDoctorName.trim());
        if (excludeUserId != null) {
            query.ne(DoctorProfile::getUserId, excludeUserId);
        }
        return count(query) == 0;
    }

    @Override
    public DoctorProfile saveOrUpdateProfile(DoctorProfile profile) {
        DoctorProfile existing = getByUserId(profile.getUserId());
        if (existing != null) {
            profile.setId(existing.getId());
            updateById(profile);
            return getById(existing.getId());
        }
        save(profile);
        return profile;
    }
}
