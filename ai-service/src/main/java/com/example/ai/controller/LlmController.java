package com.example.ai.controller;

import com.example.ai.dto.request.AiChatRequest;
import com.example.ai.dto.request.ProviderSwitchRequest;
import com.example.ai.service.AiService;
import com.example.ai.service.LlmService;
import com.example.common.annotation.LogOperation;
import com.example.common.util.JwtUtil;
import com.example.common.util.Result;
import jakarta.validation.Valid;
import org.springframework.beans.factory.annotation.Autowired;
import org.springframework.http.MediaType;
import org.springframework.web.bind.annotation.*;
import org.springframework.web.servlet.View;
import org.springframework.web.servlet.mvc.method.annotation.SseEmitter;

import java.io.IOException;
import java.util.List;
import java.util.Map;

/**
 * 大模型管理控制器
 */

@RestController
@RequestMapping("/llm")
public class LlmController {

    @Autowired
    private JwtUtil jwtUtil;

    @Autowired
    private LlmService llmService;
    @Autowired
    private View error;

    @Autowired
    private AiService aiService;

    //获取所有可用大模型列表
    @GetMapping("/providers/list")
    @LogOperation("获取可用大模型列表")
    public Result<List<Map<String,Object>>> getProvidersList(
            @RequestHeader("Authorization") String authorization
    ){
        Long userId = jwtUtil.getUserIdByAuthorization(authorization);
        if(userId == null){
            return Result.badRequest("无效的令牌");
        }
        return Result.success("获取大模型提供商列表成功",llmService.getProvidersList());
    }

    //切换大模型提供商
    @PostMapping("/providers/switch")
    @LogOperation("切换大模型提供商")
    public Result<Map<String,String>> switchProvider(
            @RequestHeader("Authorization")String authorization,
            @RequestBody @Valid ProviderSwitchRequest providerSwitchRequest
    ){
        Long userId = jwtUtil.getUserIdByAuthorization(authorization);
        if(userId == null){
            return Result.badRequest("无效的令牌");
        }
        return Result.success("大模型提供商切换成功",llmService.switchProvider(providerSwitchRequest.getProviderName()));
    }

    //获取当前大模型提供商
    @GetMapping("/providers/current")
    @LogOperation("获取当前大模型提供商")
    public Result<Map<String,String>> getCurrentProvider(
            @RequestHeader("Authorization")String authorization
    ){
        Long userId = jwtUtil.getUserIdByAuthorization(authorization);
        if(userId == null){
            return Result.badRequest("无效的令牌");
        }
        return Result.success("获取当前大模型提供商成功",llmService.getCurrentProviderName());
    }


}
