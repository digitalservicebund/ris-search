package de.bund.digitalservice.ris.search.config;

import org.springframework.boot.context.properties.ConfigurationProperties;

/**
 * Configures per document type whether the html is served from the bucket or transformed at query
 * time.
 *
 * @param caseLaw serve case law html from the bucket
 * @param norm serve norm html from the bucket
 * @param literature serve literature html from the bucket
 */
@ConfigurationProperties(prefix = "html.serve-from-bucket")
public record ServeHtmlFromBucket(boolean caseLaw, boolean norm, boolean literature) {}
