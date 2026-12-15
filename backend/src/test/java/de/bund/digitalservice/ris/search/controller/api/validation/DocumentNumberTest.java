package de.bund.digitalservice.ris.search.controller.api.validation;

import static org.assertj.core.api.Assertions.assertThat;

import jakarta.validation.Validation;
import jakarta.validation.Validator;
import jakarta.validation.ValidatorFactory;
import org.junit.jupiter.api.AfterAll;
import org.junit.jupiter.api.Test;
import org.junit.jupiter.params.ParameterizedTest;
import org.junit.jupiter.params.provider.ValueSource;

class DocumentNumberTest {

  private static final ValidatorFactory FACTORY = Validation.buildDefaultValidatorFactory();
  private static final Validator VALIDATOR = FACTORY.getValidator();

  private record Target(@DocumentNumber String documentNumber) {}

  @AfterAll
  static void closeFactory() {
    FACTORY.close();
  }

  @ParameterizedTest
  @ValueSource(strings = {"STRE201770751", "KORE000000000", "abcd123456789"})
  void acceptsWellFormedDocumentNumbers(String value) {
    assertThat(VALIDATOR.validate(new Target(value))).isEmpty();
  }

  @ParameterizedTest
  @ValueSource(
      strings = {
        "",
        "invalid",
        "STRE20177075",
        "STRE2017707512",
        "STR1201770751",
        "../STRE201770751"
      })
  void rejectsMalformedDocumentNumbers(String value) {
    assertThat(VALIDATOR.validate(new Target(value)))
        .singleElement()
        .satisfies(violation ->
            assertThat(violation.getMessage()).isEqualTo("Invalid document number format"));
  }

  @Test
  void leavesMissingValuesToOtherConstraints() {
    assertThat(VALIDATOR.validate(new Target(null))).isEmpty();
  }
}
