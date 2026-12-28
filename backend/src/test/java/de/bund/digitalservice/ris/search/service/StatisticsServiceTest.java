package de.bund.digitalservice.ris.search.service;

import static org.junit.jupiter.api.Assertions.assertEquals;
import static org.junit.jupiter.api.Assertions.assertThrows;
import static org.mockito.ArgumentMatchers.any;
import static org.mockito.Mockito.mock;
import static org.mockito.Mockito.when;

import de.bund.digitalservice.ris.search.exception.OpenSearchFetchException;
import java.io.IOException;
import java.util.Map;
import org.apache.hc.core5.http.ContentType;
import org.apache.hc.core5.http.io.entity.StringEntity;
import org.junit.jupiter.api.BeforeEach;
import org.junit.jupiter.api.Test;
import org.opensearch.client.Request;
import org.opensearch.client.Response;
import org.opensearch.client.RestClient;
import org.opensearch.client.RestHighLevelClient;

class StatisticsServiceTest {

  private RestHighLevelClient client;
  private RestClient lowLevelClient;
  private StatisticsService statisticsService;

  @BeforeEach
  void setUp() {
    client = mock(RestHighLevelClient.class);
    lowLevelClient = mock(RestClient.class);
    when(client.getLowLevelClient()).thenReturn(lowLevelClient);

    String normsIndex = "norms";
    String literatureIndex = "literature";
    String caselawsIndex = "caselaws";

    statisticsService = new StatisticsService(client, normsIndex, literatureIndex, caselawsIndex);
  }

  @Test
  void testGetAllCountsSuccess() throws Exception {
    Response aliasResponse =
        mockResponse(
            "[{\"alias\":\"norms\"},{\"alias\":\"literature\"},{\"alias\":\"caselaws\"},{\"alias\":\"test\"}]");
    Response normsResponse = mockResponse("{\"count\":123}");
    Response literatureResponse = mockResponse("{\"count\":456}");
    Response caseLawResponse = mockResponse("{\"count\":500}");

    when(lowLevelClient.performRequest(any(Request.class)))
        .thenReturn(aliasResponse)
        .thenReturn(normsResponse)
        .thenReturn(literatureResponse)
        .thenReturn(caseLawResponse);

    Map<String, Long> counts = statisticsService.getAllCounts();

    assertEquals(Map.of("literature", 456L, "norms", 123L, "caselaws", 500L), counts);
  }

  @Test
  void testGetAllCountsFetchAliasesFails() throws Exception {
    when(lowLevelClient.performRequest(any(Request.class)))
        .thenThrow(new IOException("Connection failed"));

    assertThrows(OpenSearchFetchException.class, () -> statisticsService.getAllCounts());
  }

  @Test
  void testGetAllCountsFetchCountFails() throws Exception {
    Response aliasResponse =
        mockResponse("[{\"alias\":\"norms\"},{\"alias\":\"literature\"},{\"alias\":\"caselaws\"}]");
    when(lowLevelClient.performRequest(any(Request.class)))
        .thenReturn(aliasResponse)
        .thenThrow(new IOException("Count fetch failed"));

    OpenSearchFetchException ex =
        assertThrows(OpenSearchFetchException.class, () -> statisticsService.getAllCounts());
    assertEquals("Failed to fetch count for index norms", ex.getMessage());
  }

  @Test
  void testGetAllCountsAliasMissing() throws Exception {
    Response aliasResponse = mockResponse("[{\"alias\":\"norms\"},{\"alias\":\"literature\"}]");
    when(lowLevelClient.performRequest(any(Request.class))).thenReturn(aliasResponse);

    OpenSearchFetchException ex =
        assertThrows(OpenSearchFetchException.class, () -> statisticsService.getAllCounts());
    assertEquals("Missing index aliases in Opensearch: [caselaws]", ex.getMessage());
  }

  private Response mockResponse(String json) {
    Response response = mock(Response.class);
    when(response.getEntity()).thenReturn(new StringEntity(json, ContentType.APPLICATION_JSON));
    return response;
  }
}
