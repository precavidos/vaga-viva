package io.github.precavidos.vagaviva.jobposting;

import static org.assertj.core.api.Assertions.assertThat;
import static org.mockito.ArgumentMatchers.anyString;
import static org.mockito.BDDMockito.given;

import java.util.Map;

import org.junit.jupiter.api.BeforeEach;
import org.junit.jupiter.api.Test;
import org.springframework.beans.factory.annotation.Autowired;
import org.springframework.boot.test.context.SpringBootTest;
import org.springframework.boot.webmvc.test.autoconfigure.AutoConfigureMockMvc;
import org.springframework.context.annotation.Import;
import org.springframework.http.HttpStatus;
import org.springframework.http.MediaType;
import org.springframework.test.annotation.DirtiesContext;
import org.springframework.test.context.bean.override.mockito.MockitoBean;
import org.springframework.test.web.servlet.assertj.MockMvcTester;
import org.springframework.test.web.servlet.assertj.MvcTestResult;
import tools.jackson.databind.json.JsonMapper;

import io.github.precavidos.vagaviva.TestcontainersConfiguration;

/**
 * The read limits through the whole request chain, forwarded-header filter
 * included: real requests, with only the page download stubbed.
 */
@Import(TestcontainersConfiguration.class)
@SpringBootTest(properties = { "vagaviva.job-postings.read-limit.per-client=2",
		"vagaviva.job-postings.read-limit.total=3" })
@AutoConfigureMockMvc
@DirtiesContext(classMode = DirtiesContext.ClassMode.AFTER_EACH_TEST_METHOD)
class JobPostingUrlReadLimitApiTests {

	private static final String URL = "https://vagas.exemplo.test/vaga-123";

	private static final JsonMapper JSON = JsonMapper.builder().build();

	@Autowired
	MockMvcTester mvc;

	@MockitoBean
	JobPostingFetcher fetcher;

	@BeforeEach
	void pagesCannotBeDownloaded() {
		given(fetcher.fetch(anyString())).willThrow(new PageFetchException());
	}

	@Test
	void refusesAClientPastItsReads() {
		assertThat(post(null)).hasStatus(HttpStatus.BAD_GATEWAY);
		assertThat(post(null)).hasStatus(HttpStatus.BAD_GATEWAY);

		assertThat(post(null)).hasStatus(HttpStatus.TOO_MANY_REQUESTS);
	}

	@Test
	void refusesEveryonePastTheTotalWhateverAddressTheyClaim() {
		assertThat(post("203.0.113.1")).hasStatus(HttpStatus.BAD_GATEWAY);
		assertThat(post("203.0.113.2")).hasStatus(HttpStatus.BAD_GATEWAY);
		assertThat(post("203.0.113.3")).hasStatus(HttpStatus.BAD_GATEWAY);

		assertThat(post("203.0.113.4")).hasStatus(HttpStatus.TOO_MANY_REQUESTS);
	}

	private MvcTestResult post(String forwardedFor) {
		var request = mvc.post()
			.uri("/api/job-postings/text-from-url")
			.contentType(MediaType.APPLICATION_JSON)
			.content(JSON.writeValueAsString(Map.of("url", URL)));
		if (forwardedFor != null) {
			request = request.header("X-Forwarded-For", forwardedFor);
		}
		return request.exchange();
	}

}
