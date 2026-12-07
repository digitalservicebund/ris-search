package de.bund.digitalservice.ris.search.config;

/** Class to store the API path and version */
public class ApiConfig {

  private ApiConfig() {}

  /**
   * Class containing constants for various API endpoint paths.
   *
   * <p>The `Paths` class provides static string constants representing different API endpoints.
   * These endpoints are organized under a base path (`/v1`) and include specific paths for
   * accessing resources such as documents, case-laws, literature, feedback, legislation, advanced
   * search functionalities, and other related services.
   *
   * <p>This class is a utility class and cannot be instantiated.
   */
  public static class Paths {
    private Paths() {}

    public static final String BASE = "/v1";

    public static final String CHANGELOGS = "/changelog";

    public static final String DOCUMENT = BASE + "/document";

    public static final String RECHTSPRECHUNG = BASE + "/rechtsprechung";
    public static final String RECHTSPRECHUNG_CHANGELOGS = RECHTSPRECHUNG + CHANGELOGS;

    public static final String LITERATURE = BASE + "/literature";
    public static final String LITERATURE_CHANGELOGS = LITERATURE + CHANGELOGS;
    public static final String LITERATURNACHWEISE = BASE + "/literaturnachweise";
    public static final String LITERATURNACHWEISE_CHANGELOGS = LITERATURNACHWEISE + CHANGELOGS;

    public static final String ADMINISTRATIVE_DIRECTIVE = BASE + "/administrative-directive";
    public static final String ADMINISTRATIVE_DIRECTIVE_CHANGELOGS =
        ADMINISTRATIVE_DIRECTIVE + CHANGELOGS;

    public static final String FEEDBACK = BASE + "/feedback";

    public static final String LEGISLATION = BASE + "/legislation";
    public static final String LEGISLATION_WORK_EXAMPLE = LEGISLATION + "/work-example/eli";
    public static final String LEGISLATION_SINGLE = LEGISLATION + "/eli";
    public static final String LEGISLATION_CHANGELOGS = LEGISLATION + CHANGELOGS;
    public static final String LEGISLATION_TRANSLATION = BASE + "/translatedLegislation";

    public static final String DOCUMENT_ADVANCED_SEARCH = DOCUMENT + "/lucene-search";
    public static final String CASELAW_ADVANCED_SEARCH = DOCUMENT + "/lucene-search/rechtsprechung";
    public static final String LEGISLATION_ADVANCED_SEARCH =
        DOCUMENT + "/lucene-search/legislation";
    public static final String LITERATURE_ADVANCED_SEARCH = DOCUMENT + "/lucene-search/literature";
    public static final String ADMINISTRATIVE_DIRECTIVE_ADVANCED_SEARCH =
        DOCUMENT + "/lucene-search/administrative-directive";

    public static final String SITEMAP = BASE + "/sitemaps";
    public static final String LEGISLATION_SITEMAPS = SITEMAP + "/norms";
    public static final String CASELAW_SITEMAPS = SITEMAP + "/rechtsprechung";
    public static final String ADMINISTRATIVE_DIRECTIVE_SITEMAPS =
        SITEMAP + "/administrative-directives";
    public static final String LITERATURE_SITEMAPS = SITEMAP + "/literature";
    public static final String ECLICRAWLER = BASE + "/eclicrawler";
    public static final String STATISTICS = BASE + "/statistics";
    public static final String BULK_ZIP_LINKS = BASE + "/bulk-zip-links";
    public static final String JSONLD_CONTEXT = BASE + "/context.jsonld";

    public static final String ARTICLE = BASE + "/article";
    public static final String ARTICLE_WORK_EXAMPLE = ARTICLE + "/work-example";
  }

  public static final String VERSION = "1";
  public static final String DEFAULT_API_PAGE_SIZE = "100";
}
