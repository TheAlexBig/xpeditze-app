package com.big.dreamer.doccentral.config;

import org.springframework.beans.factory.annotation.Value;
import org.springframework.context.annotation.Configuration;
import org.springframework.web.servlet.config.annotation.CorsRegistry;
import org.springframework.web.servlet.config.annotation.ViewControllerRegistry;
import org.springframework.web.servlet.config.annotation.WebMvcConfigurer;

@Configuration
public class WebConfig implements WebMvcConfigurer {

    private final String[] allowedOrigins;
    private final String[] allowedOriginPatterns;

    public WebConfig(
            @Value("${app.cors.allowed-origins}") String allowedOrigins,
            @Value("${app.cors.allowed-origin-patterns}") String allowedOriginPatterns) {
        this.allowedOrigins = allowedOrigins.split(",");
        this.allowedOriginPatterns = allowedOriginPatterns.split(",");
    }

    @Override
    public void addCorsMappings(CorsRegistry registry) {
        registry.addMapping("/api/**")
                .allowedOrigins(allowedOrigins)
                .allowedOriginPatterns(allowedOriginPatterns)
                .allowedMethods("GET", "POST", "PUT", "DELETE", "OPTIONS")
                .allowedHeaders("Content-Type")
                .exposedHeaders("Content-Disposition", "X-Document-History-Id");
    }

    @Override
    public void addViewControllers(ViewControllerRegistry registry) {
        registry.addViewController("/compra-venta").setViewName("forward:/index.html");
        registry.addViewController("/mutuo").setViewName("forward:/index.html");
        registry.addViewController("/matrimonio").setViewName("forward:/index.html");
        registry.addViewController("/constitucion-de-iglesia").setViewName("forward:/index.html");
        registry.addViewController("/certificacion-de-junta-directiva").setViewName("forward:/index.html");
        registry.addViewController("/historial").setViewName("forward:/index.html");
        registry.addViewController("/configuracion").setViewName("forward:/index.html");
    }
}
