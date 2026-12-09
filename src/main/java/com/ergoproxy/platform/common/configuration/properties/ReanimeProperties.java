package com.ergoproxy.platform.common.configuration.properties;

import lombok.Getter;
import org.springframework.beans.factory.annotation.Value;
import org.springframework.context.annotation.Configuration;

import java.time.Duration;

@Getter
@Configuration
public class ReanimeProperties {

    @Value("${reanime.api.url:https://reanime.cz}")
    private String reanimeApiUrl;

    @Value("${reanime.api.path:/api/v1}")
    private String reanimeApiPath;

    @Value("${reanime.api.connect-timeout:5s}")
    private Duration connectTimeout;

    @Value("${reanime.api.read-timeout:20s}")
    private Duration readTimeout;
}
