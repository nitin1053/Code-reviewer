package com.example.aicodereview.config;

import org.springframework.beans.factory.annotation.Value;
import org.springframework.context.annotation.Configuration;
import org.springframework.web.servlet.config.annotation.CorsRegistry;
import org.springframework.web.servlet.config.annotation.InterceptorRegistry;
import org.springframework.web.servlet.config.annotation.WebMvcConfigurer;

import java.util.Arrays;

@Configuration
public class WebConfig implements WebMvcConfigurer {
    private final String[] frontendOrigins;
    private final AccessControlInterceptor accessControlInterceptor;

    public WebConfig(
            @Value("${app.frontend-origin:http://localhost:3000}") String frontendOrigin,
            AccessControlInterceptor accessControlInterceptor
    ) {
        this.frontendOrigins = Arrays.stream(frontendOrigin.split(","))
                .map(String::trim)
                .toArray(String[]::new);
        this.accessControlInterceptor = accessControlInterceptor;
    }

    @Override
    public void addCorsMappings(CorsRegistry registry) {
        registry.addMapping("/api/**")
                .allowedOrigins(frontendOrigins)
                .allowedMethods("GET", "POST", "OPTIONS")
                .allowedHeaders("Content-Type")
                .allowCredentials(true);
    }

    @Override
    public void addInterceptors(InterceptorRegistry registry) {
        registry.addInterceptor(accessControlInterceptor)
                .addPathPatterns("/api/**")
                .excludePathPatterns("/api/health", "/api/session");
    }
}
