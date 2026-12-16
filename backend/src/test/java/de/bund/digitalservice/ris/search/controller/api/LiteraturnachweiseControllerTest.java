package de.bund.digitalservice.ris.search.controller.api;

import static org.assertj.core.api.AssertionsForClassTypes.assertThat;
import static org.mockito.ArgumentMatchers.any;
import static org.mockito.Mockito.never;
import static org.mockito.Mockito.verify;
import static org.mockito.Mockito.when;

import de.bund.digitalservice.ris.html.service.xslt.SliLiteratureV1XsltTransformer;
import de.bund.digitalservice.ris.html.service.xslt.UliLiteratureV1XsltTransformer;
import de.bund.digitalservice.ris.search.config.ServerConfig;
import de.bund.digitalservice.ris.search.exception.ObjectStoreServiceException;
import de.bund.digitalservice.ris.search.repository.objectstorage.LiteratureBucket;
import de.bund.digitalservice.ris.search.service.ChangelogService;
import de.bund.digitalservice.ris.search.service.LiteratureService;
import java.util.Optional;
import org.junit.jupiter.api.BeforeEach;
import org.junit.jupiter.api.Test;
import org.junit.jupiter.api.extension.ExtendWith;
import org.mockito.Mock;
import org.mockito.junit.jupiter.MockitoExtension;

@ExtendWith(MockitoExtension.class)
class LiteraturnachweiseControllerTest {

  LiteraturnachweiseController controller;

  @Mock LiteratureService literatureService;

  @Mock UliLiteratureV1XsltTransformer uliTransformer;

  @Mock SliLiteratureV1XsltTransformer sliTransformer;

  @Mock ChangelogService<LiteratureBucket> changelogService;

  @BeforeEach
  void setup() {
    ServerConfig config = new ServerConfig();
    config.setBackEndUrl("http://backendUrl");
    controller =
        new LiteraturnachweiseController(
            literatureService, uliTransformer, sliTransformer, changelogService, config);
  }

  @Test
  void itCallsTheUliTransformer() throws ObjectStoreServiceException {

    byte[] content = "content".getBytes();
    String documentNumber = "XXLU00000";

    when(literatureService.getFileByDocumentNumber(documentNumber))
        .thenReturn(Optional.of(content));
    when(uliTransformer.transform(content)).thenReturn("uliHtml");

    var actual = controller.getLiteraturnachweisAsHtml(documentNumber, documentNumber);

    verify(sliTransformer, never()).transform(any());
    assertThat(actual.getBody()).isEqualTo("uliHtml");
  }

  @Test
  void itCallsTheSliTransformer() throws ObjectStoreServiceException {

    byte[] content = "content".getBytes();
    String documentNumber = "XXLS00000";

    when(literatureService.getFileByDocumentNumber(documentNumber))
        .thenReturn(Optional.of(content));
    when(sliTransformer.transform(content)).thenReturn("sliHtml");

    var actual = controller.getLiteraturnachweisAsHtml(documentNumber, documentNumber);

    verify(uliTransformer, never()).transform(any());
    assertThat(actual.getBody()).isEqualTo("sliHtml");
  }

  @Test
  void itReturns404OnUnknownLiteratureType() throws ObjectStoreServiceException {

    String documentNumber = "XXAB00000";
    var actual = controller.getLiteraturnachweisAsHtml(documentNumber, documentNumber);

    assertThat(actual.getStatusCode().value()).isEqualTo(404);
  }
}
