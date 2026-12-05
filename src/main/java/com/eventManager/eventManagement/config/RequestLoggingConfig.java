package com.eventManager.eventManagement.config;
import jakarta.servlet.FilterChain;
import jakarta.servlet.ServletException;
import jakarta.servlet.http.HttpServletRequest;
import jakarta.servlet.http.HttpServletResponse;
import org.slf4j.Logger;
import org.slf4j.LoggerFactory;
import org.springframework.stereotype.Component;
import org.springframework.web.filter.OncePerRequestFilter;
import java.io.IOException;

@Component
public class RequestLoggingConfig extends OncePerRequestFilter {

    private static final Logger logger = LoggerFactory
            .getLogger(RequestLoggingConfig.class);

    @Override
    protected void doFilterInternal(
            HttpServletRequest request,
            HttpServletResponse response,
            FilterChain filterChain)
            throws ServletException, IOException {

        long startTime = System.currentTimeMillis();

        String method = request.getMethod();
        String uri = request.getRequestURI();
        String queryString = request.getQueryString();
        String fullUrl = queryString != null
                ? uri + "?" + queryString : uri;

        logger.info("→ REQUEST  {} {}", method, fullUrl);

        filterChain.doFilter(request, response);

        long duration = System.currentTimeMillis() - startTime;
        int status = response.getStatus();

        logger.info("← RESPONSE {} {} | Status: {} | Time: {}ms",
                method, fullUrl, status, duration);
    }
}