package com.portalblox;

import static org.junit.jupiter.api.Assertions.assertEquals;

import org.junit.jupiter.api.Test;
import org.junit.jupiter.api.condition.DisabledIfEnvironmentVariable;
import org.springframework.boot.test.context.ConfigDataApplicationContextInitializer;
import org.springframework.boot.test.context.runner.ApplicationContextRunner;

class ConfiguracaoBlingTest {

	private final ApplicationContextRunner contextRunner = new ApplicationContextRunner()
			.withInitializer(new ConfigDataApplicationContextInitializer());

	@Test
	@DisabledIfEnvironmentVariable(named = "BLING_API_URL", matches = ".*")
	void usaAUrlPadraoQuandoNaoHaVariavelDeAmbiente() {
		contextRunner.run(context -> assertEquals("http://localhost:3002/Api/v3",
				context.getEnvironment().getProperty("bling.api.url")));
	}

	@Test
	void usaAUrlDefinidaNoAmbiente() {
		contextRunner.withPropertyValues("BLING_API_URL=https://bling.exemplo.com/Api/v3")
				.run(context -> assertEquals("https://bling.exemplo.com/Api/v3",
						context.getEnvironment().getProperty("bling.api.url")));
	}

	@Test
	@DisabledIfEnvironmentVariable(named = "BLING_API_TOKEN", matches = ".*")
	void usaOTokenPadraoQuandoNaoHaVariavelDeAmbiente() {
		contextRunner.run(context -> assertEquals("bling-test-token",
				context.getEnvironment().getProperty("bling.api.token")));
	}

	@Test
	void usaOTokenDefinidoNoAmbiente() {
		contextRunner.withPropertyValues("BLING_API_TOKEN=token-de-teste")
				.run(context -> assertEquals("token-de-teste",
						context.getEnvironment().getProperty("bling.api.token")));
	}

	@Test
	void usaOsTimeoutsPadrao() {
		contextRunner.run(context -> {
			assertEquals("3s", context.getEnvironment().getProperty("bling.api.connect-timeout"));
			assertEquals("10s", context.getEnvironment().getProperty("bling.api.read-timeout"));
		});
	}

}
