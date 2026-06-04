package com.atguigu.java.ai.langchain4j.service;

import com.atguigu.java.ai.langchain4j.entity.ConsultationMessage;
import com.baomidou.mybatisplus.extension.service.IService;

import java.util.List;

public interface ConsultationMessageService extends IService<ConsultationMessage> {
    List<ConsultationMessage> listRecentByPatient(Long patientUserId, int limit);
}
