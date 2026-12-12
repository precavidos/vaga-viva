package io.github.precavidos.vagaviva.jobposting;

import jakarta.servlet.http.HttpServletRequest;
import jakarta.validation.Valid;
import jakarta.validation.constraints.NotBlank;
import jakarta.validation.constraints.Size;

import org.springframework.web.bind.annotation.PostMapping;
import org.springframework.web.bind.annotation.RequestBody;
import org.springframework.web.bind.annotation.RequestMapping;
import org.springframework.web.bind.annotation.RestController;

import io.github.precavidos.vagaviva.jobposting.JobPostingController.ExtractionResponse;

/**
 * Reads a job posting from the URL of a public career page and answers as if
 * its text had been pasted. The URL, the page and its text live only in memory
 * during the call: none of them is stored, logged or echoed (ADR 0003). Errors
 * are answered by {@link JobPostingUrlErrorHandler}.
 */
@RestController
@RequestMapping("/api/job-postings")
class JobPostingUrlController {

	/** Longest URL accepted; career page URLs are far shorter. */
	static final int MAX_URL_LENGTH = 2048;

	private final JobPostingReader reader;

	private final JobPostingExtractor extractor;

	private final PageReadLimiter limiter;

	private final ClientRateLimiter rateLimiter;

	JobPostingUrlController(JobPostingReader reader, JobPostingExtractor extractor, PageReadLimiter limiter,
			ClientRateLimiter rateLimiter) {
		this.reader = reader;
		this.extractor = extractor;
		this.limiter = limiter;
		this.rateLimiter = rateLimiter;
	}

	@PostMapping("/extraction/from-url")
	ExtractionResponse extractFromUrl(@Valid @RequestBody UrlExtractionRequest request, HttpServletRequest http) {
		rateLimiter.check(http);
		return ExtractionResponse
			.from(limiter.call(() -> extractor.extract(reader.text(request.url()))));
	}

	/**
	 * The posting's text, for the start page: a link pasted in the posting field is read here and the page then
	 * plans from the text as if it had been pasted, so the clipping, the plan and the repository all use it.
	 */
	@PostMapping("/text-from-url")
	PostingText textFromUrl(@Valid @RequestBody UrlExtractionRequest request, HttpServletRequest http) {
		rateLimiter.check(http);
		return new PostingText(limiter.call(() -> reader.text(request.url())));
	}

	record PostingText(String text) {
	}

	record UrlExtractionRequest(@NotBlank @Size(max = MAX_URL_LENGTH) String url) {
	}

}
