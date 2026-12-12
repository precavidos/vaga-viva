package io.github.precavidos.vagaviva.jobposting;

/** One client asked {@link ClientRateLimiter} for more page reads than a window allows. */
final class TooManyRequestsException extends RuntimeException {

	TooManyRequestsException() {
		super("too many job posting pages read by one client", null, false, false);
	}

}
