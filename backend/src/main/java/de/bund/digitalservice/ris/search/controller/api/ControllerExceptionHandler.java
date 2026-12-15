package de.bund.digitalservice.ris.search.controller.api;

import de.bund.digitalservice.ris.html.exception.FileTransformationException;
import de.bund.digitalservice.ris.search.exception.CustomValidationException;
import de.bund.digitalservice.ris.search.exception.OpenSearchFetchException;
import de.bund.digitalservice.ris.search.exception.OpenSearchTermLimitExceeded;
import de.bund.digitalservice.ris.search.models.errors.CustomError;
import de.bund.digitalservice.ris.search.models.errors.CustomErrorResponse;
import de.bund.digitalservice.ris.search.service.exception.XMLElementNotFoundException;
import io.swagger.v3.oas.annotations.media.Content;
import io.swagger.v3.oas.annotations.media.Schema;
import io.swagger.v3.oas.annotations.responses.ApiResponse;
import jakarta.validation.ConstraintViolationException;
import jakarta.validation.Path;
import java.io.IOException;
import java.nio.file.AccessDeniedException;
import java.util.List;
import java.util.Objects;
import org.apache.catalina.connector.ClientAbortException;
import org.apache.hc.core5.http.ConnectionClosedException;
import org.apache.tomcat.util.http.InvalidParameterException;
import org.slf4j.Logger;
import org.slf4j.LoggerFactory;
import org.springframework.core.NestedExceptionUtils;
import org.springframework.data.elasticsearch.UncategorizedElasticsearchException;
import org.springframework.http.HttpStatus;
import org.springframework.http.MediaType;
import org.springframework.http.ResponseEntity;
import org.springframework.http.converter.HttpMessageNotWritableException;
import org.springframework.validation.FieldError;
import org.springframework.web.HttpMediaTypeNotAcceptableException;
import org.springframework.web.HttpRequestMethodNotSupportedException;
import org.springframework.web.bind.MethodArgumentNotValidException;
import org.springframework.web.bind.MissingServletRequestParameterException;
import org.springframework.web.bind.annotation.ControllerAdvice;
import org.springframework.web.bind.annotation.ExceptionHandler;
import org.springframework.web.context.request.async.AsyncRequestNotUsableException;
import org.springframework.web.method.annotation.HandlerMethodValidationException;
import org.springframework.web.method.annotation.MethodArgumentTypeMismatchException;
import org.springframework.web.servlet.resource.NoResourceFoundException;
import org.springframework.web.util.DisconnectedClientHelper;

/**
 * Global exception handler for REST controllers. This class uses {@link ControllerAdvice} to
 * intercept exceptions thrown by controller methods and provide standardized error responses.
 */
@ControllerAdvice
public class ControllerExceptionHandler {

  private static final Logger logger = LoggerFactory.getLogger(ControllerExceptionHandler.class);

  public static final String CODE_FOR_400 = "bad_request";
  public static final String CODE_FOR_403 = "forbidden";
  public static final String CODE_FOR_404 = "not_found";

  /** OpenAPI description of a 422 response caused by invalid request parameters. */
  private static final String INVALID_PARAMETERS_DESCRIPTION =
      "Invalid request parameters. The body is empty if the request's Accept header doesn't"
          + " allow application/json.";

  /**
   * Handles exceptions of type {@link MethodArgumentNotValidException} and returns a standardized
   * error response with HTTP status 422 (Unprocessable Entity). This method extracts validation
   * errors from the exception and maps them to a list of custom error objects, which are included
   * in the error response.
   *
   * @param ex the {@link MethodArgumentNotValidException} s the exception raised when validating a
   *     method parameter individually.
   * @return a {@link ResponseEntity} containing a {@link CustomErrorResponse} object with the list
   *     of validation errors and an HTTP status of 422 (Unprocessable Entity)
   */
  @ExceptionHandler({MethodArgumentNotValidException.class})
  public final ResponseEntity<CustomErrorResponse> handleMethodArgumentNotValidException(
      MethodArgumentNotValidException ex) {
    List<CustomError> errors =
        ex.getBindingResult().getAllErrors().stream()
            .map(error -> {
              if (error instanceof FieldError e) {
                return getInvalidParameterError(e.getDefaultMessage(), e.getField());
              }
              return new CustomError("unknown", "Unknown error", "");
            })
            .toList();
    CustomErrorResponse errorResponse = CustomErrorResponse.builder().errors(errors).build();
    return ResponseEntity.status(HttpStatus.UNPROCESSABLE_CONTENT).body(errorResponse);
  }

  /**
   * Handles exceptions of type {@link HandlerMethodValidationException} and returns a standardized
   * error response with HTTP status 422 (Unprocessable Entity). This method extracts validation
   * errors from the exception and maps them to a list of custom error objects, which are included
   * in the error response.
   *
   * <p>Declares no {@code produces}, so it answers every request except those whose {@code Accept}
   * header first names a type of {@link #handleHandlerMethodValidationExceptionWithoutBody()}.
   *
   * @param ex the {@link HandlerMethodValidationException} is the exception raised when validating
   *     a method parameter individually.
   * @return a {@link ResponseEntity} containing a {@link CustomErrorResponse} object with the list
   *     of validation errors and an HTTP status of 422 (Unprocessable Entity)
   */
  @ExceptionHandler(HandlerMethodValidationException.class)
  @ApiResponse(
      responseCode = "422",
      description = INVALID_PARAMETERS_DESCRIPTION,
      content =
          @Content(
              mediaType = MediaType.APPLICATION_JSON_VALUE,
              schema = @Schema(implementation = CustomErrorResponse.class)))
  public final ResponseEntity<CustomErrorResponse> handleHandlerMethodValidationException(
      HandlerMethodValidationException ex) {
    List<CustomError> errors =
        ex.getParameterValidationResults().stream()
            .flatMap(result -> {
              String paramName = result.getMethodParameter().getParameterName();
              return result.getResolvableErrors().stream()
                  .map(error -> {
                    if (error instanceof FieldError e) {
                      return getInvalidParameterError(e.getDefaultMessage(), e.getField());
                    }
                    return getInvalidParameterError(error.getDefaultMessage(), paramName);
                  });
            })
            .toList();

    CustomErrorResponse errorResponse = CustomErrorResponse.builder().errors(errors).build();
    return ResponseEntity.status(HttpStatus.UNPROCESSABLE_CONTENT).body(errorResponse);
  }

  /**
   * Handles {@link HandlerMethodValidationException}s for requests that ask for one of the non-JSON
   * types our endpoints produce, e.g. a PDF download requested with {@code Accept:
   * application/pdf}. A JSON body couldn't be written for them, so the response carries the status
   * only. Spring picks this handler over {@link
   * #handleHandlerMethodValidationException(HandlerMethodValidationException)} when the first
   * accepted type matches one of these exactly.
   *
   * @return an empty {@link ResponseEntity} with HTTP status 422 (Unprocessable Entity)
   */
  @ExceptionHandler(
      exception = HandlerMethodValidationException.class,
      produces = {
        MediaType.APPLICATION_PDF_VALUE,
        "application/zip",
        MediaType.APPLICATION_XML_VALUE,
        MediaType.TEXT_HTML_VALUE
      })
  public final ResponseEntity<Void> handleHandlerMethodValidationExceptionWithoutBody() {
    return ResponseEntity.status(HttpStatus.UNPROCESSABLE_CONTENT).build();
  }

  /**
   * Handles exceptions of type {@link ConstraintViolationException} and returns a standardized
   * error response with HTTP status 400 (Bad Request). The method extracts constraint violation
   * details and maps them to a list of custom error objects included in the response.
   *
   * @param ex the {@link ConstraintViolationException} containing the validation errors
   * @return a {@link ResponseEntity} containing a {@link CustomErrorResponse} object with the list
   *     of validation errors and an HTTP status of 400 (Bad Request)
   */
  @ExceptionHandler({ConstraintViolationException.class})
  public final ResponseEntity<CustomErrorResponse> handleException(
      ConstraintViolationException ex) {

    List<CustomError> violations =
        ex.getConstraintViolations().stream()
            .map(violation -> {
              var iterator = violation.getPropertyPath().iterator();
              Path.Node lastNode = null;
              while (iterator.hasNext()) {
                lastNode = iterator.next();
              }
              String propertyName = "";
              if (!Objects.isNull(lastNode)) {
                propertyName = lastNode.getName();
              }
              return new CustomError("invalid parameter", violation.getMessage(), propertyName);
            })
            .toList();

    CustomErrorResponse errorResponse = CustomErrorResponse.builder().errors(violations).build();
    return ResponseEntity.status(HttpStatus.BAD_REQUEST).body(errorResponse);
  }

  private CustomError getInvalidParameterError(String message, String field) {
    return new CustomError("invalid_parameter_value", message, field);
  }

  /**
   * Handles exceptions of type {@link CustomValidationException} and returns a standardized error
   * response with HTTP status 422 (Unprocessable Entity).
   *
   * @param exception the {@link CustomValidationException} instance containing validation errors
   *     that need to be processed and returned in the response
   * @return a {@link ResponseEntity} containing a {@link CustomErrorResponse} object with the list
   *     of validation errors and an HTTP status of 422 (Unprocessable Entity)
   */
  @ExceptionHandler(CustomValidationException.class)
  public ResponseEntity<CustomErrorResponse> handleCustomValidationException(
      CustomValidationException exception) {
    logger.warn("Validation failed: {}", exception.getErrors());
    var errorResponse = CustomErrorResponse.builder().errors(exception.getErrors()).build();
    return ResponseEntity.status(HttpStatus.UNPROCESSABLE_CONTENT).body(errorResponse);
  }

  /**
   * This method is used to handle a {@link
   * org.springframework.web.bind.MissingServletRequestParameterException} in a way that it also
   * return a {@link CustomErrorResponse} .
   *
   * @param ex the {@link org.springframework.web.bind.MissingServletRequestParameterException} that
   *     is thrown during the validation of a request
   * @return the response entity with the error response
   */
  @ExceptionHandler(MissingServletRequestParameterException.class)
  public ResponseEntity<CustomErrorResponse> handleMissingServletRequestParameter(
      MissingServletRequestParameterException ex) {
    var errorDetail =
        CustomError.builder()
            .code("information_missing")
            .parameter(ex.getParameterName())
            .message(ex.getMessage())
            .build();
    CustomErrorResponse errorResponse =
        CustomErrorResponse.builder().errors(List.of(errorDetail)).build();
    return ResponseEntity.status(HttpStatus.UNPROCESSABLE_CONTENT).body(errorResponse);
  }

  /**
   * This ExceptionHandler maps MethodArgumentTypeMismatchExceptions that occur during type
   * conversion of Controller arguments
   *
   * @param ex the {@link
   *     org.springframework.web.method.annotation.MethodArgumentTypeMismatchException} that is
   *     thrown during the type conversion of controller arguments
   * @return @{@link org.springframework.http.ResponseEntity} with httpStatus 400
   */
  @ExceptionHandler(MethodArgumentTypeMismatchException.class)
  public ResponseEntity<CustomErrorResponse> handleControllerParameterTypeMismatchErrors(
      MethodArgumentTypeMismatchException ex) {

    CustomError error = new CustomError(CODE_FOR_400, "The request could not be parsed", "");
    CustomErrorResponse errorResponse =
        CustomErrorResponse.builder().errors(List.of(error)).build();
    logger.warn(ex.getMessage(), ex);
    return ResponseEntity.status(HttpStatus.BAD_REQUEST).body(errorResponse);
  }

  /**
   * Handles a path or query parameter that can't be converted to its type, e.g. an invalid date,
   * like {@link #handleControllerParameterTypeMismatchErrors}, but for clients that ask for HTML,
   * XML, PDF or ZIP. They don't accept the JSON error body, so only the status is returned.
   *
   * @param ex the exception thrown when a controller argument can't be converted
   * @return an empty response with HTTP status 400 (Bad Request)
   */
  @ExceptionHandler(
      exception = MethodArgumentTypeMismatchException.class,
      produces = {
        MediaType.APPLICATION_PDF_VALUE,
        "application/zip",
        MediaType.APPLICATION_XML_VALUE,
        MediaType.TEXT_HTML_VALUE
      })
  public ResponseEntity<Void> handleControllerParameterTypeMismatchErrorsWithoutBody(
      MethodArgumentTypeMismatchException ex) {
    logger.warn(ex.getMessage(), ex);
    return ResponseEntity.status(HttpStatus.BAD_REQUEST).build();
  }

  /**
   * Handles exceptions of types {@link IllegalArgumentException}, {@link
   * FileTransformationException}, and {@link Exception}, logs the error, and returns a standardized
   * error response with HTTP status 500 (Internal Server Error).
   *
   * @param ex the exception instance being handled, which can be an {@link
   *     IllegalArgumentException}, {@link FileTransformationException}, or a generic {@link
   *     Exception}
   * @return a {@link ResponseEntity} containing a {@link CustomErrorResponse} object with error
   *     details and an HTTP status of 500 (Internal Server Error)
   */
  @ExceptionHandler({
    IllegalArgumentException.class,
    FileTransformationException.class,
    Exception.class
  })
  public ResponseEntity<CustomErrorResponse> handleMissingServletRequestParameter(Exception ex) {
    logger.error(ex.getMessage(), ex);
    return return500();
  }

  /**
   * log error when requested xml elements are not found
   *
   * @param ex {@link XMLElementNotFoundException}
   * @return {@link org.springframework.http.ResponseEntity} with empty body
   */
  @ExceptionHandler(XMLElementNotFoundException.class)
  public ResponseEntity<CustomErrorResponse> handleMissingServletRequestParameter(
      XMLElementNotFoundException ex) {

    logger.error(ex.getMessage(), ex);
    return ResponseEntity.status(HttpStatus.NOT_FOUND).build();
  }

  /**
   * Handles exceptions of type {@link AccessDeniedException} and returns a standardized error
   * response with HTTP status 403 (Forbidden).
   *
   * @param ex the {@link AccessDeniedException} instance representing an attempt to access a
   *     resource without proper authorization
   * @return a {@link ResponseEntity} containing a {@link CustomErrorResponse} object with error
   *     details and an HTTP status of 403 (Forbidden)
   */
  @ExceptionHandler(AccessDeniedException.class)
  public ResponseEntity<CustomErrorResponse> handleAccessDeniedException(AccessDeniedException ex) {
    logger.warn(ex.getMessage());
    return return403();
  }

  /**
   * Handles exceptions of type {@link NoResourceFoundException} and returns a standardized error
   * response with HTTP status 404 (Not Found).
   *
   * @param ex the {@link NoResourceFoundException} instance representing the error condition when
   *     the requested resource is not found
   * @return a {@link ResponseEntity} containing a {@link CustomErrorResponse} object with error
   *     details and an HTTP status of 404 (Not Found)
   */
  @ExceptionHandler(NoResourceFoundException.class)
  public ResponseEntity<CustomErrorResponse> handleRouteNotFoundException(
      NoResourceFoundException ex) {
    logger.warn(ex.getMessage());
    CustomError error = new CustomError(CODE_FOR_404, "The requested data could not be found", "");
    CustomErrorResponse errorResponse =
        CustomErrorResponse.builder().errors(List.of(error)).build();
    return ResponseEntity.status(HttpStatus.NOT_FOUND).body(errorResponse);
  }

  /**
   * Handles exceptions of type {@link OpenSearchFetchException} and returns a standardized error
   * response with HTTP status 500 (Internal Server Error).
   *
   * <p>A connection from the client's pool that OpenSearch has closed on its side surfaces as a
   * {@link ConnectionClosedException} the next time that connection is used. This is transient, it
   * happens during regular operation and the next request succeeds again, so it is logged with
   * level warn.
   *
   * @param ex the {@link OpenSearchFetchException} instance thrown during OpenSearch data retrieval
   *     failure
   * @return a {@link ResponseEntity} containing a {@link CustomErrorResponse} object with error
   *     details and an HTTP status of 500
   */
  @ExceptionHandler(OpenSearchFetchException.class)
  public ResponseEntity<CustomErrorResponse> handleElasticsearchException(
      OpenSearchFetchException ex) {
    if (NestedExceptionUtils.getMostSpecificCause(ex) instanceof ConnectionClosedException
        && ex.getMessage().equals("Connection closed by peer")) {
      logger.warn("Opensearch connection closed by peer");
    } else {
      logger.error("Opensearch fetch error", ex);
    }

    CustomError error =
        new CustomError(
            HttpStatus.INTERNAL_SERVER_ERROR.toString(),
            "The requested data could not be fetched.",
            "");
    CustomErrorResponse errorResponse =
        CustomErrorResponse.builder().errors(List.of(error)).build();
    return ResponseEntity.status(HttpStatus.INTERNAL_SERVER_ERROR).body(errorResponse);
  }

  /**
   * Handles exceptions of type {@link UncategorizedElasticsearchException} and returns a
   * standardized error response with HTTP status 500 (Internal Server Error).
   *
   * <p>This is reached once the {@code RetryTemplate} configured in {@code
   * OpensearchRetryConfiguration} has given up: either the failure isn't retryable (e.g. a
   * malformed query that a controller didn't already translate into a {@link
   * de.bund.digitalservice.ris.search.exception.CustomValidationException}) or retries were
   * exhausted. By this point there is nothing left to retry, so it is always logged as an error.
   *
   * @param ex the {@link UncategorizedElasticsearchException} instance thrown by an OpenSearch
   *     operation
   * @return a {@link ResponseEntity} containing a {@link CustomErrorResponse} object with error
   *     details and an HTTP status of 500
   */
  @ExceptionHandler(UncategorizedElasticsearchException.class)
  public ResponseEntity<CustomErrorResponse> handleUncategorizedElasticsearchException(
      UncategorizedElasticsearchException ex) {
    logger.error("OpenSearch request failed", ex);
    return return500();
  }

  /**
   * Creates and returns a ResponseEntity containing a standardized error response with HTTP status
   * 403. The error response encapsulates an error message indicating that access is not allowed,
   * including cases of improper access such as using the wrong method.
   *
   * @return ResponseEntity containing a CustomErrorResponse object with error details and an HTTP
   *     status of 403 (Forbidden).
   */
  public static ResponseEntity<CustomErrorResponse> return403() {
    CustomError error =
        CustomError.builder()
            .code(CODE_FOR_403)
            .message(
                "Access is not allowed. This includes some cases of improper access such as wrong method.")
            .parameter("")
            .build();
    CustomErrorResponse errorResponse =
        CustomErrorResponse.builder().errors(List.of(error)).build();
    return ResponseEntity.status(HttpStatus.FORBIDDEN).body(errorResponse);
  }

  /**
   * Creates and returns a ResponseEntity containing a standardized error response with HTTP status
   * 429. The error response encapsulates an error message indicating "Too Many Requests".
   *
   * @return ResponseEntity containing a CustomErrorResponse object with error details and an HTTP
   *     status of 429 (Too Many Requests).
   */
  public static ResponseEntity<CustomErrorResponse> return429() {
    return ResponseEntity.status(HttpStatus.TOO_MANY_REQUESTS)
        .body(CustomErrorResponse.tooManyRequests());
  }

  /**
   * Creates and returns a ResponseEntity containing a standardized error response with HTTP status
   * 500. The error response encapsulates an internal server error message.
   *
   * @return ResponseEntity containing a CustomErrorResponse object with error details and an HTTP
   *     status of 500 (Internal Server Error).
   */
  public static ResponseEntity<CustomErrorResponse> return500() {
    CustomError error =
        new CustomError(
            "internal_error", "An unexpected error occurred. Please try again later.", "");
    CustomErrorResponse errorResponse =
        CustomErrorResponse.builder().errors(List.of(error)).build();
    return ResponseEntity.status(HttpStatus.INTERNAL_SERVER_ERROR).body(errorResponse);
  }

  /**
   * Checks if a HttpMessageNotWritableException was caused by the client disconnecting, e.g. when a
   * client aborts a request during json serialization.
   *
   * @param exception HttpMessageNotWritableException
   * @return standard 500 ResponseEntity or null in case the client disconnected
   */
  @ExceptionHandler({HttpMessageNotWritableException.class})
  public ResponseEntity<CustomErrorResponse> handleHttpMessageNotWritableException(
      HttpMessageNotWritableException exception) {
    if (DisconnectedClientHelper.isClientDisconnectedException(exception)) {
      logger.warn("connection closed by client: {}", exception.getMessage());
      // return null since the connection is already lost
      return null;
    }
    logger.error(exception.getMessage(), exception);
    return return500();
  }

  /**
   * Logs {@link ClientAbortException}s and {@link AsyncRequestNotUsableException}s with log level
   * warn. Both are thrown when the client closed the connection before the response was written,
   * e.g. for byte[], Resource or StreamingResponseBody responses that are not serialized by
   * Jackson. Does not return a ResponseEntity since the connection is lost already.
   *
   * @param exception ClientAbortException or AsyncRequestNotUsableException
   */
  @ExceptionHandler({ClientAbortException.class, AsyncRequestNotUsableException.class})
  public void handleClientDisconnect(IOException exception) {
    logger.warn("connection closed by client: {}", exception.getMessage());
  }

  /**
   * Handles exceptions of type {@link InvalidParameterException} and returns a standardized error
   * response with HTTP status 400 (Bad Request).
   *
   * @param ex the {@link InvalidParameterException} containing the error
   * @return a {@link ResponseEntity} containing a {@link CustomError} object with the error message
   */
  @ExceptionHandler(InvalidParameterException.class)
  public ResponseEntity<CustomError> handleInvalidTomcatParameter(InvalidParameterException ex) {
    // NOTE : This is org.apache.tomcat.util.http.InvalidParameterException and not
    // java.security.InvalidParameterException therefore represents a client error

    logger.warn("Invalid parameter provided by api user : {}", ex.getMessage());

    CustomError error =
        CustomError.builder().code("invalid_parameter").message(ex.getMessage()).build();
    return ResponseEntity.status(HttpStatus.BAD_REQUEST).body(error);
  }

  /**
   * Handles exceptions of type {@link OpenSearchTermLimitExceeded} and returns a standardized error
   * response with HTTP status 400 (Bad Request).
   *
   * @param ex the {@link OpenSearchTermLimitExceeded} containing the error
   * @return a {@link ResponseEntity} containing a {@link CustomError} object with the error message
   */
  @ExceptionHandler(OpenSearchTermLimitExceeded.class)
  public ResponseEntity<CustomErrorResponse> handleExceededSearchTermLimit(
      OpenSearchTermLimitExceeded ex) {
    CustomError error =
        CustomError.builder().code("invalid_parameter").message(ex.getMessage()).build();
    return ResponseEntity.status(HttpStatus.BAD_REQUEST)
        .body(CustomErrorResponse.builder().errors(List.of(error)).build());
  }

  /**
   * handles HttpRequestMethodNotSupportedException
   *
   * @param ex HttpRequestMethodNotSupportedException
   * @return a {@link CustomErrorResponse} object with error details
   */
  @ExceptionHandler(HttpRequestMethodNotSupportedException.class)
  public ResponseEntity<CustomErrorResponse> handleMethodNotSupported(
      HttpRequestMethodNotSupportedException ex) {
    CustomError error =
        CustomError.builder().code("method_not_allowed").message(ex.getMessage()).build();
    return ResponseEntity.status(HttpStatus.METHOD_NOT_ALLOWED)
        .body(new CustomErrorResponse(List.of(error)));
  }

  /**
   * handles HttpMediaTypeNotAcceptableException
   *
   * @param ex HttpMediaTypeNotAcceptableException
   * @return a {@link CustomErrorResponse} object with error details
   */
  @ExceptionHandler(HttpMediaTypeNotAcceptableException.class)
  public ResponseEntity<CustomErrorResponse> handleMediaTypeNotAcceptable(
      HttpMediaTypeNotAcceptableException ex) {
    CustomError error =
        CustomError.builder().code("not_acceptable").message(ex.getMessage()).build();
    // The client's Accept header can't be satisfied, so content negotiation would fail again
    // for the error body. Force JSON so the error can still be written.
    return ResponseEntity.status(HttpStatus.NOT_ACCEPTABLE)
        .contentType(MediaType.APPLICATION_JSON)
        .body(new CustomErrorResponse(List.of(error)));
  }
}
