package io.github.precavidos.vagaviva.jobposting;

import java.time.Clock;
import java.time.Instant;
import java.util.Map;
import java.util.concurrent.ConcurrentHashMap;

import jakarta.servlet.http.HttpServletRequest;

/**
 * Caps how many job posting pages are read from a link per window. The routes
 * need no login and every read can spend a Firecrawl credit, so without a cap
 * anyone could spend them all. {@link PageReadLimiter} caps reads at once; this
 * caps them over time, in two ways:
 *
 * <ul>
 * <li><b>per client</b>, keyed by {@link HttpServletRequest#getRemoteAddr()}.
 * Behind Render's proxy, Spring's forwarded-header filter fills it from
 * {@code X-Forwarded-For}, which a client can forge, so this cap stops a
 * careless client, not a determined one;</li>
 * <li><b>in total</b>, across every client, which no header can dodge. It
 * bounds what one window can spend, whoever asks.</li>
 * </ul>
 *
 * Both job posting routes and the company-watch posting text share it, so
 * they share one budget.
 *
 * The address is kept in memory for the window only and never logged (ADR 0003).
 */
public class RecentReadLimiter {

	private final ReadLimitProperties limits;

	private final Clock clock;

	private final Map<String, Window> perClient = new ConcurrentHashMap<>();

	private Window total;

	RecentReadLimiter(ReadLimitProperties limits, Clock clock) {
		this.limits = limits;
		this.clock = clock;
	}

	/** Counts one read for the request's client and in total, or throws {@link TooManyRecentReadsException}. */
	public void check(HttpServletRequest request) {
		Instant now = clock.instant();
		// Addresses are kept only while their window lasts (ADR 0003). Live windows are bounded by the total cap,
		// so this stays a short walk.
		perClient.values().removeIf((w) -> !now.isBefore(w.end()));
		if (countTotal(now) > limits.total()) {
			throw new TooManyRecentReadsException();
		}
		Window counted = perClient.compute(request.getRemoteAddr(), (key, current) -> next(current, now));
		if (counted.reads() > limits.perClient()) {
			throw new TooManyRecentReadsException();
		}
	}

	/** How many client addresses are held now. */
	int clientsHeld() {
		return perClient.size();
	}

	private synchronized int countTotal(Instant now) {
		total = next(total, now);
		return total.reads();
	}

	private Window next(Window current, Instant now) {
		return (current == null || !now.isBefore(current.end())) ? new Window(now.plus(limits.window()), 1)
				: new Window(current.end(), current.reads() + 1);
	}

	private record Window(Instant end, int reads) {
	}

}
