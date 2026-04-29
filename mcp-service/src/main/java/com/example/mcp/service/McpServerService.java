package com.example.mcp.service;

import com.example.mcp.model.McpToolCall;
import com.example.mcp.model.McpToolResult;
import com.example.mcp.tool.McpTool;

import java.util.List;

public interface McpServerService {

    public List<McpTool> listTools();

    McpToolResult callTool(McpToolCall mcpToolCall);
}
