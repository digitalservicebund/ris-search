package de.bund.digitalservice.ris.search.config.ratelimiting;

import com.fasterxml.jackson.databind.ObjectMapper;
import com.github.benmanes.caffeine.cache.Cache;
import com.github.benmanes.caffeine.cache.Caffeine;
import com.github.benmanes.caffeine.cache.Expiry;
import de.bund.digitalservice.ris.search.models.errors.CustomErrorResponse;
import jakarta.servlet.FilterChain;
import jakarta.servlet.ServletException;
import jakarta.servlet.http.HttpServletRequest;
import jakarta.servlet.http.HttpServletResponse;
import java.io.IOException;
import java.nio.charset.StandardCharsets;
import java.time.Duration;
import java.util.Objects;
import java.util.concurrent.TimeUnit;
import org.jetbrains.annotations.NotNull;
import org.springframework.http.HttpHeaders;
import org.springframework.http.HttpStatus;
import org.springframework.http.MediaType;
import org.springframework.web.filter.OncePerRequestFilter;

/**
 * Rate-limits incoming HTTP requests based on the client IP address.
 *
 * <p>It leverages a caching mechanism to count and manage the number of requests from each client
 * IP within a specified time window. If the number of requests from a client exceeds the configured
 * maximum, the filter denies the request and responds with an HTTP 429 (Too Many Requests) status
 * code. Its {@code Retry-After} header tells the client after how many seconds the current time
 * window of its IP address ends.
 *
 * <p>The 429 response is written directly instead of via {@code sendError}. {@code sendError} would
 * forward the request to {@code /error}, which Spring Security denies with 403 in the deployed
 * environments.
 *
 * <p>Only the initial request dispatch is counted. Async (e.g. StreamingResponseBody) and error
 * re-dispatches are skipped by {@link OncePerRequestFilter}. Requests whose path starts with the
 * excluded path (e.g. actuator health checks and metrics scraping) are never limited.
 *
 * <p>The maximum number of requests, the time window and the excluded path are passed via the
 * constructor. Separate instances with their own limits and request counters can be registered for
 * different URL patterns, see {@code WebMvcConfig}.
 */
public class RateLimitFilter extends OncePerRequestFilter {
  private static final ObjectMapper OBJECT_MAPPER = new ObjectMapper();

  private final Cache<String, Integer> requestCountPerIpAddress;
  private final String excludedPathPrefix;
  private final int maxRequests;

  /**
   * Creates a rate limit filter allowing a number of requests per client IP within a time window.
   *
   * @param maxRequests maximum number of requests allowed per client IP within the time window
   * @param timeInSeconds duration of the time window in seconds
   * @param excludedPath path prefix of requests that are not rate limited, e.g. the actuator base
   *     path
   */
  public RateLimitFilter(int maxRequests, int timeInSeconds, String excludedPath) {

    this.maxRequests = maxRequests;
    this.excludedPathPrefix = excludedPath;

    requestCountPerIpAddress =
        Caffeine.newBuilder()
            .expireAfter(
                new Expiry<String, Integer>() {
                  @Override
                  public long expireAfterCreate(
                      @NotNull String key, @NotNull Integer value, long currentTime) {
                    return TimeUnit.SECONDS.toNanos(timeInSeconds);
                  }

                  @Override
                  public long expireAfterUpdate(
                      @NotNull String key,
                      @NotNull Integer value,
                      long currentTime,
                      long currentDuration) {
                    return currentDuration;
                  }

                  @Override
                  public long expireAfterRead(
                      @NotNull String key,
                      @NotNull Integer value,
                      long currentTime,
                      long currentDuration) {
                    return currentDuration;
                  }
                })
            .build();
  }

  @Override
  protected void doFilterInternal(
      @NotNull HttpServletRequest request,
      @NotNull HttpServletResponse response,
      @NotNull FilterChain filterChain)
      throws ServletException, IOException {

    String clientIpAddress = request.getRemoteAddr();
    Integer requestCount = requestCountPerIpAddress.getIfPresent(clientIpAddress);
    if (Objects.isNull(requestCount)) {
      requestCount = 0;
    }

    if (requestCount >= maxRequests) {
      writeTooManyRequests(response, secondsUntilWindowEnds(clientIpAddress));
      return;
    }

    requestCountPerIpAddress.put(clientIpAddress, requestCount + 1);
    filterChain.doFilter(request, response);
  }

  private static void writeTooManyRequests(HttpServletResponse response, long retryAfterSeconds)
      throws IOException {
    response.setStatus(HttpStatus.TOO_MANY_REQUESTS.value());
    response.setHeader(HttpHeaders.RETRY_AFTER, String.valueOf(retryAfterSeconds));
    response.setContentType(MediaType.APPLICATION_JSON_VALUE);
    response.setCharacterEncoding(StandardCharsets.UTF_8.name());
    response
        .getOutputStream()
        .write(OBJECT_MAPPER.writeValueAsBytes(CustomErrorResponse.tooManyRequests()));
  }

  /**
   * Returns the seconds until the time window of the given client IP ends, rounded up and at least
   * 1, so that a client retrying after that time is not limited again.
   */
  private long secondsUntilWindowEnds(String clientIpAddress) {
    Duration remaining =
        requestCountPerIpAddress
            .policy()
            .expireVariably()
            .flatMap(policy -> policy.getExpiresAfter(clientIpAddress))
            .orElse(Duration.ZERO);
    long seconds = remaining.toSeconds() + (remaining.toNanosPart() > 0 ? 1 : 0);
    return Math.max(1, seconds);
  }

  @Override
  protected boolean shouldNotFilter(@NotNull HttpServletRequest request) {
    return request.getRequestURI().startsWith(excludedPathPrefix);
  }

  /** Resets cache state to empty. */
  void reset() {
    requestCountPerIpAddress.invalidateAll();
  }
}
