package com.portalblox;

import static org.junit.jupiter.api.Assertions.assertEquals;

import org.junit.jupiter.api.Test;
import org.springframework.boot.test.context.ConfigDataApplicationContextInitializer;
import org.springframework.boot.test.context.runner.ApplicationContextRunner;

class ConfiguracaoBlingTest {

	private final ApplicationContextRunner contextRunner = new ApplicationContextRunner()
			.withInitializer(new ConfigDataApplicationContextInitializer());

	@Test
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

}
