package de.bund.digitalservice.ris.search.models.errors;

import java.util.List;
import lombok.Builder;

/** Represents custom error response. */
@Builder
public record CustomErrorResponse(List<CustomError> errors) {

  /**
   * Creates the error response for HTTP status 429 (Too Many Requests).
   *
   * @return error response with a single "too_many_requests" error
   */
  public static CustomErrorResponse tooManyRequests() {
    CustomError error =
        CustomError.builder()
            .code("too_many_requests")
            .message("Too many requests. Please try again later")
            .parameter("")
            .build();
    return CustomErrorResponse.builder().errors(List.of(error)).build();
  }
}
