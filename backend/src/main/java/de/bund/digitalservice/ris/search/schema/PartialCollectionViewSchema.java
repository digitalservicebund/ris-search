package de.bund.digitalservice.ris.search.schema;

import io.swagger.v3.oas.annotations.media.Schema;
import lombok.Builder;
import org.jetbrains.annotations.Nullable;

/** A DTO for partial collection views, following schema.org naming guidelines. */
@Builder
public record PartialCollectionViewSchema(
    @Nullable @Schema(nullable = true) String first,
    @Nullable @Schema(nullable = true) String previous,
    @Nullable @Schema(nullable = true) String next,
    @Nullable @Schema(nullable = true) String last)
    implements JsonldResource {

  @Override
  @Schema(example = JsonldTypes.HYDRA_PARTIAL_COLLECTION_VIEW)
  public String getType() {
    return JsonldTypes.HYDRA_PARTIAL_COLLECTION_VIEW;
  }
}
