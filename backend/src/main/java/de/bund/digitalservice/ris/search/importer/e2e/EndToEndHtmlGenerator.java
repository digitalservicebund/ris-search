package de.bund.digitalservice.ris.search.importer.e2e;

import de.bund.digitalservice.ris.html.service.xslt.CaselawXsltTransformer;
import de.bund.digitalservice.ris.search.controller.api.RechtsprechungController;
import de.bund.digitalservice.ris.search.exception.ObjectStoreServiceException;
import de.bund.digitalservice.ris.search.repository.objectstorage.CaseLawBucket;
import de.bund.digitalservice.ris.search.repository.objectstorage.ObjectStorage;
import de.bund.digitalservice.ris.search.service.ChangelogService;
import java.util.Optional;
import java.util.function.Function;
import org.apache.logging.log4j.LogManager;
import org.apache.logging.log4j.Logger;
import org.springframework.context.annotation.Profile;
import org.springframework.stereotype.Component;

/**
 * Renders the html for all case law and literature documents in the e2e buckets and stores it next
 * to the xml, so that the html can be served from the bucket in e2e tests.
 */
@Profile("e2e")
@Component
public class EndToEndHtmlGenerator {

  private static final Logger logger = LogManager.getLogger(EndToEndHtmlGenerator.class);
  private static final String XML_EXTENSION = ".xml";
  private static final String HTML_EXTENSION = ".html";
  private static final String KEY_DELIMITER = "/";

  private final CaseLawBucket caseLawBucket;
  private final CaselawXsltTransformer caselawXsltTransformer;

  /**
   * Construct an EndToEndHtmlGenerator.
   *
   * @param caseLawBucket bucket holding the case law documents
   * @param caselawXsltTransformer transformer used to render case law html
   */
  public EndToEndHtmlGenerator(
      CaseLawBucket caseLawBucket, CaselawXsltTransformer caselawXsltTransformer) {
    this.caseLawBucket = caseLawBucket;
    this.caselawXsltTransformer = caselawXsltTransformer;
  }

  /**
   * Renders and stores the html for every case law document ({@code DOCNR/DOCNR.xml}).
   *
   * @throws ObjectStoreServiceException if an xml file cannot be read from the bucket
   */
  public void generateCaseLaw() throws ObjectStoreServiceException {
    for (String key : caseLawBucket.getAllKeys()) {
      Optional<String> documentNumber = getDocumentNumber(key);
      if (documentNumber.isPresent()) {
        String resourceBasePath =
            RechtsprechungController.getResourceBasePath(documentNumber.get());
        generate(
            caseLawBucket, key, xml -> caselawXsltTransformer.transform(xml, resourceBasePath));
      }
    }
  }

  private void generate(ObjectStorage bucket, String xmlKey, Function<byte[], String> transform)
      throws ObjectStoreServiceException {
    Optional<byte[]> xml = bucket.get(xmlKey);
    if (xml.isEmpty()) {
      return;
    }

    String htmlKey = xmlKey.substring(0, xmlKey.length() - XML_EXTENSION.length()) + HTML_EXTENSION;
    try {
      bucket.save(htmlKey, transform.apply(xml.get()));
    } catch (RuntimeException e) {
      logger.warn("Could not generate html for {}", xmlKey, e);
    }
  }

  /**
   * Returns the document number if the key points to a document's main xml file ({@code
   * DOCNR/DOCNR.xml}).
   */
  private static Optional<String> getDocumentNumber(String key) {
    if (!key.endsWith(XML_EXTENSION) || key.startsWith(ChangelogService.CHANGELOGS_PREFIX)) {
      return Optional.empty();
    }

    String[] parts = key.substring(0, key.length() - XML_EXTENSION.length()).split(KEY_DELIMITER);
    if (parts.length != 2 || !parts[0].equals(parts[1])) {
      return Optional.empty();
    }
    return Optional.of(parts[0]);
  }
}
