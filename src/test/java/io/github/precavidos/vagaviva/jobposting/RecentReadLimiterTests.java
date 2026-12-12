package io.github.precavidos.vagaviva.jobposting;

import static org.assertj.core.api.Assertions.assertThat;
import static org.assertj.core.api.Assertions.assertThatCode;
import static org.assertj.core.api.Assertions.assertThatThrownBy;

import java.time.Clock;
import java.time.Duration;
import java.time.Instant;
import java.time.ZoneId;
import java.time.ZoneOffset;

import org.junit.jupiter.api.Test;
import org.springframework.mock.web.MockHttpServletRequest;

class RecentReadLimiterTests {

	private final MutableClock clock = new MutableClock(Instant.parse("2026-12-12T12:00:00Z"));

	private final RecentReadLimiter limiter = new RecentReadLimiter(
			new ReadLimitProperties(2, 3, Duration.ofMinutes(10)), clock);

	@Test
	void letsAClientReadUpToItsLimitInAWindow() {
		limiter.check(from("203.0.113.7"));
		limiter.check(from("203.0.113.7"));

		assertThatThrownBy(() -> limiter.check(from("203.0.113.7"))).isInstanceOf(TooManyRecentReadsException.class);
	}

	@Test
	void countsEachClientApart() {
		limiter.check(from("203.0.113.7"));
		limiter.check(from("203.0.113.7"));

		assertThatCode(() -> limiter.check(from("198.51.100.4"))).doesNotThrowAnyException();
	}

	@Test
	void capsEveryoneTogetherWhateverAddressEachClaims() {
		limiter.check(from("203.0.113.1"));
		limiter.check(from("203.0.113.2"));
		limiter.check(from("203.0.113.3"));

		assertThatThrownBy(() -> limiter.check(from("203.0.113.4"))).isInstanceOf(TooManyRecentReadsException.class);
	}

	@Test
	void startsAgainWhenTheWindowEnds() {
		limiter.check(from("203.0.113.7"));
		limiter.check(from("203.0.113.7"));
		limiter.check(from("198.51.100.4"));

		clock.advance(Duration.ofMinutes(10));

		assertThatCode(() -> limiter.check(from("203.0.113.7"))).doesNotThrowAnyException();
	}

	@Test
	void forgetsAClientOnceItsWindowEnds() {
		limiter.check(from("203.0.113.7"));

		clock.advance(Duration.ofMinutes(10));
		limiter.check(from("198.51.100.4"));

		assertThat(limiter.clientsHeld()).isEqualTo(1);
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
		public Clock withZone(ZoneId zone) {
			return this;
		}

		@Override
		public Instant instant() {
			return now;
		}

	}

}
