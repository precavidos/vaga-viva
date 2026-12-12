package io.github.precavidos.vagaviva.jobposting;

/** One client, or everyone together, read more pages than {@link RecentReadLimiter} allows per window. */
public final class TooManyRecentReadsException extends RuntimeException {

	public TooManyRecentReadsException() {
		super("too many job posting pages read recently", null, false, false);
	}

}
