import type { LegislationExpression } from "~/types/api";
import { getText, takeElements } from "~/utils/html/extract";
import type { ProcessHtmlResult } from "~/utils/html/processHtml";
import { DANGEROUSLY_SKIP_SANITIZATION, processHtml } from "~/utils/html/processHtml";
import {
  insertLineBreaksBetweenBracketedBlocks,
  resolveImageSources,
  rewriteLinks,
} from "~/utils/html/transforms";

export type NormHtml = ProcessHtmlResult<
  {
    titel: string | undefined;
    amtlicheFussnoten: string | undefined;
    nichtamtlicheFussnoten: string | undefined;
    inhaltsuebersicht: string | undefined;
    besondererHinweis: string | undefined;
  },
  {
    /** Text length of the amtliche Fußnoten, with whitespace as users see it */
    amtlicheFussnotenLength: number;
  }
>;

export type NormContent = {
  legislation: LegislationExpression;
  html: NormHtml;
};

export type UseFetchNormContentOptions = {
  rewriteLink: (link: string | null) => string | null;
};

const DOKUMENTENKOPF = ".dokumentenkopf:not(.akn-attachments *)";

const INHALTSUEBERSICHT =
  ".official-toc, .eingangsformel .inhaltsuebersicht .nichtamtliche-fussnoten";

export function useFetchNormContent(expressionEli: string, options?: UseFetchNormContentOptions) {
  const { $risBackend } = useNuxtApp();
  const backendUrl = useBackendUrl();

  return useAsyncData(
    `json+html for ${expressionEli}`,
    async () => {
      const metadata = await $risBackend<LegislationExpression>(
        `/v1/legislation/eli/${expressionEli}`,
      );
      const contentUrl = getContentUrl(metadata);

      const html = await $risBackend<string>(contentUrl, {
        headers: {
          Accept: "text/html",
        },
      });
      return {
        legislation: metadata,
        html: processNormHtml(html, backendUrl + contentUrl, options),
      };
    },
    { server: true, lazy: false },
  );
}

function processNormHtml(
  html: string,
  /** Absolute URL of the HTML, as the browser can reach it */
  contentUrl: string,
  options?: UseFetchNormContentOptions,
): NormHtml {
  const rewriteLink = options?.rewriteLink;
  const transforms = [
    resolveImageSources(contentUrl),
    ...(rewriteLink ? [rewriteLinks((href) => rewriteLink(href))] : []),
    insertLineBreaksBetweenBracketedBlocks(`${DOKUMENTENKOPF} .nichtamtliche-fussnoten`),
  ];

  return processHtml(html, {
    // TODO: replace with an allowlist (RISDEV-11107)
    allowlist: DANGEROUSLY_SKIP_SANITIZATION,
    transforms,
    isEmpty: isNormBodyEmpty,
    extract: extractNormParts,
  });
}

function extractNormParts(document: Document) {
  // Text first, because taking the parts removes the elements it is read from
  const amtlicheFussnotenText = getText(document, `${DOKUMENTENKOPF} .fussnoten`);
  const text = {
    amtlicheFussnotenLength: normalizeSpaces(amtlicheFussnotenText.join(" ")).length,
  };

  const parts = {
    titel: takeElements(document, `${DOKUMENTENKOPF} .titel`),
    amtlicheFussnoten: takeElements(document, `${DOKUMENTENKOPF} .fussnoten`),
    nichtamtlicheFussnoten: takeElements(document, `${DOKUMENTENKOPF} .nichtamtliche-fussnoten`),
    besondererHinweis: takeElements(document, `${DOKUMENTENKOPF} .akn-container`),
    inhaltsuebersicht: takeElements(document, INHALTSUEBERSICHT),
  };

  takeElements(document, DOKUMENTENKOPF);
  takeElements(document, ".akn-proprietary");
  takeElements(document, ".eingangsformel .inhaltsuebersicht");

  return { parts, text };
}

export type NormArticleContent = {
  legislation: LegislationExpression;
  html: ProcessHtmlResult<
    { ueberschrift: string | undefined },
    { headline: string | undefined; firstParagraph: string | undefined }
  >;
};

export function useFetchNormArticleContent(expressionEli: string, articleEId: string) {
  const { $risBackend } = useNuxtApp();
  const backendUrl = useBackendUrl();

  return useAsyncData(
    `json+html for ${expressionEli}/${articleEId}`,
    async () => {
      const metadata = await $risBackend<LegislationExpression>(
        `/v1/legislation/eli/${expressionEli}`,
      );
      const contentUrl = getContentUrl(metadata);
      // build the article URL by appending the eId in front of the .html suffix
      const adaptedContentUrl = contentUrl.replace(/\.html$/, `/${articleEId}.html`);
      const html = await $risBackend<string>(adaptedContentUrl, {
        headers: {
          Accept: "text/html",
        },
      });
      // images are stored next to the whole norm, so resolve them against its URL
      return { legislation: metadata, html: processArticleHtml(html, backendUrl + contentUrl) };
    },
    { immediate: !!articleEId, server: true, lazy: false },
  );
}

function processArticleHtml(html: string, contentUrl: string): NormArticleContent["html"] {
  return processHtml(html, {
    // TODO: replace with an allowlist (RISDEV-11107)
    allowlist: DANGEROUSLY_SKIP_SANITIZATION,
    transforms: [resolveImageSources(contentUrl)],
    extract: extractArticleParts,
  });
}

function extractArticleParts(document: Document) {
  const headline = getText(document, "h2.einzelvorschrift")[0];
  const firstParagraph = getText(document, "p")[0];

  const ueberschrift = takeElements(document, "h2.einzelvorschrift", {
    innerHtml: true,
  });

  return { parts: { ueberschrift }, text: { headline, firstParagraph } };
}

function getContentUrl(metadata: LegislationExpression) {
  const encoding = metadata?.encoding?.find((e) => e.encodingFormat === "text/html");

  const contentUrl = encoding?.contentUrl;

  if (!contentUrl) {
    throw new Error("contentUrl is missing", {
      cause: { encoding: metadata?.encoding },
    });
  }

  return contentUrl;
}
