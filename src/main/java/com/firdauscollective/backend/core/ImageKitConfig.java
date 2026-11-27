package com.firdauscollective.backend.core;

import io.imagekit.client.ImageKitClient;
import io.imagekit.client.okhttp.ImageKitOkHttpClient;
import org.springframework.beans.factory.annotation.Value;
import org.springframework.context.annotation.Bean;
import org.springframework.context.annotation.Configuration;
import org.springframework.util.StringUtils;

@Configuration
public class ImageKitConfig {

    @Bean
    public ImageKitClient imageKitClient(@Value("${imagekit.private-key:}") String privateKey) {
        if (!StringUtils.hasText(privateKey)) {
            throw new IllegalStateException("imagekit.private-key is required");
        }

        return ImageKitOkHttpClient.builder()
                .privateKey(privateKey)
                .build();
    }
}
