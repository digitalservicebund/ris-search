import type {
  JSONLDList,
  LegislationExpression,
  SearchResult,
} from "~/types/api";
import { getCurrentDateInGermanyFormatted } from "~/utils/dateFormatting";
import type { ProcessHtmlResult } from "~/utils/html/processHtml";
import {
  DANGEROUSLY_SKIP_SANITIZATION,
  processHtml,
} from "~/utils/html/processHtml";

export interface TranslationContent {
  "@id": string;
  name: string;
  inLanguage: string;
  translator: string;
  translationOfWork?: string;
  about: string;
  "ris:filename": string;
}

export interface TranslationData {
  content: TranslationContent;
  html: ProcessHtmlResult;
}

function notFoundError(message: string) {
  return createError({ statusCode: 404, statusMessage: message });
}

function translationsListURL() {
  return `/v1/translatedLegislation`;
}

function translationDetailURL(id: string) {
  return `/v1/translatedLegislation?id=${id}`;
}

function translationHtmlURL(filename: string) {
  return `/v1/translatedLegislation/${filename}`;
}

function legislationSearchURL(id: string, currentDate: string) {
  return `/v1/legislation?searchTerm=${id}&temporalCoverageFrom=${currentDate}&temporalCoverageTo=${currentDate}&size=100&pageIndex=0`;
}

export async function fetchTranslationList() {
  const { data } = await useRisBackend<TranslationContent[]>(
    translationsListURL(),
  );
  return { translations: data };
}

export async function fetchTranslationListWithIdFilter(id: string) {
  const { data } = await useRisBackend<TranslationContent[]>(
    translationDetailURL(id),
  );
  return { translations: data };
}

export function fetchTranslationAndHTML(id: string) {
  const { $risBackend } = useNuxtApp();

  return useAsyncData(
    `translation-and-html-${id}`,
    async () => {
      const translationsList = await $risBackend<TranslationContent[]>(
        translationDetailURL(id),
      );

      const firstTranslationsListElement = translationsList?.[0];
      if (!firstTranslationsListElement) {
        throw notFoundError("Translation not found");
      }

      const htmlFilename = firstTranslationsListElement["ris:filename"];
      if (htmlFilename === undefined) {
        throw notFoundError("Translation filename not found");
      }

      const htmlData = await $risBackend<string>(
        translationHtmlURL(htmlFilename),
        {
          headers: {
            Accept: "text/html",
          },
        },
      );

      return {
        content: firstTranslationsListElement,
        // TODO: replace with an allowlist (RISDEV-11107)
        html: processHtml(htmlData, {
          allowlist: DANGEROUSLY_SKIP_SANITIZATION,
        }),
      };
    },
    { server: true, lazy: false },
  );
}

export async function getGermanOriginal(id: string) {
  const { data } = await useRisBackend<
    JSONLDList<SearchResult<LegislationExpression>>
  >(legislationSearchURL(id, getCurrentDateInGermanyFormatted()));

  const firstResult = data.value?.member?.[0];
  return firstResult?.item?.abbreviation === id ? firstResult : null;
}
