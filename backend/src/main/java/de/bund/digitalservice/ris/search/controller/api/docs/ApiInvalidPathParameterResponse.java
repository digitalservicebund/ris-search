package de.bund.digitalservice.ris.search.controller.api.docs;

import de.bund.digitalservice.ris.search.models.errors.CustomErrorResponse;
import io.swagger.v3.oas.annotations.media.Content;
import io.swagger.v3.oas.annotations.media.Schema;
import io.swagger.v3.oas.annotations.responses.ApiResponse;
import java.lang.annotation.ElementType;
import java.lang.annotation.Retention;
import java.lang.annotation.RetentionPolicy;
import java.lang.annotation.Target;
import org.springframework.http.MediaType;

/**
 * Documents the 400 response returned when a path parameter cannot be converted, e.g. an invalid
 * date. The body is the {@link CustomErrorResponse} built by the controller exception handler, or
 * empty if the request's Accept header doesn't allow application/json.
 */
@Target({ElementType.METHOD, ElementType.TYPE})
@Retention(RetentionPolicy.RUNTIME)
@ApiResponse(
    responseCode = "400",
    description =
        "Path parameter with an invalid format, e.g. a date that cannot be parsed. The body is"
            + " empty if the request's Accept header doesn't allow application/json.",
    content =
        @Content(
            mediaType = MediaType.APPLICATION_JSON_VALUE,
            schema = @Schema(implementation = CustomErrorResponse.class)))
public @interface ApiInvalidPathParameterResponse {}
