package com.example.common.filter;

import jakarta.servlet.*;
import jakarta.servlet.http.HttpServletRequest;
import jakarta.servlet.http.HttpServletResponse;
import lombok.extern.slf4j.Slf4j;
import org.springframework.beans.factory.annotation.Value;
import org.springframework.core.annotation.Order;
import org.springframework.stereotype.Component;

import java.io.IOException;

/**
 * 网关令牌验证过滤器
 */
@Component
@Slf4j
@Order(1)
public class GatewayTokenFilter implements Filter {

    @Value("${security.gateway.token:}")
    private String gatewayToken;

    @Value("${security.gateway.enabled:true}")
    private boolean gatewayCheckEnable;

    @Override
    public void init(FilterConfig filterConfig) throws ServletException {
        if (gatewayCheckEnable) {
            log.info("网关令牌过滤器已启动");
        }else {
            log.info("允许直接访问后端");
        }
    }

    @Override
    public void doFilter(ServletRequest servletRequest, ServletResponse servletResponse, FilterChain filterChain) throws IOException, ServletException {
        //1.拿到请求request
        HttpServletRequest httpServletRequest = (HttpServletRequest) servletRequest;
        HttpServletResponse httpServletResponse = (HttpServletResponse) servletResponse;
        String path = httpServletRequest.getRequestURI();
        String method = httpServletRequest.getMethod();

        //2.网关控制器做判断
        if(!gatewayCheckEnable) {
            filterChain.doFilter(httpServletRequest, httpServletResponse);
            return;
        }
        //3.获取网关令牌
        String gatewayToken = httpServletRequest.getHeader("X-Gateway-Token");
        if(gatewayToken == null || !gatewayToken.isEmpty()) {
            log.warn("网关令牌为空");
            unAuthorized(httpServletResponse,"禁止访问");
            return;
        }
        if(!gatewayToken.equals(this.gatewayToken)) {
            log.warn("网关令牌错误");
            unAuthorized(httpServletResponse,"禁止访问");
            return;
        }
        //4.验证网关令牌
        log.info("网关令牌验证通过：{} {}",method,path);
        filterChain.doFilter(httpServletRequest, httpServletResponse);
    }

    @Override
    public void destroy() {
        Filter.super.destroy();
    }

    /**
     * 用于处理网关令牌不存在的情况
     * @param httpServletResponse 响应
     * @param message 文案
     */
    private void unAuthorized(HttpServletResponse httpServletResponse,String message){
        httpServletResponse.setStatus(403);
        httpServletResponse.setContentType("application/json");
        String json = String.format(
                "{\"code\":%d, \"message\":\"%s\"}", 403, message
        );
        try {
            httpServletResponse.getWriter().write(json);
        } catch (IOException e) {
            throw new RuntimeException(e);
        }
    }
}
