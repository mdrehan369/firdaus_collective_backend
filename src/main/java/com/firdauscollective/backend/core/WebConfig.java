package com.firdauscollective.backend.core;

import org.springframework.context.annotation.Configuration;
import org.springframework.web.method.HandlerTypePredicate;
import org.springframework.web.servlet.config.annotation.PathMatchConfigurer;
import org.springframework.web.servlet.config.annotation.WebMvcConfigurer;

@Configuration
public class WebConfig implements WebMvcConfigurer {

    @Override
    public void configurePathMatch(PathMatchConfigurer configurer) {
        configurer.addPathPrefix(
                "/api/v1/admin",
                HandlerTypePredicate.forBasePackage("com.firdauscollective.backend.controllers.admin")
        );
        configurer.addPathPrefix(
                "/api/v1/auth",
                HandlerTypePredicate.forBasePackage("com.firdauscollective.backend.controllers.auth")
        );
        configurer.addPathPrefix(
                "/api/v1",
                HandlerTypePredicate.forBasePackage("com.firdauscollective.backend.controllers.client")
        );
    }
}