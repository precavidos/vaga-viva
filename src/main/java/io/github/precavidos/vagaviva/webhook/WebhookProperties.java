package io.github.precavidos.vagaviva.webhook;

import org.springframework.boot.context.properties.ConfigurationProperties;
import org.springframework.boot.context.properties.bind.DefaultValue;
import org.springframework.util.unit.DataSize;

/**
 * Request body limits: one for the anonymous webhooks (GitHub and Resend), whose
 * payloads those services decide, and a tighter one for every other API route.
 *
 * @param maxBodySize the largest body the webhooks accept; a bigger one gets a 413 before it is read
 * @param maxApiBodySize the largest body any other {@code /api/*} route accepts; a bigger one gets a 413 before it
 * is parsed
 */
@ConfigurationProperties("vagaviva.webhook")
public record WebhookProperties(@DefaultValue("1MB") DataSize maxBodySize,
		@DefaultValue("256KB") DataSize maxApiBodySize) {

	public WebhookProperties {
		if (maxBodySize == null || maxBodySize.toBytes() < 1 || maxBodySize.toBytes() >= Integer.MAX_VALUE) {
			throw new IllegalArgumentException("vagaviva.webhook.max-body-size must be between 1 byte and 2 GB");
		}
		if (maxApiBodySize == null || maxApiBodySize.toBytes() < 1 || maxApiBodySize.toBytes() >= Integer.MAX_VALUE) {
			throw new IllegalArgumentException("vagaviva.webhook.max-api-body-size must be between 1 byte and 2 GB");
		}
	}

}
