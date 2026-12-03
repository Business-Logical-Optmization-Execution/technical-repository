package com.portalblox.bling;

import java.net.http.HttpClient;
import org.springframework.beans.factory.annotation.Qualifier;
import org.springframework.boot.context.properties.EnableConfigurationProperties;
import org.springframework.context.annotation.Bean;
import org.springframework.context.annotation.Configuration;
import org.springframework.http.HttpHeaders;
import org.springframework.http.client.JdkClientHttpRequestFactory;
import org.springframework.web.client.RestClient;

@Configuration
@EnableConfigurationProperties(BlingProperties.class)
public class BlingConfig {

	@Bean
	RestClient blingRestClient(BlingProperties properties) {
		HttpClient httpClient = HttpClient.newBuilder()
				.connectTimeout(properties.getConnectTimeout())
				.build();
		JdkClientHttpRequestFactory requestFactory = new JdkClientHttpRequestFactory(httpClient);
		requestFactory.setReadTimeout(properties.getReadTimeout());
		return configurar(RestClient.builder(), properties)
				.requestFactory(requestFactory)
				.build();
	}

	@Bean
	BlingClient blingClient(@Qualifier("blingRestClient") RestClient restClient) {
		return new BlingClient(restClient);
	}

	static RestClient.Builder configurar(RestClient.Builder builder, BlingProperties properties) {
		return builder
				.baseUrl(properties.getUrl())
				.defaultHeader(HttpHeaders.AUTHORIZATION, "Bearer " + properties.getToken());
	}

}
