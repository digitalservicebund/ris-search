package de.bund.digitalservice.ris.search.utils;

import static org.assertj.core.api.Assertions.assertThat;

import java.util.List;
import org.junit.jupiter.api.Test;

class MappingUtilsTest {

  @Test
  void mapListMapsEveryElement() {
    assertThat(MappingUtils.mapList(List.of("a", "bb", "ccc"), String::length))
        .containsExactly(1, 2, 3);
  }

  @Test
  void mapListReturnsEmptyListForEmptySource() {
    assertThat(MappingUtils.mapList(List.<String>of(), String::length)).isEmpty();
  }

  @Test
  void mapListReturnsNullForNullSource() {
    assertThat(MappingUtils.mapList(null, String::length)).isNull();
  }

  @Test
  void joinNonBlankJoinsPartsWithSpace() {
    assertThat(MappingUtils.joinNonBlank("a", "b c", "d")).isEqualTo("a b c d");
  }

  @Test
  void joinNonBlankSkipsNullAndBlankParts() {
    assertThat(MappingUtils.joinNonBlank(null, "a", "", " ", "b", null)).isEqualTo("a b");
  }

  @Test
  void joinNonBlankReturnsEmptyStringWithoutContent() {
    assertThat(MappingUtils.joinNonBlank(null, " ")).isEmpty();
  }
}
