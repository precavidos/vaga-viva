package io.github.precavidos.vagaviva.webhook;

import java.util.Set;

import org.springframework.boot.context.properties.EnableConfigurationProperties;
import org.springframework.boot.web.servlet.FilterRegistrationBean;
import org.springframework.context.annotation.Bean;
import org.springframework.context.annotation.Configuration;
import org.springframework.core.Ordered;

/**
 * Puts a body limit in front of every API route: a looser one for the two
 * anonymous webhooks, whose payloads GitHub and Resend decide, and a tighter one
 * for the rest, whose bodies are small JSON.
 */
@Configuration(proxyBeanMethods = false)
@EnableConfigurationProperties(WebhookProperties.class)
class WebhookConfig {

	private static final String WEBHOOK = "/api/github/webhook";

	private static final String INBOUND_EMAIL = "/api/inbound-email";

	@Bean
	FilterRegistrationBean<BodyLimitFilter> webhookBodyLimit(WebhookProperties properties) {
		var registration = new FilterRegistrationBean<>(new BodyLimitFilter((int) properties.maxBodySize().toBytes()));
		// Exact paths: the servlet container would also match a "/api/github/webhook/" suffix, the controllers do not.
		registration.setName("webhookBodyLimit");
		registration.addUrlPatterns(WEBHOOK, INBOUND_EMAIL);
		registration.setOrder(Ordered.HIGHEST_PRECEDENCE);
		return registration;
	}

	@Bean
	FilterRegistrationBean<BodyLimitFilter> apiBodyLimit(WebhookProperties properties) {
		var registration = new FilterRegistrationBean<>(new BodyLimitFilter((int) properties.maxApiBodySize().toBytes(),
				Set.of(WEBHOOK, INBOUND_EMAIL)));
		// Two instances of one filter class: distinct names keep both registered and both run.
		registration.setName("apiBodyLimit");
		registration.addUrlPatterns("/api/*");
		registration.setOrder(Ordered.HIGHEST_PRECEDENCE + 1);
		return registration;
	}

}
