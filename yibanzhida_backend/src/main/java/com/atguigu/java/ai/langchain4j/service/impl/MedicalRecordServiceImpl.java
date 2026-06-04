package com.atguigu.java.ai.langchain4j.service.impl;

import com.atguigu.java.ai.langchain4j.entity.MedicalRecord;
import com.atguigu.java.ai.langchain4j.mapper.MedicalRecordMapper;
import com.atguigu.java.ai.langchain4j.service.MedicalRecordService;
import com.baomidou.mybatisplus.core.conditions.query.LambdaQueryWrapper;
import com.baomidou.mybatisplus.extension.service.impl.ServiceImpl;
import org.springframework.stereotype.Service;

import java.util.List;

@Service
public class MedicalRecordServiceImpl extends ServiceImpl<MedicalRecordMapper, MedicalRecord> implements MedicalRecordService {
    @Override
    public List<MedicalRecord> listByPatientUserId(Long patientUserId) {
        return list(new LambdaQueryWrapper<MedicalRecord>()
                .eq(MedicalRecord::getPatientUserId, patientUserId)
                .orderByDesc(MedicalRecord::getUploadedAt));
    }
}
