package com.portalblox.bling;

import java.time.Duration;
import org.springframework.boot.context.properties.ConfigurationProperties;

@ConfigurationProperties("bling.api")
public class BlingProperties {

	private String url = "http://localhost:3002/Api/v3";

	private String token = "bling-test-token";

	private Duration connectTimeout = Duration.ofSeconds(3);

	private Duration readTimeout = Duration.ofSeconds(10);

	public String getUrl() { return url; }

	public void setUrl(String url) { this.url = url; }

	public String getToken() { return token; }

	public void setToken(String token) { this.token = token; }

	public Duration getConnectTimeout() { return connectTimeout; }

	public void setConnectTimeout(Duration connectTimeout) { this.connectTimeout = connectTimeout; }

	public Duration getReadTimeout() { return readTimeout; }

	public void setReadTimeout(Duration readTimeout) { this.readTimeout = readTimeout; }

}
