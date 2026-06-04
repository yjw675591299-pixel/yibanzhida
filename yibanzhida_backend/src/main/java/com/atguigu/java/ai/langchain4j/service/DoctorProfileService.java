package com.atguigu.java.ai.langchain4j.service;

import com.atguigu.java.ai.langchain4j.entity.DoctorProfile;
import com.baomidou.mybatisplus.extension.service.IService;

import java.util.List;

public interface DoctorProfileService extends IService<DoctorProfile> {
    DoctorProfile getByUserId(Long userId);

    DoctorProfile findByScheduleDoctorName(String scheduleDoctorName);

    DoctorProfile findByBoundDoctorName(String boundDoctorName);

    List<DoctorProfile> findLoginCandidatesByName(String loginName);

    boolean isScheduleDoctorNameAvailable(String scheduleDoctorName, Long excludeUserId);

    DoctorProfile saveOrUpdateProfile(DoctorProfile profile);
}
