package com.example.ai.service.Impl;

import com.baomidou.mybatisplus.core.conditions.query.LambdaQueryWrapper;
import com.example.ai.mapper.FieldMappingReadOnlyMapper;
import com.example.ai.mapper.FileTableMappingsReadOnlyMapper;
import com.example.ai.mapper.FilesReadOnlyMapper;
import com.example.ai.service.FileMetaDataService;
import com.example.file.entity.FieldMappingEntity;
import com.example.file.entity.FileTableMappingEntity;
import com.example.file.entity.FilesEntity;
import com.example.file.mapper.FileTableMappingMapper;
import lombok.extern.slf4j.Slf4j;
import org.springframework.beans.factory.annotation.Autowired;
import org.springframework.stereotype.Service;
import org.springframework.util.StringUtils;

import java.util.HashMap;
import java.util.LinkedHashMap;
import java.util.List;
import java.util.Map;
import java.util.stream.Collectors;

@Slf4j
@Service
public class FileMetaDataServiceImpl implements FileMetaDataService {

    @Autowired
    private FilesReadOnlyMapper filesReadOnlyMapper;

    @Autowired
    private FileTableMappingsReadOnlyMapper fileTableMappingsReadOnlyMapper;

    @Autowired
    private FieldMappingReadOnlyMapper fieldMappingReadOnlyMapper;

    @Override
    public FilesEntity getFileById(Long userId,Long fileId) {
        FilesEntity filesEntity = filesReadOnlyMapper.selectById(fileId);
        if (filesEntity != null && filesEntity.getUserId().equals(userId)) {
            return filesEntity;
        }
        return null;
    }

    @Override
    public List<String> getTableNameByFileId(Long fileId) {
        LambdaQueryWrapper<FileTableMappingEntity> filesEntityLambdaQueryWrapper = new LambdaQueryWrapper<>();
        filesEntityLambdaQueryWrapper.select(FileTableMappingEntity::getTableName)
                .eq(FileTableMappingEntity::getFileId, fileId)
                .orderByAsc(FileTableMappingEntity::getSheetIndex)
                .orderByAsc(FileTableMappingEntity::getId);
        return fileTableMappingsReadOnlyMapper.selectList(filesEntityLambdaQueryWrapper)
                .stream()
                .map(FileTableMappingEntity::getTableName)
                .collect(Collectors.toList());
    }

    @Override
    public String getTableNameByFileIdAndHeader(String field, Long fileId) {
        LambdaQueryWrapper<FieldMappingEntity> filesEntityLambdaQueryWrapper = new LambdaQueryWrapper<>();
        filesEntityLambdaQueryWrapper.select(FieldMappingEntity::getTableName)
                .eq(FieldMappingEntity::getFileId, fileId)
                .eq(FieldMappingEntity::getOriginalHeader, field)
                .last("limit 1");
        FieldMappingEntity fieldMappingEntity = fieldMappingReadOnlyMapper.selectOne(filesEntityLambdaQueryWrapper);
        if(fieldMappingEntity == null) return null;
        return fieldMappingEntity.getTableName();
    }

    @Override
    public List<Map<String, Object>> mapQuery(List<Map<String, Object>> result, String tableName) {
        //1.获取字段与表头的映射关系
        List<FieldMappingEntity> fieldMappingEntities = listOrderMappings(tableName);
        //2.结合result,构建新的map
        Map<String,String> map = new HashMap<>();
        for(FieldMappingEntity fieldMappingEntity : fieldMappingEntities){
            String dbFieldName = fieldMappingEntity.getDbFieldName();
            String header = fieldMappingEntity.getOriginalHeader();
            if(StringUtils.hasText(dbFieldName)){
                String originalHeader = StringUtils.hasText(header) ? header : dbFieldName;
                map.put(dbFieldName, header);
            }
        }
        return result.stream()
                .map(row->{
                    Map<String,Object> rowMap = new LinkedHashMap<>();
                    for(Map.Entry<String,Object> entry : row.entrySet()){
                        String dbFieldName = entry.getKey();
                        Object value = entry.getValue();

                        String header = map.get(dbFieldName);
                        if(header !=null){
                            rowMap.put(header,value);
                        }else{
                            rowMap.put(dbFieldName,value);
                        }
                    }
                    return rowMap;
                })
                .collect(Collectors.toList());
    }

    @Override
    public FilesEntity getFileById(Long fileId) {
        return filesReadOnlyMapper.selectById(fileId);
    }

    private List<FieldMappingEntity> listOrderMappings(String tableName) {
        LambdaQueryWrapper<FieldMappingEntity> lambdaQueryWrapper = new LambdaQueryWrapper<>();
        lambdaQueryWrapper.eq(FieldMappingEntity::getTableName, tableName)
                .orderByAsc(FieldMappingEntity::getFieldOrder)
                .orderByAsc(FieldMappingEntity::getId);
        return fieldMappingReadOnlyMapper.selectList(lambdaQueryWrapper);
    }
}
