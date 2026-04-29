package com.example.mcp.tool.impl;

import com.example.mcp.model.McpToolResult;
import com.example.mcp.tool.McpTool;
import com.example.mcp.tool.McpToolExecutor;
import lombok.extern.slf4j.Slf4j;
import org.springframework.beans.factory.annotation.Autowired;
import org.springframework.beans.factory.annotation.Value;
import org.springframework.stereotype.Service;
import org.springframework.web.reactive.function.client.WebClient;

import java.util.Arrays;
import java.util.HashMap;
import java.util.Map;

/**
 *文件列表工具
 */
@Service
@Slf4j
public class FileListTool implements McpToolExecutor {
    @Override
    public String getToolName() {
        return "file_list";
    }

    @Override
    public String getToolDescription() {
        return "文件列表查询";
    }

    @Autowired
    private WebClient.Builder webClientBuilder;

    @Value("${mcp.services.gateway-url}")
    private String gatewayUrl;


    @Override
    public Map<String, Object> getInputSchema() {
        Map<String,Object> schema = new HashMap<String,Object>();
        schema.put("type","object");
        schema.put("properties",Map.of(
                "pageNum",Map.of(
                        "type","integer",
                        "description","页码"
                ),
                "pageSize",Map.of(
                        "type","integer",
                        "description","每页大小"
                ),
                "token",Map.of(
                        "type","string",
                        "description","用户的个人认证令牌"
                )


        ));
        schema.put("required", Arrays.asList("token"));
        return schema;
    }

    @Override
    public McpToolResult execute(Map<String, Object> arguments) {
        //1.提取参数
        String token = (String) arguments.get("token");
        Integer pageNum = arguments.get("pageNum")!=null?Integer.parseInt(arguments.get("pageNum").toString()):1 ;
        Integer pageSize = arguments.get("pageSize")!=null?Integer.parseInt(arguments.get("pageSize").toString()):10;
        //2.发起请求
        StringBuilder url = new StringBuilder(gatewayUrl+"/api/v1/files/list");
        url.append("?pageNum=").append(pageNum).append("&pageSize=").append(pageSize);

        WebClient webClient = webClientBuilder != null ? webClientBuilder.build() : WebClient.builder().build();

        String bearer = token.startsWith("Bearer ")?token:"Bearer "+token;
        try{
            //3.判断响应结果
            String response = webClient.get()
                    .uri(url.toString())
                    .headers(httpHeaders -> {
                        httpHeaders.add("Authorization",bearer);
                    })
                    .retrieve()
                    .bodyToMono(String.class)
                    .block();
            //4.封装返回对象
            return McpToolResult.builder()
                    .toolName(getToolName())
                    .content(response)
                    .success(true)
                    .build();
        }catch (Exception e){
            return McpToolResult.builder()
                    .toolName(getToolName())
                    .content("")
                    .success(false)
                    .error("调用工具失败" +e.getMessage())
                    .build();
        }



    }
}
