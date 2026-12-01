<script setup lang="ts">
import type { RouteLocationRaw, RouteLocationAsPath } from "#vue-router";
import type {
  SearchResultHeaderItem,
  TextHeaderItem,
} from "~/components/search/SearchResultHeader.vue";
import type { LegislationExpression, SearchResult } from "~/types/api";
import type { ProcessedHtml } from "~/utils/html/processHtml";
import {
  processSnippet,
  SEARCH_SNIPPET_ALLOWLIST,
} from "~/utils/html/processSnippet";
import type { SearchResultHeadingLevel } from "~/utils/search/searchResults";
import {
  getMatch,
  getSearchResultHeadline,
  getTitleWithFallback,
} from "~/utils/search/searchResults";

const { searchResult, headingLevel = "2" } = defineProps<{
  searchResult: SearchResult<LegislationExpression>;

  /** Heading level of the result title. */
  headingLevel?: SearchResultHeadingLevel;
}>();

const headlineStyle = computed(() => getSearchResultHeadline(headingLevel));

const privateFeaturesEnabled = usePrivateFeaturesFlag();
const route = useRoute();

const headline = computed(() =>
  getTitleWithFallback(
    getMatch("name", searchResult.textMatches),
    searchResult.item.name,
  ),
);

const secondaryTitle = computed<TextHeaderItem | undefined>(() =>
  searchResult.item.alternateName
    ? {
        type: "text",
        value: truncateAtWord(searchResult.item.alternateName, 90, true),
      }
    : undefined,
);

const resultTypeId = useId();

const headerItems = computed(() => {
  const items: SearchResultHeaderItem[] = [];

  items.push({ type: "text", value: searchResult.item.abbreviation });

  const validityStatus = formatNormValidity(searchResult.item.temporalCoverage);

  if (validityStatus) {
    items.push({
      type: "badge",
      value: validityStatus.label,
      color: validityStatus.color,
      class: "font-bold!",
    });
  }

  let dateValue: string | undefined = dateFormattedDDMMYYYY(
    searchResult.item.exampleOfWork.legislationDate,
  );

  if (privateFeaturesEnabled) {
    const coverage = temporalCoverageToValidityInterval(
      searchResult.item.temporalCoverage,
    );
    const from = dateFormattedDDMMYYYY(coverage?.from);
    const to = dateFormattedDDMMYYYY(coverage?.to);
    dateValue = from && to ? `${from} - ${to}` : from;
  }

  if (dateValue) {
    items.push({ type: "text", value: dateValue });
  }

  const docTypeItem: TextHeaderItem = {
    type: "text",
    value: "Norm",
    id: resultTypeId,
  };

  return {
    documentType: docTypeItem,
    otherItems: items,
  };
});

const detailPageRoute = computed<RouteLocationAsPath>(() => ({
  path: `/gesetze/${searchResult.item.legislationIdentifier}`,
  query: { from: route.fullPath },
}));

const relevantHighlights = computed(() =>
  searchResult.textMatches
    .filter((highlight) => highlight.name != "name")
    .map((hl) => {
      const textHasHighlight = hl.text.includes("<mark>");
      const text: ProcessedHtml | "" = textHasHighlight
        ? processSnippet(addEllipsis(hl.text), SEARCH_SNIPPET_ALLOWLIST)
        : "";

      const highlightRoute: RouteLocationRaw = {
        ...detailPageRoute.value,
        path: `${detailPageRoute.value.path}/${hl.location}`,
      };

      return {
        location: hl.location,
        name: processSnippet(hl.name, SEARCH_SNIPPET_ALLOWLIST),
        route: highlightRoute,
        text,
      };
    }),
);
</script>

<template>
  <div class="flex flex-col gap-8 hyphens-auto">
    <SearchResultHeader
      :document-type="headerItems.documentType"
      :items="headerItems.otherItems"
      :secondary-item="secondaryTitle"
    >
    </SearchResultHeader>

    <NuxtLink
      v-if="detailPageRoute"
      :to="detailPageRoute"
      :aria-describedby="resultTypeId"
      :class="headlineStyle.class"
    >
      <UiHtmlContent :as="headlineStyle.tag" :html="headline" />
    </NuxtLink>

    <div
      v-if="relevantHighlights.length"
      class="flex w-full flex-col gap-6"
      data-testid="highlights"
    >
      <div
        v-for="(highlight, index) in relevantHighlights"
        :key="highlight.name + index"
        class="flex flex-col"
      >
        <NuxtLink class="typo-link1-bold link-hover" :to="highlight.route">
          <UiHtmlContent as="span" :html="highlight.name" />
        </NuxtLink>
        <UiHtmlContent
          v-if="highlight.text"
          data-testid="highlighted-field"
          :html="highlight.text"
        />
      </div>
    </div>
  </div>
</template>
