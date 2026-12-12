package io.github.precavidos.vagaviva.jobposting;

import java.time.Clock;
import java.time.Duration;
import java.time.Instant;
import java.util.Map;
import java.util.concurrent.ConcurrentHashMap;

import jakarta.servlet.http.HttpServletRequest;

import org.springframework.beans.factory.annotation.Autowired;
import org.springframework.beans.factory.annotation.Value;
import org.springframework.stereotype.Component;

/**
 * Caps how many job posting pages one client can have read per window. The
 * routes need no login and every read can spend a Firecrawl credit, so without
 * a cap one client could spend them all. {@link PageReadLimiter} caps reads at
 * once; this caps them over time.
 *
 * <p>
 * The client is the address Render's proxy appended last to
 * {@code X-Forwarded-For}: the entries before it come from the client and can
 * be forged. Without the header (local runs, tests) it is the socket address.
 * The address is kept in memory only for the window and never logged.
 */
@Component
class ClientRateLimiter {

	static final int MAX_READS = 20;

	static final Duration WINDOW = Duration.ofMinutes(10);

	/** Past this many clients, finished windows are dropped before a new one is added. */
	private static final int PRUNE_ABOVE = 10_000;

	private final int maxReads;

	private final Duration window;

	private final Clock clock;

	private final Map<String, Window> windows = new ConcurrentHashMap<>();

	@Autowired
	ClientRateLimiter(@Value("${vagaviva.job-postings.max-reads-per-client:" + MAX_READS + "}") int maxReads,
			Clock clock) {
		this(maxReads, WINDOW, clock);
	}

	ClientRateLimiter(int maxReads, Duration window, Clock clock) {
		this.maxReads = maxReads;
		this.window = window;
		this.clock = clock;
	}

	/** Counts one read for the request's client, or throws {@link TooManyRequestsException}. */
	void check(HttpServletRequest request) {
		Instant now = clock.instant();
		if (windows.size() > PRUNE_ABOVE) {
			windows.values().removeIf((w) -> !now.isBefore(w.end()));
		}
		Window counted = windows.compute(client(request),
				(key, current) -> (current == null || !now.isBefore(current.end())) ? new Window(now.plus(window), 1)
						: new Window(current.end(), current.reads() + 1));
		if (counted.reads() > maxReads) {
			throw new TooManyRequestsException();
		}
	}

	private static String client(HttpServletRequest request) {
		String forwarded = request.getHeader("X-Forwarded-For");
		if (forwarded != null && !forwarded.isBlank()) {
			String last = forwarded.substring(forwarded.lastIndexOf(',') + 1).strip();
			if (!last.isEmpty()) {
				return last;
			}
		}
		return request.getRemoteAddr();
	}

	private record Window(Instant end, int reads) {
	}

}
