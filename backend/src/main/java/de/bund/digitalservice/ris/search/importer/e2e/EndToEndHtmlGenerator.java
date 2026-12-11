package de.bund.digitalservice.ris.search.importer.e2e;

import de.bund.digitalservice.ris.html.service.xslt.CaselawXsltTransformer;
import de.bund.digitalservice.ris.html.service.xslt.SliLiteratureV1XsltTransformer;
import de.bund.digitalservice.ris.html.service.xslt.UliLiteratureV1XsltTransformer;
import de.bund.digitalservice.ris.search.controller.api.NormsController;
import de.bund.digitalservice.ris.search.controller.api.RechtsprechungController;
import de.bund.digitalservice.ris.search.exception.ObjectStoreServiceException;
import de.bund.digitalservice.ris.search.models.ldml.literature.LiteratureType;
import de.bund.digitalservice.ris.search.models.opensearch.Article;
import de.bund.digitalservice.ris.search.repository.objectstorage.CaseLawBucket;
import de.bund.digitalservice.ris.search.repository.objectstorage.LiteratureBucket;
import de.bund.digitalservice.ris.search.repository.objectstorage.NormsBucket;
import de.bund.digitalservice.ris.search.repository.objectstorage.ObjectStorage;
import de.bund.digitalservice.ris.search.repository.opensearch.ArticlesRepository;
import de.bund.digitalservice.ris.search.service.ChangelogService;
import de.bund.digitalservice.ris.search.service.xslt.NormXsltTransformerService;
import de.bund.digitalservice.ris.search.utils.eli.EliFile;
import de.bund.digitalservice.ris.search.utils.eli.ManifestationEliPath;
import java.util.Optional;
import java.util.function.Function;
import org.apache.logging.log4j.LogManager;
import org.apache.logging.log4j.Logger;
import org.springframework.context.annotation.Profile;
import org.springframework.stereotype.Component;

/**
 * Renders the html for all case law, norm and literature documents in the e2e buckets and stores it
 * next to the xml, so that the html can be served from the bucket in e2e tests.
 */
@Profile("e2e")
@Component
public class EndToEndHtmlGenerator {

  private static final Logger logger = LogManager.getLogger(EndToEndHtmlGenerator.class);
  private static final String XML_EXTENSION = ".xml";
  private static final String HTML_EXTENSION = ".html";
  private static final String KEY_DELIMITER = "/";

  private final CaseLawBucket caseLawBucket;
  private final NormsBucket normsBucket;
  private final LiteratureBucket literatureBucket;
  private final CaselawXsltTransformer caselawXsltTransformer;
  private final NormXsltTransformerService normXsltTransformerService;
  private final SliLiteratureV1XsltTransformer sliXsltTransformer;
  private final UliLiteratureV1XsltTransformer uliXsltTransformer;
  private final ArticlesRepository articlesRepository;

  /**
   * Construct an EndToEndHtmlGenerator.
   *
   * @param caseLawBucket bucket holding the case law documents
   * @param normsBucket bucket holding the norm documents
   * @param literatureBucket bucket holding the literature documents
   * @param caselawXsltTransformer transformer used to render case law html
   * @param normXsltTransformerService transformer used to render norm html
   * @param sliXsltTransformer transformer used to render selbstständige literature html
   * @param uliXsltTransformer transformer used to render unselbstständige literature html
   * @param articlesRepository repository the indexed norm articles are read from
   */
  public EndToEndHtmlGenerator(
      CaseLawBucket caseLawBucket,
      NormsBucket normsBucket,
      LiteratureBucket literatureBucket,
      CaselawXsltTransformer caselawXsltTransformer,
      NormXsltTransformerService normXsltTransformerService,
      SliLiteratureV1XsltTransformer sliXsltTransformer,
      UliLiteratureV1XsltTransformer uliXsltTransformer,
      ArticlesRepository articlesRepository) {
    this.caseLawBucket = caseLawBucket;
    this.normsBucket = normsBucket;
    this.literatureBucket = literatureBucket;
    this.caselawXsltTransformer = caselawXsltTransformer;
    this.normXsltTransformerService = normXsltTransformerService;
    this.sliXsltTransformer = sliXsltTransformer;
    this.uliXsltTransformer = uliXsltTransformer;
    this.articlesRepository = articlesRepository;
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

  /**
   * Renders and stores the html for every norm manifestation xml ({@code eli/.../{subtype}.xml}).
   *
   * @throws ObjectStoreServiceException if an xml file cannot be read from the bucket
   */
  public void generateNorms() throws ObjectStoreServiceException {
    for (String key : normsBucket.getAllKeys()) {
      Optional<EliFile> eliFile = EliFile.fromString(key);
      if (eliFile.isPresent() && "xml".equals(eliFile.get().format())) {
        EliFile file = eliFile.get();
        generate(
            normsBucket,
            key,
            xml ->
                normXsltTransformerService.transformNorm(
                    xml, file.language(), NormsController.getResourceBasePath(), file.fileName()));
      }
    }
  }

  /**
   * Renders and stores the html for every article of every norm main document ({@code
   * eli/.../regelungstext-*.xml}) into the subtype folder, see {@link
   * ManifestationEliPath#getArticleHtmlKey(String)}.
   *
   * <p>The article eIds are read from the articles index, so this has to run after the norms were
   * indexed.
   *
   * @throws ObjectStoreServiceException if an xml file cannot be read from the bucket
   */
  public void generateNormArticles() throws ObjectStoreServiceException {
    for (String key : normsBucket.getAllKeys()) {
      Optional<EliFile> eliFile = EliFile.fromString(key);
      if (eliFile.isPresent()
          && "xml".equals(eliFile.get().format())
          && eliFile.get().fileName().startsWith("regelungstext-")) {
        generateArticles(key, eliFile.get());
      }
    }
  }

  private void generateArticles(String key, EliFile eliFile) throws ObjectStoreServiceException {
    Optional<byte[]> xml = normsBucket.get(key);
    if (xml.isEmpty()) {
      return;
    }

    ManifestationEliPath manifestationEli = eliFile.getManifestationEliPath();
    String expressionEli = eliFile.getExpressionEliPath().toString();
    for (Article article : articlesRepository.findAllByExpressionEli(expressionEli)) {
      String eid = article.getEId();
      try {
        String html =
            normXsltTransformerService.transformArticle(
                xml.get(), eid, NormsController.getResourceBasePath());
        normsBucket.save(manifestationEli.getArticleHtmlKey(eid), html);
      } catch (RuntimeException e) {
        logger.warn("Could not generate html for article {} of {}", eid, key, e);
      }
    }
  }

  /**
   * Renders and stores the html for every literature document ({@code DOCNR/DOCNR.xml}).
   *
   * @throws ObjectStoreServiceException if an xml file cannot be read from the bucket
   */
  public void generateLiterature() throws ObjectStoreServiceException {
    for (String key : literatureBucket.getAllKeys()) {
      Optional<String> documentNumber = getDocumentNumber(key);
      if (documentNumber.isEmpty()) {
        continue;
      }

      switch (LiteratureType.getByDocumentNumber(documentNumber.get())) {
        case SLI -> generate(literatureBucket, key, sliXsltTransformer::transform);
        case ULI -> generate(literatureBucket, key, uliXsltTransformer::transform);
        default ->
            logger.warn("Unknown literature type, skipping html for {}", documentNumber.get());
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
