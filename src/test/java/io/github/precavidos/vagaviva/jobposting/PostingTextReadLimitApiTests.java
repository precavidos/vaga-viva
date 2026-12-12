package io.github.precavidos.vagaviva.jobposting;

import static org.assertj.core.api.Assertions.assertThat;
import static org.mockito.ArgumentMatchers.anyString;
import static org.mockito.BDDMockito.given;
import static org.mockito.Mockito.times;
import static org.mockito.Mockito.verify;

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

import io.github.precavidos.vagaviva.TestcontainersConfiguration;

/**
 * The company-watch posting text route spends from the same read budget as the job posting
 * routes, through the whole request chain: real requests, with only the page
 * download and Firecrawl stubbed. Company watch needs both its secret and a
 * Firecrawl key to be on.
 */
@Import(TestcontainersConfiguration.class)
@SpringBootTest(properties = { "COMPANY_WATCH_SECRET=watch-secret", "vagaviva.firecrawl.api-key=fc-test",
		"vagaviva.job-postings.read-limit.per-client=2", "vagaviva.job-postings.read-limit.total=100" })
@AutoConfigureMockMvc
@DirtiesContext(classMode = DirtiesContext.ClassMode.AFTER_EACH_TEST_METHOD)
class PostingTextReadLimitApiTests {

	private static final String POSTING = "https://compass.gupy.io/jobs/7";

	@Autowired
	MockMvcTester mvc;

	@MockitoBean
	JobPostingFetcher fetcher;

	@MockitoBean
	RenderedPageReader rendered;

	@BeforeEach
	void pagesCannotBeDownloaded() {
		given(fetcher.fetch(anyString())).willThrow(new PageFetchException());
	}

	@Test
	void refusesAClientPastItsReadsWithoutReadingThePage() {
		assertThat(postingText(POSTING)).hasStatus(HttpStatus.UNPROCESSABLE_CONTENT);
		assertThat(postingText(POSTING)).hasStatus(HttpStatus.UNPROCESSABLE_CONTENT);

		assertThat(postingText(POSTING)).hasStatus(HttpStatus.TOO_MANY_REQUESTS)
			.bodyJson()
			.extractingPath("$.detail")
			.asString()
			.startsWith("Muitas páginas de vaga foram lidas em pouco tempo.");
		verify(fetcher, times(2)).fetch(POSTING);
	}

	@Test
	void sharesTheBudgetWithTheJobPostingRoutes() {
		assertThat(textFromUrl(POSTING)).hasStatus(HttpStatus.BAD_GATEWAY);
		assertThat(textFromUrl(POSTING)).hasStatus(HttpStatus.BAD_GATEWAY);

		assertThat(postingText(POSTING)).hasStatus(HttpStatus.TOO_MANY_REQUESTS);
	}

	@Test
	void doesNotCountLinksItRefuses() {
		assertThat(postingText("https://www.catho.com.br/vagas/1")).hasStatus(HttpStatus.BAD_REQUEST);
		assertThat(postingText("https://www.catho.com.br/vagas/2")).hasStatus(HttpStatus.BAD_REQUEST);
		assertThat(postingText("https://www.catho.com.br/vagas/3")).hasStatus(HttpStatus.BAD_REQUEST);

		assertThat(postingText(POSTING)).hasStatus(HttpStatus.UNPROCESSABLE_CONTENT);
	}

	private MvcTestResult postingText(String url) {
		return post("/api/company-watch/posting-text", url);
	}

	private MvcTestResult textFromUrl(String url) {
		return post("/api/job-postings/text-from-url", url);
	}

	private MvcTestResult post(String path, String url) {
		return mvc.post()
			.uri(path)
			.contentType(MediaType.APPLICATION_JSON)
			.content("{\"url\":\"" + url + "\"}")
			.exchange();
	}

}
