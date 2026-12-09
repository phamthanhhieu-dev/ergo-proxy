package com.ergoproxy.platform.common.configuration.client;

import com.ergoproxy.platform.common.configuration.logging.HttpLoggingInterceptor;
import com.ergoproxy.platform.common.configuration.properties.ReanimeProperties;
import org.springframework.http.client.SimpleClientHttpRequestFactory;
import org.springframework.stereotype.Component;
import org.springframework.web.client.RestClient;

@Component
public class ReanimeConfiguration {

    private final RestClient restClient;

    public ReanimeConfiguration(ReanimeProperties reanimeProperties, HttpLoggingInterceptor httpLoggingInterceptor) {
        SimpleClientHttpRequestFactory factory = new SimpleClientHttpRequestFactory();
        factory.setConnectTimeout(reanimeProperties.getConnectTimeout());
        factory.setReadTimeout(reanimeProperties.getReadTimeout());
        RestClient client = RestClient.builder()
            .baseUrl(reanimeProperties.getReanimeApiUrl())
            .requestFactory(factory)
            .requestInterceptor(httpLoggingInterceptor)
            .build();
        this.restClient = client;
    }

    public RestClient.RequestHeadersUriSpec<?> get() {
        return restClient.get();
    }
}
