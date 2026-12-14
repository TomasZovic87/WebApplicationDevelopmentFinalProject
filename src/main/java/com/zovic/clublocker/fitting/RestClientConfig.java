package com.zovic.clublocker.fitting;

import org.springframework.beans.factory.annotation.Value;
import org.springframework.boot.web.client.RestTemplateBuilder;
import org.springframework.context.annotation.Bean;
import org.springframework.context.annotation.Configuration;
import org.springframework.web.client.RestTemplate;

import java.time.Duration;

/**
 * RestTemplate used to call the Fitting Service.
 * Short timeouts, so a service that is down or hanging makes a page wait at most a few seconds
 * before Club Locker shows its "service offline" banner instead.
 */
@Configuration
public class RestClientConfig {

    @Bean
    public RestTemplate fittingRestTemplate(RestTemplateBuilder builder,
                                            @Value("${fitting.service.url}") String baseUrl) {
        return builder
                .rootUri(baseUrl)
                .setConnectTimeout(Duration.ofSeconds(2))
                .setReadTimeout(Duration.ofSeconds(4))
                .build();
    }
}
