package com.example.ai.service;

import java.util.List;
import java.util.Map;

public interface AiModelService {
    String generateAiResponse(String prompt, List<Map<String,Object>> resultData);

    List<String> getFieldsFromUserInput(String userInput);

    String getSql(String userInput, String tableName, List<Map<String, Object>> tableStructure);

    String getUpdateSql(String userInput, String tableName, List<Map<String, Object>> tableStructure);
}
