import type { Section } from "~/utils/html/extract";
import { getSections, getText } from "~/utils/html/extract";
import type { ProcessHtmlResult } from "~/utils/html/processHtml";
import { DANGEROUSLY_SKIP_SANITIZATION, processHtml } from "~/utils/html/processHtml";
import { resolveImageSources } from "~/utils/html/transforms";

export type DocumentHtml = ProcessHtmlResult<
  Record<never, never>,
  { sections: Section[]; firstParagraph: string | undefined }
>;

export type UseDocumentHtmlOptions = {
  /** Backend path the document's images are served from, e.g. `/v1/rechtsprechung/ABC/` */
  imageBasePath?: string;
};

export function useDocumentHtml(url: string, options?: UseDocumentHtmlOptions) {
  const { $risBackend } = useNuxtApp();
  const imageBaseUrl = options?.imageBasePath ? useBackendUrl(options.imageBasePath) : undefined;

  return useAsyncData(
    `html for ${url}`,
    async () => {
      const html = await $risBackend<string>(url, {
        headers: { Accept: "text/html" },
      });
      return processDocumentHtml(html, imageBaseUrl);
    },
    { server: true, lazy: false },
  );
}

function processDocumentHtml(html: string, imageBaseUrl?: string): DocumentHtml {
  return processHtml(html ?? "", {
    // TODO: replace with an allowlist (RISDEV-11107)
    allowlist: DANGEROUSLY_SKIP_SANITIZATION,
    transforms: imageBaseUrl ? [resolveImageSources(imageBaseUrl)] : [],
    extract: extractDocumentParts,
  });
}

function extractDocumentParts(document: Document) {
  const sections = getSections(document, "section");
  const firstParagraph = getText(document, "section p")[0];
  return { parts: {}, text: { sections, firstParagraph } };
}
