package de.bund.digitalservice.ris.search.mapper;

import static org.assertj.core.api.Assertions.assertThat;

import java.util.List;
import org.junit.jupiter.api.Test;

class EncodingSchemaFactoryTest {

  private final List<String> expectedHtmlValues =
      List.of("baseUrl/html", "baseUrl.html", "text/html", "de");
  private final List<String> expectedXmlValues =
      List.of("baseUrl/xml", "baseUrl.xml", "application/xml", "de");

  @Test
  void generatesDocumentEncodingSchemas() {
    var expectedZipValues = List.of("baseUrl/zip", "baseUrl.zip", "application/zip", "de");
    var result = EncodingSchemaFactory.documentEncodingSchemas("baseUrl");

    assertThat(result).hasSize(3);
    assertThat(result.getFirst())
        .extracting("id", "contentUrl", "encodingFormat", "inLanguage")
        .containsExactlyElementsOf(expectedHtmlValues);
    assertThat(result.get(1))
        .extracting("id", "contentUrl", "encodingFormat", "inLanguage")
        .containsExactlyElementsOf(expectedXmlValues);
    assertThat(result.get(2))
        .extracting("id", "contentUrl", "encodingFormat", "inLanguage")
        .containsExactlyElementsOf(expectedZipValues);
  }

  @Test
  void generatesLiteratureEncodingSchemas() {
    var result = EncodingSchemaFactory.literatureEncodingSchemas("baseUrl", "DOC1");

    assertThat(result).hasSize(3);
    assertThat(result.getFirst())
        .extracting("id", "contentUrl", "encodingFormat", "inLanguage")
        .containsExactly("baseUrl/DOC1/DOC1/html", "baseUrl/DOC1/DOC1.html", "text/html", "de");
    assertThat(result.get(1))
        .extracting("id", "contentUrl", "encodingFormat", "inLanguage")
        .containsExactly("baseUrl/DOC1/DOC1/xml", "baseUrl/DOC1/DOC1.xml", "application/xml", "de");
    assertThat(result.get(2))
        .extracting("id", "contentUrl", "encodingFormat", "inLanguage")
        .containsExactly("baseUrl/DOC1/zip", "baseUrl/DOC1.zip", "application/zip", "de");
  }

  @Test
  void generatesCaseLawEncodingSchemasIncludingPdf() {
    var expectedCaseLawHtmlValues =
        List.of("baseUrl/DOC1/DOC1/html", "baseUrl/DOC1/DOC1.html", "text/html", "de");
    var expectedCaseLawXmlValues =
        List.of("baseUrl/DOC1/DOC1/xml", "baseUrl/DOC1/DOC1.xml", "application/xml", "de");
    var expectedCaseLawPdfValues =
        List.of("baseUrl/DOC1/DOC1/pdf", "baseUrl/DOC1/DOC1.pdf", "application/pdf", "de");
    var expectedCaseLawZipValues =
        List.of("baseUrl/DOC1/zip", "baseUrl/DOC1.zip", "application/zip", "de");
    var result = EncodingSchemaFactory.caseLawEncodingSchemas("baseUrl", "DOC1");

    assertThat(result).hasSize(4);
    assertThat(result.getFirst())
        .extracting("id", "contentUrl", "encodingFormat", "inLanguage")
        .containsExactlyElementsOf(expectedCaseLawHtmlValues);
    assertThat(result.get(1))
        .extracting("id", "contentUrl", "encodingFormat", "inLanguage")
        .containsExactlyElementsOf(expectedCaseLawXmlValues);
    assertThat(result.get(2))
        .extracting("id", "contentUrl", "encodingFormat", "inLanguage")
        .containsExactlyElementsOf(expectedCaseLawPdfValues);
    assertThat(result.get(3))
        .extracting("id", "contentUrl", "encodingFormat", "inLanguage")
        .containsExactlyElementsOf(expectedCaseLawZipValues);
  }

  @Test
  void generatesLegislationEncodingSchemas() {
    var expectedZipValues = List.of("zipBaseUrl/zip", "zipBaseUrl.zip", "application/zip", "de");
    var result = EncodingSchemaFactory.legislationEncodingSchemas("baseUrl", "zipBaseUrl");

    assertThat(result).hasSize(3);
    assertThat(result.getFirst())
        .extracting("id", "contentUrl", "encodingFormat", "inLanguage")
        .containsExactlyElementsOf(expectedHtmlValues);
    assertThat(result.get(1))
        .extracting("id", "contentUrl", "encodingFormat", "inLanguage")
        .containsExactlyElementsOf(expectedXmlValues);
    assertThat(result.get(2))
        .extracting("id", "contentUrl", "encodingFormat", "inLanguage")
        .containsExactlyElementsOf(expectedZipValues);
  }
}
