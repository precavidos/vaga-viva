package io.github.precavidos.vagaviva.jobposting;

import static org.assertj.core.api.Assertions.assertThatCode;
import static org.assertj.core.api.Assertions.assertThatThrownBy;

import java.time.Clock;
import java.time.Duration;
import java.time.Instant;
import java.time.ZoneOffset;

import org.junit.jupiter.api.Test;
import org.springframework.mock.web.MockHttpServletRequest;

class ClientRateLimiterTests {

	private final MutableClock clock = new MutableClock(Instant.parse("2026-12-12T12:00:00Z"));

	private final ClientRateLimiter limiter = new ClientRateLimiter(2, Duration.ofMinutes(10), clock);

	@Test
	void letsAClientReadUpToTheLimitInAWindow() {
		var request = from("203.0.113.7");

		assertThatCode(() -> {
			limiter.check(request);
			limiter.check(request);
		}).doesNotThrowAnyException();
		assertThatThrownBy(() -> limiter.check(request)).isInstanceOf(TooManyRequestsException.class);
	}

	@Test
	void countsEachClientApart() {
		limiter.check(from("203.0.113.7"));
		limiter.check(from("203.0.113.7"));

		assertThatCode(() -> limiter.check(from("198.51.100.4"))).doesNotThrowAnyException();
	}

	@Test
	void startsAgainWhenTheWindowEnds() {
		var request = from("203.0.113.7");
		limiter.check(request);
		limiter.check(request);

		clock.advance(Duration.ofMinutes(10));

		assertThatCode(() -> limiter.check(request)).doesNotThrowAnyException();
	}

	@Test
	void usesTheAddressTheProxyAppendedNotOneTheClientSent() {
		var first = from("10.0.0.1");
		first.addHeader("X-Forwarded-For", "1.1.1.1, 203.0.113.7");
		var second = from("10.0.0.1");
		second.addHeader("X-Forwarded-For", "2.2.2.2, 203.0.113.7");
		limiter.check(first);
		limiter.check(second);

		var third = from("10.0.0.1");
		third.addHeader("X-Forwarded-For", "3.3.3.3, 203.0.113.7");
		assertThatThrownBy(() -> limiter.check(third)).isInstanceOf(TooManyRequestsException.class);
	}

	private static MockHttpServletRequest from(String address) {
		var request = new MockHttpServletRequest();
		request.setRemoteAddr(address);
		return request;
	}

	private static final class MutableClock extends Clock {

		private Instant now;

		MutableClock(Instant now) {
			this.now = now;
		}

		void advance(Duration duration) {
			now = now.plus(duration);
		}

		@Override
		public ZoneOffset getZone() {
			return ZoneOffset.UTC;
		}

		@Override
		public Clock withZone(java.time.ZoneId zone) {
			return this;
		}

		@Override
		public Instant instant() {
			return now;
		}

	}

}
