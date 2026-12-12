package io.github.precavidos.vagaviva.webhook;

import static java.nio.charset.StandardCharsets.UTF_8;
import static org.assertj.core.api.Assertions.assertThat;

import java.util.HexFormat;

import javax.crypto.Mac;
import javax.crypto.spec.SecretKeySpec;

import org.junit.jupiter.api.Test;
import org.springframework.beans.factory.annotation.Autowired;
import org.springframework.boot.test.context.SpringBootTest;
import org.springframework.boot.webmvc.test.autoconfigure.AutoConfigureMockMvc;
import org.springframework.context.annotation.Import;
import org.springframework.http.HttpStatus;
import org.springframework.http.MediaType;
import org.springframework.test.web.servlet.assertj.MockMvcTester;

import io.github.precavidos.vagaviva.TestcontainersConfiguration;

/**
 * With the API limit tighter than the webhooks' own, as in production, a webhook
 * body between the two still gets through: the API limit skips the webhooks.
 */
@Import(TestcontainersConfiguration.class)
@SpringBootTest(properties = { "vagaviva.webhook.max-body-size=8KB", "vagaviva.webhook.max-api-body-size=1KB",
		"vagaviva.github.app.id=1", "vagaviva.github.app.private-key=key",
		"vagaviva.github.app.webhook-secret=" + WebhookSkipsApiBodyLimitApiTests.SECRET })
@AutoConfigureMockMvc
class WebhookSkipsApiBodyLimitApiTests {

	static final String SECRET = "github-secret";

	@Autowired
	MockMvcTester mvc;

	@Test
	void aWebhookBodyAboveTheApiLimitButWithinItsOwnGetsThrough() {
		String body = "{\"zen\":\"" + "x".repeat(2_000) + "\"}";

		assertThat(mvc.post()
			.uri("/api/github/webhook")
			.header("X-GitHub-Event", "ping")
			.header("X-GitHub-Delivery", "d-skip")
			.header("X-Hub-Signature-256", "sha256=" + hmac(body))
			.contentType(MediaType.APPLICATION_JSON)
			.content(body)
			.exchange()).hasStatus(HttpStatus.ACCEPTED);
	}

	@Test
	void anotherRouteWithTheSameBodyIsRefused() {
		assertThat(mvc.post()
			.uri("/api/project-plans")
			.contentType(MediaType.APPLICATION_JSON)
			.content("{\"text\":\"" + "x".repeat(2_000) + "\"}")
			.exchange()).hasStatus(HttpStatus.CONTENT_TOO_LARGE);
	}

	private static String hmac(String text) {
		try {
			var mac = Mac.getInstance("HmacSHA256");
			mac.init(new SecretKeySpec(SECRET.getBytes(UTF_8), "HmacSHA256"));
			return HexFormat.of().formatHex(mac.doFinal(text.getBytes(UTF_8)));
		}
		catch (Exception e) {
			throw new IllegalStateException(e);
		}
	}

}
