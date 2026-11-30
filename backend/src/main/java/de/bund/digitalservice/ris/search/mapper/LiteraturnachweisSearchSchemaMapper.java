package de.bund.digitalservice.ris.search.mapper;

import de.bund.digitalservice.ris.search.config.ApiConfig;
import de.bund.digitalservice.ris.search.models.opensearch.Literature;
import de.bund.digitalservice.ris.search.schema.CollectionSchema;
import de.bund.digitalservice.ris.search.schema.LiteraturnachweisSearchSchema;
import de.bund.digitalservice.ris.search.schema.PartialCollectionViewSchema;
import de.bund.digitalservice.ris.search.schema.SearchMemberSchema;
import de.bund.digitalservice.ris.search.schema.TextMatchSchema;
import de.bund.digitalservice.ris.search.utils.PageUtils;
import java.util.List;
import java.util.Map;
import org.apache.commons.lang3.Strings;
import org.springframework.data.elasticsearch.core.SearchHit;
import org.springframework.data.elasticsearch.core.SearchPage;

/**
 * The LiteraturnachweisSearchSchemaMapper class provides static methods to map opensearch results
 * to the literature objects returned by the api
 */
public class LiteraturnachweisSearchSchemaMapper {
  private LiteraturnachweisSearchSchemaMapper() {}

  /**
   * Converts a {@link org.springframework.data.elasticsearch.core.SearchHit} object into a {@link
   * de.bund.digitalservice.ris.search.schema.LiteraturnachweisSearchSchema} containing a {@link
   * de.bund.digitalservice.ris.search.schema.LiteraturnachweisSearchSchema} representation. This
   * method transforms the domain-level representation of a document within the search hit into a
   * structured search schema and extracts text match highlights.
   *
   * @param <T> The type of content contained in the given {@link
   *     org.springframework.data.elasticsearch.core.SearchHit}.
   * @param searchHit The {@link org.springframework.data.elasticsearch.core.SearchHit} object
   *     containing the document content and associated highlight fields, representing the matching
   *     search result.
   * @return A {@link de.bund.digitalservice.ris.search.schema.SearchMemberSchema} instance
   *     containing the transformed {@link
   *     de.bund.digitalservice.ris.search.schema.LiteraturnachweisSearchSchema} document and a list
   *     of {@link de.bund.digitalservice.ris.search.schema.TextMatchSchema} objects representing
   *     highlighted text matches.
   */
  public static <T> SearchMemberSchema<LiteraturnachweisSearchSchema> fromSearchHit(
      SearchHit<T> searchHit) {
    Literature document = (Literature) searchHit.getContent();
    List<TextMatchSchema> textMatches = getTextMatches(searchHit);

    return SearchMemberSchema.<LiteraturnachweisSearchSchema>builder()
        .item(fromDomain(document))
        .textMatches(textMatches)
        .build();
  }

  /**
   * Extracts a list of {@link de.bund.digitalservice.ris.search.schema.TextMatchSchema} objects
   * representing the highlighted text matches from the given {@link
   * org.springframework.data.elasticsearch.core.SearchHit} object.
   *
   * <p>The method processes the highlight fields in the search hit, generating a structured result
   * that maps each field's normalized key to its associated matched text snippets.
   *
   * @param <T> The type of the content contained in the given {@link
   *     org.springframework.data.elasticsearch.core.SearchHit}.
   * @param searchHit The {@link org.springframework.data.elasticsearch.core.SearchHit} object
   *     containing the document data and highlight fields, which represents the matches returned by
   *     the search query.
   * @return A list of {@link de.bund.digitalservice.ris.search.schema.TextMatchSchema} objects
   *     representing the fields and snippets of matched text.
   */
  public static <T> List<TextMatchSchema> getTextMatches(SearchHit<T> searchHit) {
    return searchHit.getHighlightFields().entrySet().stream()
        .flatMap(textMatch ->
            textMatch.getValue().stream()
                .map(valueMatch ->
                    TextMatchSchema.builder()
                        .name(getTextMatchKey(textMatch))
                        .text(valueMatch)
                        .build()))
        .toList();
  }

  /**
   * Case-convert text match keys (field names) to match the result schema.
   *
   * @param textMatch The text match to take the name from.
   * @return A normalized key
   */
  private static String getTextMatchKey(Map.Entry<String, List<String>> textMatch) {
    final String key = textMatch.getKey();
    if (key.endsWith(".text")) {
      return PageUtils.snakeCaseToCamelCase(Strings.CS.removeEnd(key, ".text"));
    }
    return PageUtils.snakeCaseToCamelCase(key);
  }

  /**
   * Converts a {@link de.bund.digitalservice.ris.search.models.opensearch.Literature} domain object
   * into a {@link de.bund.digitalservice.ris.search.schema.LiteratureSearchSchema} representation.
   * This method maps the properties of the given domain object to equivalent properties in the
   * literature search schema for use in document search contexts.
   *
   * @param doc The {@link de.bund.digitalservice.ris.search.models.opensearch.Literature} object
   *     containing the domain-level representation of a literature document, including metadata and
   *     detailed information such as publication details, titles, authorship, and references.
   * @return A {@link de.bund.digitalservice.ris.search.schema.LiteratureSearchSchema} instance
   *     populated with the mapped data from the given domain object.
   */
  public static LiteraturnachweisSearchSchema fromDomain(Literature doc) {
    String entityURI = ApiConfig.Paths.LITERATURE + "/" + doc.documentNumber();
    return LiteraturnachweisSearchSchema.builder()
        .id(entityURI)
        .inLanguage("de")
        .dokumentnummer(doc.documentNumber())
        .veroeffentlichungsJahre(doc.yearsOfPublication())
        .dokumenttypen(doc.documentTypes())
        .fundstellenSelbstaendig(doc.fundstellenUnselbststaendig())
        .fundstellenUnselbstaendig(doc.fundstellenSelbststaendig())
        .haupttitel(doc.mainTitle())
        .dokumentarischerTitel(doc.documentaryTitle())
        .verfasser(doc.authors())
        .mitarbeiter(doc.collaborators())
        .literaturtyp(LiteratureTypeMapper.mapLiteratureType(doc.documentNumber()))
        .encoding(EncodingSchemaFactory.documentEncodingSchemas(entityURI))
        .build();
  }

  /**
   * Maps a {@link org.springframework.data.elasticsearch.core.SearchPage} object into a {@link
   * de.bund.digitalservice.ris.search.schema.CollectionSchema} containing {@link
   * de.bund.digitalservice.ris.search.schema.SearchMemberSchema} instances of {@link
   * de.bund.digitalservice.ris.search.schema.LiteratureSearchSchema}. This method processes search
   * results by transforming them into a structured collection schema, including metadata such as
   * pagination details and total items.
   *
   * @param <T> The type of content contained in the given {@link
   *     org.springframework.data.elasticsearch.core.SearchPage}.
   * @param page The {@link org.springframework.data.elasticsearch.core.SearchPage} object
   *     containing the search results and pagination data that will be transformed into a
   *     collection schema.
   * @param remoteJsonContext the URL of the JSON-LD context document
   * @return A {@link de.bund.digitalservice.ris.search.schema.CollectionSchema} containing a
   *     collection of {@link de.bund.digitalservice.ris.search.schema.SearchMemberSchema} objects
   *     with transformed search results and metadata.
   */
  public static <T>
      CollectionSchema<SearchMemberSchema<LiteraturnachweisSearchSchema>> fromSearchPage(
          final SearchPage<T> page, String remoteJsonContext) {
    String collectionBasePath = ApiConfig.Paths.LITERATURE;
    PartialCollectionViewSchema view =
        PartialCollectionViewMapper.fromPage(collectionBasePath, page);

    String id =
        String.format(
            "%s?pageIndex=%d&size=%d", collectionBasePath, page.getNumber(), page.getSize());

    return CollectionSchema.<SearchMemberSchema<LiteraturnachweisSearchSchema>>builder()
        .id(id)
        .context(remoteJsonContext)
        .totalItems(page.getTotalElements())
        .member(page.stream().map(LiteraturnachweisSearchSchemaMapper::fromSearchHit).toList())
        .view(view)
        .build();
  }
}
