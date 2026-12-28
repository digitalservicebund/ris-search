package de.bund.digitalservice.ris.search.mapper;

import de.bund.digitalservice.ris.search.config.ApiConfig;
import de.bund.digitalservice.ris.search.models.opensearch.AdministrativeDirective;
import de.bund.digitalservice.ris.search.schema.AdministrativeDirectiveSearchSchema;
import de.bund.digitalservice.ris.search.schema.TextMatchSchema;
import de.bund.digitalservice.ris.search.utils.PageUtils;
import java.util.List;
import java.util.Map;
import org.apache.commons.lang3.Strings;
import org.springframework.data.elasticsearch.core.SearchHit;

/**
 * The AdministrativeDirectiveSearchSchemaMapper class provides utility methods for mapping and
 * transforming administrative directive search results between domain models, schemas, and
 * paginated search contexts.
 *
 * <p>This class is designed to convert raw search data or domain objects into structured schemas
 * compatible with JSON-LD and other standardized representations.
 *
 * <p>Note: This class contains only static utility methods and should not be instantiated.
 */
public class AdministrativeDirectiveSearchSchemaMapper {
  private AdministrativeDirectiveSearchSchemaMapper() {}

  /**
   * A static method to build a list of text matched from a searchHit
   *
   * @param searchHit the search hit to extract the text matches from
   * @param <T> the type of content inside the searchHit
   * @return a list of the text matches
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
   * Transforms an AdministrativeDirective domain object into its corresponding
   * AdministrativeDirectiveSearchSchema representation.
   *
   * @param doc The AdministrativeDirective object containing the information to be mapped. This
   *     includes details like document number, headline, type, entry into force date, and reference
   *     numbers.
   * @return An AdministrativeDirectiveSearchSchema instance that encapsulates the transformed data
   *     from the provided domain object.
   */
  public static AdministrativeDirectiveSearchSchema fromDomain(AdministrativeDirective doc) {
    String entityURI = ApiConfig.Paths.ADMINISTRATIVE_DIRECTIVE + "/" + doc.documentNumber();
    return AdministrativeDirectiveSearchSchema.builder()
        .id(entityURI)
        .documentNumber(doc.documentNumber())
        .headline(doc.headline())
        .shortReport(doc.shortReport())
        .outline(doc.tableOfContentsEntries())
        .entryIntoForceDate(doc.entryIntoEffectDate())
        .referenceNumbers(doc.referenceNumbers())
        .legislationAuthority(doc.legislationAuthority())
        .documentType(doc.documentType())
        .encoding(EncodingSchemaFactory.documentEncodingSchemas(entityURI))
        .build();
  }
}
