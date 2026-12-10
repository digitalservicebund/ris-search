package de.bund.digitalservice.ris.search.validation;

import static org.assertj.core.api.Assertions.assertThat;

import org.junit.jupiter.api.Test;
import org.junit.jupiter.params.ParameterizedTest;
import org.junit.jupiter.params.provider.ValueSource;

class DocumentNumberValidatorTest {

  private final DocumentNumberValidator validator = new DocumentNumberValidator();

  @ParameterizedTest
  @ValueSource(strings = {"STRE201770751", "KORE000000000", "abcd123456789"})
  void acceptsWellFormedDocumentNumbers(String value) {
    assertThat(validator.isValid(value, null)).isTrue();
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
    assertThat(validator.isValid(value, null)).isFalse();
  }

  @Test
  void leavesMissingValuesToOtherConstraints() {
    assertThat(validator.isValid(null, null)).isTrue();
  }
}
