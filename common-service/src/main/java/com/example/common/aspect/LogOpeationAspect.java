package com.example.common.aspect;

import com.example.common.annotation.LogOperation;
import com.fasterxml.jackson.core.JsonProcessingException;
import com.fasterxml.jackson.databind.ObjectMapper;
import com.fasterxml.jackson.databind.SerializationFeature;
import jakarta.servlet.http.HttpServletRequest;
import lombok.extern.slf4j.Slf4j;
import org.aspectj.lang.ProceedingJoinPoint;
import org.aspectj.lang.annotation.Around;
import org.aspectj.lang.annotation.Aspect;
import org.aspectj.lang.reflect.MethodSignature;
import org.springframework.stereotype.Component;
import org.springframework.web.context.request.RequestContextHolder;
import org.springframework.web.context.request.ServletRequestAttributes;

import java.lang.reflect.Method;


//日志切片，围绕LogOperation
@Aspect
@Component
@Slf4j
public class LogOpeationAspect {
    //用于序列化请求响应jackson的工具
    private final ObjectMapper objectMapper;

    public LogOpeationAspect(ObjectMapper objectMapper) {
        this.objectMapper = objectMapper;
        this.objectMapper.configure(SerializationFeature.FAIL_ON_EMPTY_BEANS, false);
    }
    //环绕通知
    @Around("@annotation(com.example.common.annotation.LogOperation)")
    public Object logOperation(ProceedingJoinPoint joinPoint)  {
        //1.访问的是哪个方法或接口
        Long startTime = System.currentTimeMillis();
        MethodSignature signature = (MethodSignature) joinPoint.getSignature();
        Method method = signature.getMethod();
        LogOperation logOperation = method.getAnnotation(LogOperation.class);

        String methodName = method.getName();
        String operation = logOperation.value().isEmpty()?methodName:logOperation.value();
        //2.获取请求信息
        //这是 Spring 提供的一个“黑科技”，让你能在非 Controller 类中获取到当前的 HTTP 请求（URL、Method、Header 等）。
        ServletRequestAttributes attributes = (ServletRequestAttributes) RequestContextHolder.getRequestAttributes();
        HttpServletRequest request=attributes != null ? attributes.getRequest() : null;
        //3.记录请求参数
        if(logOperation.logRequest()){
            logRequest(operation,joinPoint,request);
        }
        //4.记录响应参数
        try {
            Object result = joinPoint.proceed();
            if(logOperation.logResponse()){
                logResponse(operation,result,startTime, logOperation.logExcutionTime());
            }
            //5.返回响应结果
            return result;
        } catch (Throwable e) {
            throw new RuntimeException(e);
        }
    }

    /**
     * 记录请求参数
     * @param operation
     * @param joinPoint
     * @param request
     */
    private void logRequest(String operation,ProceedingJoinPoint joinPoint,HttpServletRequest request) {
        StringBuilder logBuilder=new StringBuilder();
        //1.加上请求描述
        logBuilder.append("[").append(operation).append("] 请求参数: ");

        //2.加上访问路由或者访问方法
        if(request !=null){
            logBuilder.append("method=").append(request.getMethod())
            .append(",url=").append(request.getRequestURI());

        //3.请求参数加上
        String queryString=request.getQueryString();
        if(queryString!=null && !queryString.isEmpty()){
            logBuilder.append(",query=").append(maskSensitiveData(queryString));
        }
        String authorization=request.getHeader("Authorization");
        if(authorization!=null){
            logBuilder.append(",authorization=").append(maskToken(authorization));
        }
        }
        //5.记录方法参数
        Object[] args = joinPoint.getArgs();
        if(args!=null && args.length>0){
            logBuilder.append(", args=[");
            //遍历方法参数
            for(int i=0;i<args.length;i++){
                if(i>0) logBuilder.append(",");
                Object arg=args[i];
                if( arg==null ){
                    logBuilder.append("null");
                } else if (isFile(arg)) {
                    //处理文件
                    logBuilder.append("name=").append(getFileName(arg));
                }else if (isHttpServletResponse(arg)){
                    logBuilder.append("下载内容,无法打印");
                }else {
                    try {
                       String argStr = maskSensitiveData(objectMapper.writeValueAsString(arg));
                       logBuilder.append(argStr);
                    } catch (JsonProcessingException e) {
                        logBuilder.append("获取参数异常");
                    }
                }
                logBuilder.append("]");
            }
            log.info(logBuilder.toString());
        }

    }

    /**
     * 记录相应参数日志
     * @param operation 操作描述
     * @param result 执行结果
     * @param startTime 起始时间
     * @param logTime 是否记录耗时
     */
    private void logResponse(String operation,Object result,long startTime,boolean logTime) {
        StringBuilder logBuilder=new StringBuilder();
        logBuilder.append("[").append(operation).append("] 响应结果: ");
        if(result==null){
            logBuilder.append("null");
        }else{
            //序列化响应结果
            try {
                String resultString = maskSensitiveData(objectMapper.writeValueAsString(result));
                logBuilder.append(resultString);
            } catch (JsonProcessingException e) {
                logBuilder.append("响应有异常");
            }
        }
    //加上访问耗时
        if(logTime){
            logBuilder.append(", 访问耗时=").append(System.currentTimeMillis() - startTime).append("ms");
        }
        log.info(logBuilder.toString());
    }
    /** 脱敏处理
     * @param data 原始字符串
     * @return 脱敏后的字符串
     * */
    private String maskSensitiveData(String data){
        //脱敏密码
        data = data.replaceAll("\"password\"\\s*:\\s*\"[^\"]*\"","\"password\":\"***\"");
        data = data.replaceAll("\"passwordHash\"\\s*:\\s*\"[^\"]*\"","\"passwordHash\":\"***\"");
        //脱敏令牌
        data = data.replaceAll("\"token\"\\s*:\\s*\"[^\"]*\"","\"token\":\"***\"");
        data = data.replaceAll("\"authorization\"\\s*:\\s*\"[^\"]*\"","\"authorization\":\"***\"");
        //脱敏邮箱
        data = data.replaceAll("\"email\"\\s*:\\s*\"[^\"]*\"","\"email\":\"***\"");
        return data;
    }

    /**
     * 令牌脱敏
     * @param token 原始令牌
     * @return 脱敏后的token
     */
    private String maskToken(String token){
        return "****";
    }

    /**
     * 根据反射判断文件是否是文件
     * @param object
     * @return
     */
    private boolean isFile (Object object){
        return object != null && object.getClass().getName().contains("MultipartFile");
    }

    /**
     * 根据反射靠对象复原文件名
     * @param object
     * @return
     */
    private String getFileName(Object object){
        try{
            Method method = object.getClass().getMethod("getOriginalFilename");
            return (String) method.invoke(object);
        }catch (Exception e){
            return "文件未知";
        }
    }

    /**
     * 根据反射判断是否需要打印对象
     * @param object
     * @return
     */
    private boolean isHttpServletResponse(Object object){
        return object != null && object.getClass().getName().contains("HttpServletResponse");
    }
}
