package io.github.precavidos.vagaviva.github;

import static org.assertj.core.api.Assertions.assertThat;

import java.io.IOException;
import java.net.InetAddress;
import java.net.InetSocketAddress;
import java.nio.charset.StandardCharsets;
import java.util.List;
import java.util.concurrent.CopyOnWriteArrayList;

import org.junit.jupiter.api.AfterEach;
import org.junit.jupiter.api.BeforeEach;
import org.junit.jupiter.api.Test;
import org.springframework.beans.factory.annotation.Autowired;
import org.springframework.boot.autoconfigure.ImportAutoConfiguration;
import org.springframework.boot.autoconfigure.ssl.SslAutoConfiguration;
import org.springframework.boot.http.client.autoconfigure.HttpClientAutoConfiguration;
import org.springframework.boot.http.client.autoconfigure.imperative.ImperativeHttpClientAutoConfiguration;
import org.springframework.boot.restclient.autoconfigure.RestClientAutoConfiguration;
import org.springframework.boot.test.context.SpringBootTest;
import org.springframework.context.annotation.Configuration;
import org.springframework.http.HttpHeaders;
import org.springframework.http.HttpStatus;
import org.springframework.web.client.RestClient;

import com.sun.net.httpserver.Headers;
import com.sun.net.httpserver.HttpExchange;
import com.sun.net.httpserver.HttpServer;

/**
 * Artifact downloads with the {@link RestClient.Builder} the application gets
 * from Spring Boot, so {@code spring.http.clients.redirects} from
 * application.yaml applies, against real loopback servers: GitHub answers 302
 * to a storage host, which must never see the student's token.
 */
@SpringBootTest(webEnvironment = SpringBootTest.WebEnvironment.NONE)
@ImportAutoConfiguration({ SslAutoConfiguration.class, HttpClientAutoConfiguration.class,
		ImperativeHttpClientAutoConfiguration.class, RestClientAutoConfiguration.class })
class GitHubClientRedirectTests {

	private static final String TOKEN = "ghu_test_token";

	private static final byte[] ZIP = "PK fake zip".getBytes(StandardCharsets.UTF_8);

	@Configuration(proxyBeanMethods = false)
	static class NoApplication {

	}

	@Autowired
	RestClient.Builder builder;

	private final List<Headers> storageRequests = new CopyOnWriteArrayList<>();

	private HttpServer github;

	private HttpServer storage;

	@BeforeEach
	void startServers() throws IOException {
		storage = loopbackServer();
		storage.createContext("/artifact.zip", (exchange) -> {
			storageRequests.add(exchange.getRequestHeaders());
			respond(exchange, 200, ZIP);
		});
		storage.start();
		github = loopbackServer();
		github.createContext("/repos/maria/vaga-viva-clinica/actions/artifacts/7/zip", (exchange) -> {
			exchange.getResponseHeaders().add(HttpHeaders.LOCATION, storageUrl() + "/artifact.zip?sig=signed");
			respond(exchange, 302, new byte[0]);
		});
		github.start();
	}

	@AfterEach
	void stopServers() {
		github.stop(0);
		storage.stop(0);
	}

	@Test
	void theSharedHttpClientDoesNotFollowRedirects() {
		var response = builder.build()
			.get()
			.uri(githubUrl() + "/repos/maria/vaga-viva-clinica/actions/artifacts/7/zip")
			.retrieve()
			.toBodilessEntity();

		assertThat(response.getStatusCode()).isEqualTo(HttpStatus.FOUND);
		assertThat(storageRequests).isEmpty();
	}

	@Test
	void downloadsAnArtifactFromTheStorageHostWithoutSendingItTheToken() {
		var client = new GitHubClient(builder, new GitHubProperties(githubUrl()));

		byte[] zip = client.downloadArtifact(TOKEN, "maria/vaga-viva-clinica", 7);

		assertThat(zip).isEqualTo(ZIP);
		assertThat(storageRequests).singleElement().satisfies((headers) -> {
			assertThat(headers.containsKey(HttpHeaders.AUTHORIZATION)).isFalse();
			assertThat(headers.getFirst(HttpHeaders.ACCEPT)).isEqualTo("*/*");
		});
	}

	private String githubUrl() {
		return "http://127.0.0.1:" + github.getAddress().getPort();
	}

	private String storageUrl() {
		return "http://127.0.0.1:" + storage.getAddress().getPort();
	}

	private static HttpServer loopbackServer() throws IOException {
		return HttpServer.create(new InetSocketAddress(InetAddress.getLoopbackAddress(), 0), 0);
	}

	private static void respond(HttpExchange exchange, int status, byte[] body) throws IOException {
		try (exchange) {
			exchange.sendResponseHeaders(status, body.length == 0 ? -1 : body.length);
			if (body.length > 0) {
				exchange.getResponseBody().write(body);
			}
		}
	}

}
