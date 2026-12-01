import type { TextMatch } from "~/types/api";
import type { ProcessedHtml } from "~/utils/html/processHtml";
import {
  processSnippet,
  SEARCH_SNIPPET_ALLOWLIST,
} from "~/utils/html/processSnippet";

export interface FieldDisplayProperties {
  id: string;
  title: string;
}

/** `text` is the highlighted snippet, or empty if it has no highlight */
export type ExtendedTextMatch = Omit<TextMatch, "text"> &
  FieldDisplayProperties & { text: ProcessedHtml | "" };

/**
 * Composable that computes the ordered, sanitised preview sections for a search
 * result card.
 *
 * @param textMatches - The raw text matches returned by the API for this result
 * @param fields - Ordered map from API field name to display properties (id,
 *   title)
 * @param maxSections - Optional cap on the number of sections shown (default:
 *   unlimited)
 */
export function useSearchResultSections(
  textMatches: MaybeRefOrGetter<TextMatch[]>,
  fields: Map<string, FieldDisplayProperties>,
  maxSections?: number,
) {
  const previewSections = computed<ExtendedTextMatch[]>(() => {
    const matchesVal = toValue(textMatches);
    const keys = [...fields.keys()];

    const sections = matchesVal
      .filter((match) => fields.has(match.name))
      .toSorted((a, b) => keys.indexOf(a.name) - keys.indexOf(b.name))
      .map<ExtendedTextMatch>((match) => {
        const textHasHighlight = match.text.includes("<mark>");
        const text: ProcessedHtml | "" = textHasHighlight
          ? processSnippet(addEllipsis(match.text), SEARCH_SNIPPET_ALLOWLIST)
          : "";

        // fields for match name are always defined since we filter for that above
        return { ...match, text, ...fields.get(match.name)! };
      });

    return Number.isInteger(maxSections)
      ? sections.slice(0, maxSections)
      : sections;
  });

  return previewSections;
}
