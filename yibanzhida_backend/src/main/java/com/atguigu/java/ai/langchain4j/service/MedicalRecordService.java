package com.atguigu.java.ai.langchain4j.service;

import com.atguigu.java.ai.langchain4j.entity.MedicalRecord;
import com.baomidou.mybatisplus.extension.service.IService;

import java.util.List;

public interface MedicalRecordService extends IService<MedicalRecord> {
    List<MedicalRecord> listByPatientUserId(Long patientUserId);
}
