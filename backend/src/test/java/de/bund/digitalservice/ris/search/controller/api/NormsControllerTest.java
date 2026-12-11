package de.bund.digitalservice.ris.search.controller.api;

import static org.assertj.core.api.Assertions.assertThat;
import static org.mockito.ArgumentMatchers.any;
import static org.mockito.ArgumentMatchers.eq;
import static org.mockito.Mockito.never;
import static org.mockito.Mockito.verify;
import static org.mockito.Mockito.verifyNoInteractions;
import static org.mockito.Mockito.when;

import de.bund.digitalservice.ris.search.config.ServeHtmlFromBucket;
import de.bund.digitalservice.ris.search.config.ServerConfig;
import de.bund.digitalservice.ris.search.exception.ObjectStoreServiceException;
import de.bund.digitalservice.ris.search.repository.objectstorage.NormsBucket;
import de.bund.digitalservice.ris.search.service.ArticleService;
import de.bund.digitalservice.ris.search.service.ChangelogService;
import de.bund.digitalservice.ris.search.service.NormsService;
import de.bund.digitalservice.ris.search.service.xslt.NormXsltTransformerService;
import de.bund.digitalservice.ris.search.utils.eli.ManifestationEliPath;
import java.nio.charset.StandardCharsets;
import java.time.LocalDate;
import java.time.Month;
import java.util.Optional;
import org.junit.jupiter.api.Test;
import org.junit.jupiter.api.extension.ExtendWith;
import org.mockito.Mock;
import org.mockito.junit.jupiter.MockitoExtension;
import org.springframework.http.ResponseEntity;

/** Unit-level coverage for the html endpoint in {@link NormsController}. */
@ExtendWith(MockitoExtension.class)
class NormsControllerTest {

  private static final LocalDate POINT_IN_TIME = LocalDate.of(2020, Month.JUNE, 19);
  private static final ManifestationEliPath XML_ELI =
      new ManifestationEliPath(
          "bund",
          "bgbl-1",
          "1979",
          "s1325",
          POINT_IN_TIME,
          2,
          "deu",
          POINT_IN_TIME,
          "regelungstext-1",
          "xml");
  private static final ManifestationEliPath HTML_ELI = XML_ELI.withFormat("html");

  @Mock NormsService normsService;

  @Mock ArticleService articleService;

  @Mock NormXsltTransformerService xsltTransformerService;

  @Mock ChangelogService<NormsBucket> changelogService;

  private NormsController createController(boolean serveHtmlFromBucket) {
    return new NormsController(
        normsService,
        articleService,
        xsltTransformerService,
        changelogService,
        new ServerConfig(),
        new ServeHtmlFromBucket(false, serveHtmlFromBucket, false));
  }

  private ResponseEntity<String> getHtml(NormsController controller)
      throws ObjectStoreServiceException {
    return controller.getLegislationSubtypeAsHtml(
        "bund",
        "bgbl-1",
        "1979",
        "s1325",
        POINT_IN_TIME,
        2,
        "deu",
        POINT_IN_TIME,
        "regelungstext-1");
  }

  private static final String EXPRESSION_ELI = "eli/bund/bgbl-1/1979/s1325/2020-06-19/2/deu";

  private ResponseEntity<String> getArticleHtml(NormsController controller)
      throws ObjectStoreServiceException {
    return controller.getLegislationArticleAsHtml(
        "bund",
        "bgbl-1",
        "1979",
        "s1325",
        POINT_IN_TIME,
        2,
        "deu",
        POINT_IN_TIME,
        "regelungstext-1",
        "art-z1");
  }

  @Test
  void itTransformsArticleWhenDisabled() throws ObjectStoreServiceException {
    byte[] xml = "xml".getBytes(StandardCharsets.UTF_8);
    when(articleService.getActualEid(EXPRESSION_ELI, "art-z1")).thenReturn(Optional.of("art-z1"));
    when(normsService.getNormFileByEli(XML_ELI)).thenReturn(Optional.of(xml));
    when(xsltTransformerService.transformArticle(eq(xml), eq("art-z1"), any()))
        .thenReturn("<html>article</html>");

    var response = getArticleHtml(createController(false));

    assertThat(response.getStatusCode().value()).isEqualTo(200);
    assertThat(response.getBody()).isEqualTo("<html>article</html>");
    verify(normsService, never()).getArticleHtml(any(), any());
  }

  @Test
  void itReturnsArticleHtmlFromBucketWhenEnabled() throws ObjectStoreServiceException {
    when(articleService.getActualEid(EXPRESSION_ELI, "art-z1")).thenReturn(Optional.of("art-z1"));
    when(normsService.getArticleHtml(XML_ELI, "art-z1"))
        .thenReturn(Optional.of("<html>stored article</html>".getBytes(StandardCharsets.UTF_8)));

    var response = getArticleHtml(createController(true));

    assertThat(response.getStatusCode().value()).isEqualTo(200);
    assertThat(response.getBody()).isEqualTo("<html>stored article</html>");
    verify(normsService, never()).getNormFileByEli(any());
    verifyNoInteractions(xsltTransformerService);
  }

  @Test
  void itReturns404WhenArticleHtmlIsMissingInBucket() throws ObjectStoreServiceException {
    when(articleService.getActualEid(EXPRESSION_ELI, "art-z1")).thenReturn(Optional.of("art-z1"));
    when(normsService.getArticleHtml(XML_ELI, "art-z1")).thenReturn(Optional.empty());

    var response = getArticleHtml(createController(true));

    assertThat(response.getStatusCode().value()).isEqualTo(404);
    verifyNoInteractions(xsltTransformerService);
  }

  @Test
  void itReturns404WhenArticleIsUnknown() throws ObjectStoreServiceException {
    when(articleService.getActualEid(EXPRESSION_ELI, "art-z1")).thenReturn(Optional.empty());

    var response = getArticleHtml(createController(true));

    assertThat(response.getStatusCode().value()).isEqualTo(404);
    verifyNoInteractions(normsService, xsltTransformerService);
  }

  @Test
  void itTransformsXmlWhenDisabled() throws ObjectStoreServiceException {
    byte[] xml = "xml".getBytes(StandardCharsets.UTF_8);
    when(normsService.getNormFileByEli(XML_ELI)).thenReturn(Optional.of(xml));
    when(xsltTransformerService.transformNorm(eq(xml), eq("deu"), any(), eq("regelungstext-1")))
        .thenReturn("<html>transformed</html>");

    var response = getHtml(createController(false));

    assertThat(response.getStatusCode().value()).isEqualTo(200);
    assertThat(response.getBody()).isEqualTo("<html>transformed</html>");
    verify(normsService, never()).getNormFileByEli(HTML_ELI);
  }

  @Test
  void itReturns404WhenXmlIsMissing() throws ObjectStoreServiceException {
    when(normsService.getNormFileByEli(XML_ELI)).thenReturn(Optional.empty());

    var response = getHtml(createController(false));

    assertThat(response.getStatusCode().value()).isEqualTo(404);
    verifyNoInteractions(xsltTransformerService);
  }

  @Test
  void itReturnsHtmlFromBucketWhenEnabled() throws ObjectStoreServiceException {
    when(normsService.getNormFileByEli(HTML_ELI))
        .thenReturn(Optional.of("<html>stored</html>".getBytes(StandardCharsets.UTF_8)));

    var response = getHtml(createController(true));

    assertThat(response.getStatusCode().value()).isEqualTo(200);
    assertThat(response.getBody()).isEqualTo("<html>stored</html>");
    verify(normsService, never()).getNormFileByEli(XML_ELI);
    verifyNoInteractions(xsltTransformerService);
  }

  @Test
  void itReturns404WhenHtmlIsMissingInBucket() throws ObjectStoreServiceException {
    when(normsService.getNormFileByEli(HTML_ELI)).thenReturn(Optional.empty());

    var response = getHtml(createController(true));

    assertThat(response.getStatusCode().value()).isEqualTo(404);
    verifyNoInteractions(xsltTransformerService);
  }
}
