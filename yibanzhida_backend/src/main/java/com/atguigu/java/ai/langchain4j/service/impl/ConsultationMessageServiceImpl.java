package com.atguigu.java.ai.langchain4j.service.impl;

import com.atguigu.java.ai.langchain4j.entity.ConsultationMessage;
import com.atguigu.java.ai.langchain4j.mapper.ConsultationMessageMapper;
import com.atguigu.java.ai.langchain4j.service.ConsultationMessageService;
import com.baomidou.mybatisplus.core.conditions.query.LambdaQueryWrapper;
import com.baomidou.mybatisplus.extension.service.impl.ServiceImpl;
import org.springframework.stereotype.Service;

import java.util.List;

@Service
public class ConsultationMessageServiceImpl extends ServiceImpl<ConsultationMessageMapper, ConsultationMessage> implements ConsultationMessageService {
    @Override
    public List<ConsultationMessage> listRecentByPatient(Long patientUserId, int limit) {
        return list(new LambdaQueryWrapper<ConsultationMessage>()
                .eq(ConsultationMessage::getPatientUserId, patientUserId)
                .orderByDesc(ConsultationMessage::getCreatedAt)
                .last("LIMIT " + Math.max(1, limit)));
    }
}
