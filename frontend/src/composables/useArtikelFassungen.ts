import type { JSONLDList, LegislationExpression } from "~/types/api.ts";
import type { ProcessedHtml } from "~/utils/html/processHtml";
import {
  DANGEROUSLY_SKIP_SANITIZATION,
  processHtml,
} from "~/utils/html/processHtml";

interface ArtikelFassungCacheEntry {
  html?: ProcessedHtml;
  gesamtausgaben: LegislationExpression[];
  error: boolean;
}

const errorEntry = { error: true, gesamtausgaben: [] };

export function useArtikelFassungen() {
  const { $risBackend } = useNuxtApp();
  const fassungenCache = ref(new Map<string, ArtikelFassungCacheEntry>());

  async function fetchFassungHtml(contentUrl: string) {
    try {
      const html = await $risBackend<string>(contentUrl, {
        headers: {
          Accept: "text/html",
        },
      });

      return processFassungHtml(html).body;
    } catch {
      return undefined;
    }
  }

  async function fetchGesamtausgaben(
    revision: string,
  ): Promise<LegislationExpression[] | undefined> {
    try {
      const data = await $risBackend<JSONLDList<LegislationExpression>>(
        `/v1/article/${revision}/legislations`,
      );

      return data.member ?? [];
    } catch {
      return undefined;
    }
  }

  async function updateCache({
    key,
    contentUrl,
    revision,
  }: {
    key: string;
    contentUrl?: string;
    revision?: string;
  }) {
    const existingEntry = fassungenCache.value.get(key);
    if (existingEntry && !existingEntry.error) return;

    if (!contentUrl || !revision) {
      fassungenCache.value.set(key, errorEntry);
      return;
    }

    const [html, gesamtausgaben] = await Promise.all([
      fetchFassungHtml(contentUrl),
      fetchGesamtausgaben(revision),
    ]);

    if (html === undefined || gesamtausgaben === undefined) {
      fassungenCache.value.set(key, errorEntry);
      return;
    }

    fassungenCache.value.set(key, {
      html,
      gesamtausgaben,
      error: false,
    });
  }

  return {
    fassungenCache,
    updateCache,
  };
}

function processFassungHtml(html: string) {
  return processHtml(html, {
    // TODO: replace with an allowlist (RISDEV-11107)
    allowlist: DANGEROUSLY_SKIP_SANITIZATION,
  });
}
