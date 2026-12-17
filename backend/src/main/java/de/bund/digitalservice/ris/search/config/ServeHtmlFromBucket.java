package de.bund.digitalservice.ris.search.config;

import lombok.Data;
import org.springframework.boot.context.properties.ConfigurationProperties;
import org.springframework.context.annotation.Configuration;

/**
 * Configures per document type whether the html is served from the bucket or transformed at query
 * time.
 */
@ConfigurationProperties(prefix = "html.serve-from-bucket")
@Configuration
@Data
public class ServeHtmlFromBucket {
  boolean caseLaw;
  boolean literature;
}
