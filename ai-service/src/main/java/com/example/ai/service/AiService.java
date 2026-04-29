package com.example.ai.service;

import com.baomidou.mybatisplus.core.metadata.IPage;
import com.example.ai.dto.request.AiChatRequest;
import com.example.ai.dto.request.AiRequestHistoryRequest;
import com.example.ai.dto.request.SendEmailRequest;
import com.example.ai.dto.response.AiRequestHistoryResponse;
import jakarta.validation.Valid;
import org.springframework.web.servlet.mvc.method.annotation.SseEmitter;

/**
 * ai服务接口
 */
public interface AiService {
    void streamUnifiedChat(AiChatRequest aiChatRequest, Long userId, SseEmitter emitter);

    IPage<AiRequestHistoryResponse> getRequestHistory(@Valid AiRequestHistoryRequest aiRequestHistoryRequest, Long userId);

    Boolean sendEmailWithExcel(SendEmailRequest sendEmailRequest);

}
