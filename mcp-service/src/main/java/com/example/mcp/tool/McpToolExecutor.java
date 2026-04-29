package com.example.mcp.tool;

import com.example.mcp.model.McpToolResult;
import jakarta.validation.constraints.NotNull;

import java.util.Map;

//MCP工具的执行接口
public interface McpToolExecutor {

    //获取工具名称
    String getToolName();

    //获取工具描述
    String getToolDescription();

    //获取工具参数定义
    Map<String,Object> getInputSchema();

    McpToolResult execute(@NotNull(message = "调用参数不能为空") Map<String, Object> arguments);
}
