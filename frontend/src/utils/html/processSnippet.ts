import sanitizeHtml from "sanitize-html";
import type { ProcessedHtml } from "./processHtml";

export const SEARCH_SNIPPET_ALLOWLIST: sanitizeHtml.IOptions = {
  allowedTags: ["b", "i", "mark"],
  allowedAttributes: {},
};

export const HIGHLIGHT_ONLY_ALLOWLIST: sanitizeHtml.IOptions = {
  allowedTags: ["mark"],
  allowedAttributes: {},
};

/**
 * Sanitizes a short HTML snippet, such as a highlighted search result, so it
 * can be shown with `HtmlContent`.
 */
export function processSnippet(
  html: string,
  allowlist: sanitizeHtml.IOptions,
): ProcessedHtml {
  return sanitizeHtml(html, allowlist) as ProcessedHtml;
}

/** Removes all tags from a snippet and keeps its text. */
export function snippetToText(html: string): string {
  return sanitizeHtml(html, { allowedTags: [], allowedAttributes: {} });
}
