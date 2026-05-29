package com.fiap.centimeterx.config;

import org.springframework.context.annotation.Configuration;
import org.springframework.web.method.HandlerTypePredicate;
import org.springframework.web.servlet.config.annotation.PathMatchConfigurer;
import org.springframework.web.servlet.config.annotation.WebMvcConfigurer;

/**
 * Aplica o prefixo {@code /api/v1} somente aos controllers REST, sem afetar o
 * Web Service SOAP (servlet próprio em {@code /ws}), o Actuator ({@code /actuator})
 * nem o Swagger. Mantém o versionamento da API exigido pelo contrato.
 */
@Configuration
public class WebMvcConfig implements WebMvcConfigurer {

    public static final String API_PREFIX = "/api/v1";

    @Override
    public void configurePathMatch(PathMatchConfigurer configurer) {
        configurer.addPathPrefix(API_PREFIX,
                HandlerTypePredicate.forBasePackage("com.fiap.centimeterx.controllers"));
    }
}
