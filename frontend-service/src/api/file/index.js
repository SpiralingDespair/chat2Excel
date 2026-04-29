import request from '@/utils/request.js';

// 获取文件列表
export function getFileList(params) {
  return request({
    url: '/files/list',
    method: 'get',
    params: {
      pageNum: params.pageNum || 1,
      pageSize: params.pageSize || 20,
      fileName: params.fileName || '',
      uploadStatus: params.uploadStatus || '',
    },
  });
}

// 上传文件
export function uploadFile(formData) {
  return request({
    url: '/files/upload/single',
    method: 'post',
    data: formData,
    headers: {
      'Content-Type': 'multipart/form-data',
    },
  });
}

// 下载文件
export function downloadFile(fileId) {
  return request({
    url: '/files/download',
    method: 'get',
    params: {
      fileId,
      downloadType: 'direct',
    },
    responseType: 'blob',
  });
}

// 删除文件
export function deleteFile(data) {
  return request({
    url: '/files/delete',
    method: 'delete',
    data,
  });
}

// 获取Excel文件信息
export function getExcelInfo(fileId) {
  return request({
    url: `/files/excel/info/${fileId}`,
    method: 'get',
  });
}

// 预览Excel文件
export function previewExcel(fileId, params) {
  return request({
    url: `/files/excel/preview/${fileId}`,
    method: 'get',
    params: {
      page: params.page || 1,
      pageSize: params.pageSize || 20,
      sheetIndex: params.sheetIndex || 0,
    },
  });
}

// 恢复文件
export function restoreFile(fileId) {
  return request({
    url: `/files/restore/${fileId}`,
    method: 'post',
  });
}

// 下载修改后的文件
export function downloadModifiedFile(ossKey) {
  return request({
    url: '/files/download/modified',
    method: 'get',
    params: { ossKey },
    responseType: 'blob',
  });
}

