package io.github.precavidos.vagaviva.jobposting;

import java.time.Duration;

import org.springframework.boot.context.properties.ConfigurationProperties;
import org.springframework.boot.context.properties.bind.DefaultValue;

/**
 * How many job posting pages can be read from a link per {@code window}: by one
 * client, and by everyone together. See {@link RecentReadLimiter}.
 */
@ConfigurationProperties("vagaviva.job-postings.read-limit")
record ReadLimitProperties(@DefaultValue("20") int perClient, @DefaultValue("200") int total,
		@DefaultValue("10m") Duration window) {
}
