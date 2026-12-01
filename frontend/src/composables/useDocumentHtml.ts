import type { Section } from "~/utils/html/extract";
import { getSections, getText } from "~/utils/html/extract";
import type { ProcessHtmlResult } from "~/utils/html/processHtml";
import {
  DANGEROUSLY_SKIP_SANITIZATION,
  processHtml,
} from "~/utils/html/processHtml";

export type DocumentHtml = ProcessHtmlResult<
  Record<never, never>,
  { sections: Section[]; firstParagraph: string | undefined }
>;

export function useDocumentHtml(url: string) {
  const { $risBackend } = useNuxtApp();

  return useAsyncData(
    `html for ${url}`,
    async () => {
      const html = await $risBackend<string>(url, {
        headers: { Accept: "text/html" },
      });
      return processDocumentHtml(html);
    },
    { server: true, lazy: false },
  );
}

function processDocumentHtml(html: string): DocumentHtml {
  return processHtml(html ?? "", {
    // TODO: replace with an allowlist (RISDEV-11107)
    allowlist: DANGEROUSLY_SKIP_SANITIZATION,
    extract: extractDocumentParts,
  });
}

function extractDocumentParts(document: Document) {
  const sections = getSections(document, "section");
  const firstParagraph = getText(document, "section p")[0];
  return { parts: {}, text: { sections, firstParagraph } };
}
