package de.bund.digitalservice.ris.search.validation;

import jakarta.validation.ConstraintValidator;
import jakarta.validation.ConstraintValidatorContext;
import java.util.regex.Pattern;

/** Validator for {@link DocumentNumber}. */
public class DocumentNumberValidator implements ConstraintValidator<DocumentNumber, String> {

  private static final Pattern DOCUMENT_NUMBER = Pattern.compile(DocumentNumber.PATTERN);

  @Override
  public boolean isValid(String value, ConstraintValidatorContext context) {
    return value == null || DOCUMENT_NUMBER.matcher(value).matches();
  }
}
