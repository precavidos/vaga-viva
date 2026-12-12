package io.github.precavidos.vagaviva.login;

import static org.assertj.core.api.Assertions.assertThat;
import static org.springframework.security.test.web.servlet.request.SecurityMockMvcRequestPostProcessors.csrf;
import static org.springframework.security.test.web.servlet.request.SecurityMockMvcRequestPostProcessors.oauth2Login;

import org.junit.jupiter.api.Test;
import org.springframework.beans.factory.annotation.Autowired;
import org.springframework.boot.test.context.SpringBootTest;
import org.springframework.boot.webmvc.test.autoconfigure.AutoConfigureMockMvc;
import org.springframework.context.annotation.Import;
import org.springframework.http.HttpHeaders;
import org.springframework.http.HttpStatus;
import org.springframework.security.oauth2.client.registration.ClientRegistrationRepository;
import org.springframework.test.web.servlet.assertj.MockMvcTester;
import org.springframework.test.web.servlet.assertj.MvcTestResult;
import org.springframework.web.util.UriComponents;
import org.springframework.web.util.UriComponentsBuilder;

import io.github.precavidos.vagaviva.TestcontainersConfiguration;

/** Signing in with GitHub, signing out, and what a signed-out call to the API gets. */
@Import(TestcontainersConfiguration.class)
@SpringBootTest
@AutoConfigureMockMvc
class SignInApiTests {

	@Autowired
	MockMvcTester mvc;

	@Autowired
	ClientRegistrationRepository registrations;

	@Test
	void signingInRedirectsToGitHubWithStateAndPkce() {
		MvcTestResult result = mvc.get().uri("/oauth2/authorization/github").exchange();

		assertThat(result).hasStatus(HttpStatus.FOUND);
		UriComponents redirect = UriComponentsBuilder.fromUriString(result.getResponse().getRedirectedUrl()).build();
		assertThat(redirect.getScheme()).isEqualTo("https");
		assertThat(redirect.getHost()).isEqualTo("github.com");
		assertThat(redirect.getPath()).isEqualTo("/login/oauth/authorize");
		assertThat(redirect.getQueryParams().getFirst("response_type")).isEqualTo("code");
		assertThat(redirect.getQueryParams().getFirst("state")).isNotBlank();
		assertThat(redirect.getQueryParams().getFirst("code_challenge")).isNotBlank();
		assertThat(redirect.getQueryParams().getFirst("code_challenge_method")).isEqualTo("S256");
	}

	@Test
	void aSignedOutCallToTheApiGets401InsteadOfARedirectToSignIn() {
		MvcTestResult result = mvc.get().uri("/api/weekly-email").exchange();

		assertThat(result).hasStatus(HttpStatus.UNAUTHORIZED);
		assertThat(result.getResponse().getHeader(HttpHeaders.LOCATION)).isNull();
	}

	@Test
	void signingOutEndsTheSessionAndGoesHome() {
		MvcTestResult result = mvc.post()
			.uri("/logout")
			.with(oauth2Login().clientRegistration(registrations.findByRegistrationId("github")))
			.with(csrf())
			.exchange();

		assertThat(result).hasStatus(HttpStatus.FOUND).hasRedirectedUrl("/");
	}

	@Test
	void signingOutNeedsTheCsrfToken() {
		MvcTestResult result = mvc.post()
			.uri("/logout")
			.with(oauth2Login().clientRegistration(registrations.findByRegistrationId("github")))
			.exchange();

		assertThat(result).hasStatus(HttpStatus.FORBIDDEN);
	}

}
