package com.example.common.annotation;

import java.lang.annotation.ElementType;
import java.lang.annotation.Retention;
import java.lang.annotation.RetentionPolicy;
import java.lang.annotation.Target;

@Target(ElementType.METHOD)
//RUNTIME 表示该注解在程序运行时依然存在，可以通过 Java 反射机制 读取到。这对于 AOP 动态拦截方法并获取注解内容至关重要。
@Retention(RetentionPolicy.RUNTIME)
public @interface LogOperation {
    //操作表示 表示业务含有
    String value() default "";

    //是否需要记录请求参数
    boolean logRequest() default true;
    //是否记录相应参数
    boolean logResponse() default true;
    //是否记录接口调用耗时
    boolean logExcutionTime() default true;
}
