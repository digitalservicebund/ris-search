package de.bund.digitalservice.ris.search.utils.eli;

import java.time.LocalDate;
import java.time.format.DateTimeFormatter;

/**
 * Represents the Manifestation level of a European Legislation Identifier (ELI), providing metadata
 * about a specific digital format of a legislative document.
 *
 * <p>This immutable record encapsulates detailed information at the most granular level of the ELI
 * hierarchy.
 *
 * <p>Fields: - jurisdiction: Defines the jurisdiction where the legislation is applicable. - agent:
 * Identifies the agent responsible for the legislation or its dissemination. - year: Specifies the
 * year associated with the legislative document's creation or publication.
 */
public record ManifestationEliPath(
    String jurisdiction,
    String agent,
    String year,
    String naturalIdentifier,
    LocalDate pointInTime,
    Integer version,
    String language,
    LocalDate pointInTimeManifestation,
    String subtype,
    String format) {

  /**
   * Represents the root of a Manifestation without a specific subtype and format
   *
   * @return the String representation of the root the manifestation
   */
  public String getManifestationRoot() {
    return "eli/%s/%s/%s/%s/%s/%d/%s/%s"
        .formatted(
            jurisdiction(),
            agent(),
            year(),
            naturalIdentifier(),
            pointInTime().format(DateTimeFormatter.ISO_LOCAL_DATE),
            version(),
            language(),
            pointInTimeManifestation().format(DateTimeFormatter.ISO_LOCAL_DATE));
  }

  /**
   * Returns the same manifestation with a different file format, e.g. {@code html} instead of
   * {@code xml}.
   *
   * @param format the file format of the returned manifestation
   * @return a copy of this manifestation with the given format
   */
  public ManifestationEliPath withFormat(String format) {
    return new ManifestationEliPath(
        jurisdiction,
        agent,
        year,
        naturalIdentifier,
        pointInTime,
        version,
        language,
        pointInTimeManifestation,
        subtype,
        format);
  }

  /**
   * Returns the object key of the pre-rendered html of a single article. Articles are stored in a
   * folder named after the subtype, next to the manifestation files: {@code
   * eli/.../{pointInTimeManifestation}/{subtype}/{eid}.html}.
   *
   * @param eid eId of the article
   * @return the object key of the article html
   */
  public String getArticleHtmlKey(String eid) {
    return getManifestationRoot() + "/" + subtype() + "/" + eid + ".html";
  }

  @Override
  public String toString() {
    return "eli/%s/%s/%s/%s/%s/%d/%s/%s/%s.%s"
        .formatted(
            jurisdiction(),
            agent(),
            year(),
            naturalIdentifier(),
            pointInTime().format(DateTimeFormatter.ISO_LOCAL_DATE),
            version(),
            language(),
            pointInTimeManifestation().format(DateTimeFormatter.ISO_LOCAL_DATE),
            subtype(),
            format());
  }
}
