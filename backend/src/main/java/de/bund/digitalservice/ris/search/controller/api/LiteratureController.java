package de.bund.digitalservice.ris.search.controller.api;

import static org.springframework.http.HttpHeaders.CONTENT_DISPOSITION;

import de.bund.digitalservice.ris.html.service.xslt.SliLiteratureV1XsltTransformer;
import de.bund.digitalservice.ris.html.service.xslt.UliLiteratureV1XsltTransformer;
import de.bund.digitalservice.ris.search.config.ApiConfig;
import de.bund.digitalservice.ris.search.config.ServerConfig;
import de.bund.digitalservice.ris.search.exception.CustomValidationException;
import de.bund.digitalservice.ris.search.exception.ObjectStoreServiceException;
import de.bund.digitalservice.ris.search.mapper.ChangelogResponseMapper;
import de.bund.digitalservice.ris.search.mapper.LiteratureSchemaMapper;
import de.bund.digitalservice.ris.search.mapper.LiteratureSearchSchemaMapper;
import de.bund.digitalservice.ris.search.mapper.SortParamsConverter;
import de.bund.digitalservice.ris.search.models.DocumentKind;
import de.bund.digitalservice.ris.search.models.api.parameters.ChangelogParams;
import de.bund.digitalservice.ris.search.models.api.parameters.LiteratureSearchParams;
import de.bund.digitalservice.ris.search.models.api.parameters.LiteratureSortParam;
import de.bund.digitalservice.ris.search.models.api.parameters.PaginationParams;
import de.bund.digitalservice.ris.search.models.api.parameters.UniversalSearchParams;
import de.bund.digitalservice.ris.search.models.ldml.literature.LiteratureType;
import de.bund.digitalservice.ris.search.models.opensearch.Literature;
import de.bund.digitalservice.ris.search.repository.objectstorage.LiteratureBucket;
import de.bund.digitalservice.ris.search.schema.ChangelogResponse;
import de.bund.digitalservice.ris.search.schema.CollectionSchema;
import de.bund.digitalservice.ris.search.schema.LiteratureSchema;
import de.bund.digitalservice.ris.search.schema.LiteratureSearchSchema;
import de.bund.digitalservice.ris.search.schema.SearchMemberSchema;
import de.bund.digitalservice.ris.search.service.ChangelogService;
import de.bund.digitalservice.ris.search.service.LiteratureService;
import de.bund.digitalservice.ris.search.utils.LuceneQueryTools;
import io.swagger.v3.oas.annotations.Operation;
import io.swagger.v3.oas.annotations.Parameter;
import io.swagger.v3.oas.annotations.media.Content;
import io.swagger.v3.oas.annotations.media.Schema;
import io.swagger.v3.oas.annotations.responses.ApiResponse;
import io.swagger.v3.oas.annotations.tags.Tag;
import jakarta.validation.Valid;
import jakarta.validation.constraints.Pattern;
import java.util.List;
import java.util.Optional;
import org.springdoc.core.annotations.ParameterObject;
import org.springframework.beans.factory.annotation.Autowired;
import org.springframework.context.annotation.Profile;
import org.springframework.data.domain.PageRequest;
import org.springframework.data.elasticsearch.UncategorizedElasticsearchException;
import org.springframework.data.elasticsearch.core.SearchPage;
import org.springframework.http.MediaType;
import org.springframework.http.ResponseEntity;
import org.springframework.web.bind.annotation.GetMapping;
import org.springframework.web.bind.annotation.PathVariable;
import org.springframework.web.bind.annotation.RestController;
import org.springframework.web.servlet.mvc.method.annotation.StreamingResponseBody;

/** Controller responsible for handling literature-related endpoints. */
@Tag(name = "Literature")
@RestController
@Profile({"dev", "e2e", "staging", "uat", "test", "prototype"})
public class LiteratureController {

  private final LiteratureService literatureService;
  private final UliLiteratureV1XsltTransformer xsltTransformer;
  private final SliLiteratureV1XsltTransformer sliXsltTransformer;
  private final ChangelogService<LiteratureBucket> changelogService;
  private final String jsonldContextPath;

  /**
   * Constructor for LiteratureController.
   *
   * @param literatureService the service responsible for handling literature-related operations
   * @param literatureXsltTransformer the service responsible for performing XSLT transformations
   *     for literature
   */
  @Autowired
  public LiteratureController(
      LiteratureService literatureService,
      UliLiteratureV1XsltTransformer literatureXsltTransformer,
      SliLiteratureV1XsltTransformer sliLiteratureXsltTransformer,
      ChangelogService<LiteratureBucket> changelogService,
      ServerConfig serverConfig) {
    this.literatureService = literatureService;
    this.xsltTransformer = literatureXsltTransformer;
    this.sliXsltTransformer = sliLiteratureXsltTransformer;
    this.changelogService = changelogService;
    this.jsonldContextPath = serverConfig.getBackEndUrl() + ApiConfig.Paths.JSONLD_CONTEXT;
  }

  /**
   * Retrieves the metadata of a single literature by its document number.
   *
   * @param documentNumber the unique document number of the literature to fetch metadata for
   * @return a ResponseEntity containing a LiteratureSchema object with the metadata if found, or a
   *     404 Not Found response if the document number does not exist in the database
   */
  @GetMapping(
      path = ApiConfig.Paths.LITERATURE + "/{documentNumber}",
      produces = MediaType.APPLICATION_JSON_VALUE)
  @Operation(
      summary = "Literature metadata",
      description = "The endpoint returns the metadata of a single literature from our database.")
  @ApiResponse(responseCode = "200")
  @ApiResponse(responseCode = "404", content = @Content)
  public ResponseEntity<LiteratureSchema> getLiteratureMetadata(
      @Parameter(example = "STRE201770751") @PathVariable String documentNumber) {
    List<Literature> result = literatureService.getByDocumentNumber(documentNumber);
    if (result.isEmpty()) {
      return ResponseEntity.notFound().build();
    }
    Literature unit = result.getFirst();
    return ResponseEntity.ok()
        .contentType(MediaType.APPLICATION_JSON)
        .body(LiteratureSchemaMapper.fromDomain(unit, jsonldContextPath));
  }

  /**
   * Renders and returns a literature item as HTML.
   *
   * @param documentNumber the unique document number identifying the literature item
   * @return a ResponseEntity containing the HTML content of the requested literature item if found,
   *     or a 404 status if the item is not available
   * @throws ObjectStoreServiceException if an error occurs while retrieving the literature item
   */
  @GetMapping(
      path = ApiConfig.Paths.LITERATURE + "/{documentNumber}.html",
      produces = MediaType.TEXT_HTML_VALUE)
  @Operation(
      summary = "Literature HTML",
      description = "Renders and returns a literature item as HTML.")
  @ApiResponse(
      responseCode = "200",
      content = @Content(mediaType = MediaType.TEXT_HTML_VALUE, schema = @Schema(type = "string")))
  @ApiResponse(responseCode = "404", content = @Content)
  public ResponseEntity<String> getLiteratureAsHtml(
      @Parameter(example = "BJLU075748788") @PathVariable String documentNumber)
      throws ObjectStoreServiceException {

    return literatureService
        .getFileByDocumentNumber(documentNumber)
        .map(file -> {
          switch (LiteratureType.getByDocumentNumber(documentNumber)) {
            case SLI -> {
              return sliXsltTransformer.transform(file);
            }
            case ULI -> {
              return xsltTransformer.transform(file);
            }
            default -> {
              return null;
            }
          }
        })
        .map(ResponseEntity::ok)
        .orElseGet(() -> ResponseEntity.notFound().build());
  }

  /**
   * Retrieves literature content in XML format based on the provided document number. The XML
   * content can be used as a source for generating HTML output.
   *
   * @param documentNumber the unique identifier of the literature item to fetch in XML format
   * @return a ResponseEntity containing the XML content as a byte array if found, or a
   *     ResponseEntity with a 404 status if not found
   * @throws ObjectStoreServiceException if an error occurs while retrieving the data
   */
  @GetMapping(
      path = ApiConfig.Paths.LITERATURE + "/{documentNumber}.xml",
      produces = MediaType.APPLICATION_XML_VALUE)
  @Operation(
      summary = "Literature XML",
      description =
          "Returns a literature item as XML. This content is used as a source for the HTML endpoint.")
  @ApiResponse(responseCode = "200")
  @ApiResponse(responseCode = "404", content = @Content(schema = @Schema))
  public ResponseEntity<byte[]> getLiteratureAsXml(
      @Parameter(example = "BJLU075748788") @PathVariable String documentNumber)
      throws ObjectStoreServiceException {

    Optional<byte[]> bytes = literatureService.getFileByDocumentNumber(documentNumber);
    return bytes.map(ResponseEntity::ok).orElseGet(() -> ResponseEntity.notFound().build());
  }

  /**
   * Search for literature in the OpenSearch index with filters. For more information on the
   * parameters, refer to the OpenAPI documentation.
   *
   * @param literatureSearchParams Parameters to search with for literature.
   * @param universalSearchParams Parameters to search with for all document types.
   * @param paginationParams The number of entities and page index to request.
   * @param sortParams The sorting parameters
   * @return The search results
   */
  @GetMapping(path = ApiConfig.Paths.LITERATURE, produces = MediaType.APPLICATION_JSON_VALUE)
  @Operation(
      operationId = "searchLiterature",
      summary = "List and search literature",
      description =
          "The endpoint returns a list of literature from our database. The list is paginated and can be filtered and sorted.")
  @ApiResponse(responseCode = "200", description = "Success")
  @ApiResponse(responseCode = "500", description = "Internal Server Error", content = @Content)
  public ResponseEntity<CollectionSchema<SearchMemberSchema<LiteratureSearchSchema>>>
      searchAndFilter(
          @ParameterObject LiteratureSearchParams literatureSearchParams,
          @ParameterObject UniversalSearchParams universalSearchParams,
          @ParameterObject @Valid PaginationParams paginationParams,
          @ParameterObject @Valid LiteratureSortParam sortParams)
          throws CustomValidationException {

    var pageRequest = PageRequest.of(paginationParams.getPageIndex(), paginationParams.getSize());

    var sortedPageRequest = pageRequest.withSort(SortParamsConverter.buildSort(sortParams));

    try {
      SearchPage<Literature> page =
          literatureService.simpleSearchLiterature(
              universalSearchParams, literatureSearchParams, sortedPageRequest);
      return ResponseEntity.ok()
          .contentType(MediaType.APPLICATION_JSON)
          .body(LiteratureSearchSchemaMapper.fromSearchPage(page, jsonldContextPath));
    } catch (UncategorizedElasticsearchException e) {
      LuceneQueryTools.checkForInvalidQuery(e);
      throw e;
    }
  }

  /**
   * Retrieves an aggregated changelog, listing all indexed fileChanges between the given timestamps
   * (inclusive). If a full reindex occurred inside the given bounds, the allChanged flag is set to
   * true, otherwise changes are given based on the document root in the changed/deleted
   * collections.
   *
   * @param params {@link ChangelogParams} to determine upper and lower boundary to retrieve changes
   * @return Changelog response with aggregated changes across the given time range
   */
  @GetMapping(path = ApiConfig.Paths.LITERATURE_CHANGELOGS)
  @Operation(
      summary = "Literature changelog",
      description =
          "Returns references of document changes that occurred in between two points in time.")
  @ApiResponse(responseCode = "200")
  @ApiResponse(
      responseCode = "422",
      description = "Missing or invalid query parameters",
      content = @Content)
  public ResponseEntity<ChangelogResponse> getChangelogs(
      @ParameterObject @Valid ChangelogParams params) {

    var changelog =
        changelogService.getChangesBetween(
            params.getFrom().toInstant(), params.getTo().toInstant());

    return ResponseEntity.ok(
        ChangelogResponseMapper.mapChangelog(
            changelog, DocumentKind.LITERATURE, jsonldContextPath));
  }

  /**
   * Retrieves all files associated with a literature doc number as a ZIP archive.
   *
   * @param documentNumber the unique identifier of the literature document to retrieve
   * @return a ResponseEntity containing the ZIP file as a streaming response body if the document
   *     is found, or a 404 Not Found response if no document matches the provided identifier
   */
  @GetMapping(
      path = ApiConfig.Paths.LITERATURE + "/{documentNumber}.zip",
      produces = "application/zip")
  @Operation(
      summary = "Decision ZIP (XML and attachments)",
      description = "Returns all literature document files as a ZIP archive.")
  @ApiResponse(responseCode = "200")
  @ApiResponse(responseCode = "404", content = @Content(schema = @Schema))
  @ApiResponse(
      responseCode = "422",
      description = "Invalid document number format",
      content = @Content)
  public ResponseEntity<StreamingResponseBody> getLiteratureDocumentAsZip(
      @Pattern(regexp = "^[a-zA-Z]{4}\\d{9}$", message = "Invalid document number format")
          @Parameter(example = "XXLS201770751")
          @PathVariable
          String documentNumber) {

    String filename = documentNumber + ".zip";
    List<String> keys = literatureService.getAllFilenamesByDocumentNumber(documentNumber);

    if (keys.isEmpty()) {
      return ResponseEntity.notFound().build();
    }
    return ResponseEntity.ok()
        .header(CONTENT_DISPOSITION, "attachment;filename=\"%s\"".formatted(filename))
        .contentType(MediaType.valueOf("application/zip"))
        .body(outputStream -> literatureService.writeZipArchive(keys, outputStream));
  }
}
