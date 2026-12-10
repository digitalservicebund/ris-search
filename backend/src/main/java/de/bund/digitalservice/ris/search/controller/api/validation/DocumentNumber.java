package de.bund.digitalservice.ris.search.controller.api.validation;

import static java.lang.annotation.ElementType.FIELD;
import static java.lang.annotation.ElementType.PARAMETER;
import static java.lang.annotation.RetentionPolicy.RUNTIME;

import jakarta.validation.Constraint;
import jakarta.validation.Payload;
import jakarta.validation.ReportAsSingleViolation;
import jakarta.validation.constraints.Pattern;
import java.lang.annotation.Documented;
import java.lang.annotation.Retention;
import java.lang.annotation.Target;

/** Validates that a string is a well-formed document number, e.g. "STRE201770751". */
@Documented
@Pattern(regexp = DocumentNumber.PATTERN)
@ReportAsSingleViolation
@Constraint(validatedBy = {})
@Target({PARAMETER, FIELD})
@Retention(RUNTIME)
public @interface DocumentNumber {

  /** Regular expression a valid document number matches. */
  String PATTERN = "^[a-zA-Z]{4}\\d{9}$";

  /** Error message for invalid document numbers. */
  String message() default "Invalid document number format";

  /** Validation groups the constraint belongs to. */
  Class<?>[] groups() default {};

  /** Payload attached to the constraint. */
  Class<? extends Payload>[] payload() default {};
}
