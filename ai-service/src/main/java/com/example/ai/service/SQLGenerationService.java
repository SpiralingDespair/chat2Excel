package com.example.ai.service;

import java.util.List;
import java.util.Map;

public interface SQLGenerationService {
    List<Map<String, Object>> getTableStructure(String tableName);

    String get(String result);

    List<Map<String, Object>> excuteQuery(String sql, String tableName);

    int excuteUpdate(String sql);
}
