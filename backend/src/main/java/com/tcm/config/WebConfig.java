package com.tcm.config;

import org.springframework.beans.factory.annotation.Value;
import org.springframework.context.annotation.Configuration;
import org.springframework.web.servlet.config.annotation.CorsRegistry;
import org.springframework.web.servlet.config.annotation.InterceptorRegistry;
import org.springframework.web.servlet.config.annotation.ResourceHandlerRegistry;
import org.springframework.web.servlet.config.annotation.WebMvcConfigurer;

import java.nio.file.Files;
import java.nio.file.Path;
import java.nio.file.Paths;

/**
 * Web 层配置：
 * 1) /uploads/** 映射到项目根 uploads 目录（种子图片，断网也能显示）
 * 2) 开发期跨域，允许 5170-5177 段前端
 * 3) 注册 JWT 拦截器，放行登录、字典、项目浏览等公开读写
 */
@Configuration
public class WebConfig implements WebMvcConfigurer {

    private final JwtInterceptor jwtInterceptor;

    @Value("${app.upload-dir:./uploads}")
    private String uploadDir;

    public WebConfig(JwtInterceptor jwtInterceptor) {
        this.jwtInterceptor = jwtInterceptor;
    }

    @Override
    public void addResourceHandlers(ResourceHandlerRegistry registry) {
        Path dir = Paths.get(uploadDir).toAbsolutePath().normalize();
        // 兜底：工作目录在 backend/ 下时回退到上一级 uploads
        if (!Files.exists(dir)) {
            Path alt = Paths.get("..").toAbsolutePath().normalize().resolve("uploads");
            if (Files.exists(alt)) {
                dir = alt;
            }
        }
        registry.addResourceHandler("/uploads/**").addResourceLocations(dir.toUri().toString());
    }

    @Override
    public void addCorsMappings(CorsRegistry registry) {
        registry.addMapping("/**")
                .allowedOriginPatterns("*")
                .allowedMethods("GET", "POST", "PUT", "DELETE", "OPTIONS")
                .allowedHeaders("*")
                .exposedHeaders("Content-Disposition")
                .allowCredentials(true)
                .maxAge(3600);
    }

    @Override
    public void addInterceptors(InterceptorRegistry registry) {
        registry.addInterceptor(jwtInterceptor)
                .addPathPatterns("/api/**")
                .excludePathPatterns(
                        "/api/auth/login",
                        "/api/dict/**",
                        "/api/item/list",
                        "/api/item/*",
                        "/api/therapist/available",
                        "/api/schedule/slots",
                        "/api/stat/summary",
                        "/error"
                );
    }
}
