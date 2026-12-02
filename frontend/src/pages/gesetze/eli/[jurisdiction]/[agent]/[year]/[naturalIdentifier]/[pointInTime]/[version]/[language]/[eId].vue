<script setup lang="ts">
import IcBaselineArrowBack from "~icons/ic/baseline-arrow-back";
import IcBaselineArrowForward from "~icons/ic/baseline-arrow-Forward";
import { NuxtLink } from "#components";
import type {
  RouteLocationRaw,
  RouteLocationAsPath,
  RouteLocationAsRelativeGeneric,
} from "#vue-router";
import type { BreadcrumbItem } from "~/components/Breadcrumbs.vue";
import type { MetadataItem } from "~/components/documents/Metadata.vue";
import type { TabView } from "~/components/documents/TabsLayout.vue";
import { useArticleSeo } from "~/composables/useArticleSeo";
import { useFassungsGesamtausgaben } from "~/composables/useFassungsGesamtausgaben";
import { useSearchBackLink } from "~/composables/useSearchBackLink";
import {
  type Article,
  type ArtikelFassung,
  DocumentKind,
  type JSONLDList,
  type LegislationExpressionPartSchema,
} from "~/types/api";

definePageMeta({
  alias: "/eli/:jurisdiction/:agent/:year/:naturalIdentifier/:pointInTime/:version/:language/:eId",
  layout: false,
  skipLinks: [
    { label: "Zum Gesetzestext", to: "#content" },
    { label: "Zum Fußbereich", to: "#footer" },
  ],
});

const route = useRoute();

const privateFeaturesEnabled = usePrivateFeaturesFlag();

const expressionEli = Object.values(route.params).slice(0, -1).join("/");
const eId = computed(() => {
  const eIdParam = Array.isArray(route.params.eId) ? route.params.eId[0] : route.params.eId;
  if (!eIdParam) {
    throw createPageError({ status: 404 });
  }

  return eIdParam.endsWith(".html") ? eIdParam.slice(0, -5) : eIdParam;
});

const { data, error } = await useFetchNormArticleContent(expressionEli, eId.value);

if (error.value) throw createPageError(error.value);

const norm = computed(() => data.value?.legislation);

const singleViewParts = computed(() => getPartsLeafNodes(norm.value?.hasPart ?? []));

const article: Ref<Article | undefined> = computed(() =>
  singleViewParts.value?.find((part) => decodeEId(part.eId) === eId.value),
);

const isArticle = computed(() => article.value?.partType === "article");

const isNormInForce = norm.value?.legislationLegalForce === "InForce";

function fetchFassungen() {
  if (!isArticle.value || !article.value?.revision) return undefined;
  const url = `/v1/article/work-example/${article.value?.revision}`;
  return useRisBackend<JSONLDList<ArtikelFassung>>(url);
}

function fetchValidGesamtausgaben() {
  const workEli = norm.value?.exampleOfWork.legislationIdentifier;
  if (isNormInForce || !workEli) return undefined;
  return useValidNormVersions(workEli);
}

const [fassungenResult, validVersions, { data: fassungGesamtausgaben }] = await Promise.all([
  fetchFassungen(),
  fetchValidGesamtausgaben(),
  useFassungsGesamtausgaben(() => (isArticle.value ? article.value?.revision : undefined)),
]);

if (fassungenResult?.error.value) {
  throw createPageError(fassungenResult.error.value);
}

if (validVersions?.error.value) {
  throw createPageError(validVersions.error.value);
}

const fassungen = computed(() => fassungenResult?.data.value?.member ?? []);

const displayFassungenTab = computed(
  () =>
    isArticle.value &&
    !!article.value?.revision &&
    (fassungen.value.length > 1 || fassungGesamtausgaben.value.length > 1),
);

const inForceExpressionEli = computed(() => {
  if (isNormInForce) return `eli/${expressionEli}`;
  const validVersion = validVersions?.data.value?.member?.[0];
  return validVersion?.item.legislationIdentifier;
});

const normAbbreviation = computed(() => norm.value?.abbreviation);

const html = computed(() => data.value?.html);

const normExpressionPath = `/gesetze/eli/${expressionEli}`;

const normExpressionRoute = computed<RouteLocationRaw>(() => ({
  path: normExpressionPath,
  query: { from: route.query.from },
}));

const expressionValidityLabel = computed(() =>
  tocHeadlineAdditionLabel(norm.value?.temporalCoverage),
);

const tableOfContents = computed(() => {
  if (!norm.value?.hasPart) return [];
  return tocItemsToTreeViewItems(
    norm.value.hasPart,
    (id) => ({
      path: normExpressionPath,
      hash: `#${id}`,
      query: { from: route.query.from },
    }),
    (id) => ({
      path: `${normExpressionPath}/${id}`,
      query: { from: route.query.from },
    }),
  );
});

useArticleSeo({
  abbreviation: normAbbreviation.value,
  name: article.value?.name,
  temporalCoverage: article.value?.temporalCoverage,
  headline: html.value?.text.headline,
  firstParagraph: html.value?.text.firstParagraph,
});

const previousArticleUrl: Ref<RouteLocationRaw | undefined> = computed(() =>
  getRouteForSiblingArticle(article.value, -1),
);

const nextArticleUrl: Ref<RouteLocationRaw | undefined> = computed(() =>
  getRouteForSiblingArticle(article.value, 1),
);

// Get all leaf nodes from the hasPart Tree.
function getPartsLeafNodes(
  parts: LegislationExpressionPartSchema[],
): LegislationExpressionPartSchema[] {
  const leaves: LegislationExpressionPartSchema[] = [];

  for (const part of parts) {
    if (!part.hasPart || part.hasPart.length === 0) {
      leaves.push(part);
    } else {
      leaves.push(...getPartsLeafNodes(part.hasPart));
    }
  }

  return leaves;
}

function getRouteForSiblingArticle(
  self: Article | undefined,
  offset: number,
): RouteLocationRaw | undefined {
  if (!norm.value || !self || !norm.value.hasPart) return undefined;

  const hasPart = singleViewParts.value;
  const newIndex = hasPart.findIndex((item) => item.eId === self?.eId) + offset;

  if (!hasPart[newIndex]) return undefined;

  return {
    name: route.name ?? undefined,
    query: route.query,
    params: { ...route.params, eId: decodeEId(hasPart[newIndex].eId) },
  };
}

const NORM_INFO_MAX_LENGTH = 23;

const searchBackLink = useSearchBackLink(DocumentKind.Norm);

const breadcrumbItems: Ref<BreadcrumbItem[]> = computed(() => {
  const currentNodePath = eId.value ? (findNodePath(tableOfContents.value, eId.value) ?? []) : [];

  const title = truncateAtWord(normAbbreviation.value ?? "", NORM_INFO_MAX_LENGTH, true);

  const fromQuery = route.query.from ? { from: route.query.from as string } : {};

  const list: BreadcrumbItem[] = [
    {
      label: searchBackLink.value.label,
      route: searchBackLink.value.route,
    },
    {
      label: title,
      route: { path: normExpressionPath, query: fromQuery },
      extendedLabel: normAbbreviation.value,
    },
  ];

  currentNodePath.forEach((node) => {
    // Normalize a route location (which can be a string or undefined into a
    // object describing a path so we can append the query later
    const base: RouteLocationAsPath | RouteLocationAsRelativeGeneric | undefined =
      typeof node.to === "string" ? { path: node.to } : node.to;

    list.push({
      label: node.title || node.subtitle || "",
      route: { ...base, query: fromQuery },
    });
  });

  return list;
});

const shortOrLongTitle = computed(() => norm.value?.alternateName ?? norm.value?.name);

const views = computed<OneOrMore<TabView>>(() => {
  const tabViews: OneOrMore<TabView> = [
    {
      path: "text",
      label: "Text",
    },
  ];

  if (displayFassungenTab.value) {
    tabViews.push({
      path: "fassungen",
      label: "Fassungen",
    });
  }

  return tabViews;
});

const metadataItems = computed<MetadataItem[]>(() => {
  const interval = temporalCoverageToValidityInterval(article.value?.temporalCoverage);
  return [
    {
      type: "text",
      label: "Gültig ab",
      value: dateFormattedDDMMYYYY(interval?.from),
    },
    {
      type: "text",
      label: "Gültig bis",
      value: dateFormattedDDMMYYYY(interval?.to),
    },
  ];
});

const fassungenDateFilterValue = ref<string>();

const textTabPanelTitleId = useId();
const fassungenTabPanelTitleId = useId();
const fassungenDateFilterInputId = useId();
</script>

<template>
  <NuxtLayout name="breadcrumb-page">
    <template #breadcrumb>
      <div>
        <div class="md:hidden">
          <Breadcrumbs :items="breadcrumbItems" collapse />
        </div>
        <div class="hidden md:block">
          <Breadcrumbs :items="breadcrumbItems" />
        </div>
      </div>
    </template>

    <div class="content-wrapper mb-24 space-y-24 sm:mb-32 sm:space-y-32 md:mb-40 md:space-y-40">
      <div>
        <p v-if="shortOrLongTitle" class="typo-headline3-regular mb-8 wrap-break-word hyphens-auto">
          {{ shortOrLongTitle }}
        </p>
        <UiHtmlContent
          as="h1"
          class="typo-headline1-bold wrap-break-word hyphens-auto"
          :html="html?.parts.ueberschrift"
        />

        <template v-if="norm?.fullCitation">
          <UiAccordion
            class="mt-16 print:hidden"
            header-collapsed="Vollzitat"
            header-expanded="Vollzitat"
          >
            <p class="typo-label2-regular max-w-prose pl-32 text-gray-900 2xl:pl-36">
              {{ norm.fullCitation }}
            </p>
          </UiAccordion>

          <p class="typo-label2-regular mt-16 hidden text-gray-900 print:block">
            {{ norm.fullCitation }}
          </p>
        </template>
      </div>

      <DocumentsNormsArticleVersionWarning
        v-if="article"
        :current-article="article"
        :fassungen
        :in-force-expression-eli="inForceExpressionEli"
      />

      <DocumentsMetadata v-if="privateFeaturesEnabled" :items="metadataItems" />
    </div>

    <DocumentsTabsLayout :views>
      <template #text>
        <section role="tabpanel" :aria-labelledby="textTabPanelTitleId">
          <SidebarLayout>
            <template v-if="!!html?.body">
              <DocumentsIncompleteDataMessage />
              <DocumentsNormsLegislationContent single-article>
                <UiHtmlContent class="akn-act" :html="html?.body" />
              </DocumentsNormsLegislationContent>

              <nav class="flex flex-row justify-between" aria-label="Paragrafen">
                <div class="flex flex-col">
                  <NuxtLink
                    v-if="previousArticleUrl"
                    :to="previousArticleUrl"
                    class="typo-link1-regular link-hover"
                  >
                    <div class="flex items-center space-x-8">
                      <IcBaselineArrowBack class="mt-1 shrink-0" />
                      <span>Vorheriger Paragraf</span>
                    </div>
                  </NuxtLink>
                </div>

                <div class="flex flex-col">
                  <NuxtLink
                    v-if="nextArticleUrl"
                    :to="nextArticleUrl"
                    class="typo-link1-regular link-hover"
                  >
                    <div class="flex items-center space-x-8">
                      <span>Nächster Paragraf</span>
                      <IcBaselineArrowForward class="mt-1 shrink-0" />
                    </div>
                  </NuxtLink>
                </div>
              </nav>
            </template>

            <template #sidebar>
              <DocumentsTableOfContents
                v-if="tableOfContents.length"
                :subheading="normAbbreviation"
                :subheading-to="normExpressionRoute"
                :subheading-addition="expressionValidityLabel"
                :table-of-contents="tableOfContents"
                :selected-key="eId"
              />
            </template>
          </SidebarLayout>
        </section>
      </template>

      <template v-if="displayFassungenTab && article?.revision && norm" #fassungen>
        <section role="tabpanel" :aria-labelledby="fassungenTabPanelTitleId">
          <div class="content-grid pt-32 pb-32 md:pb-56">
            <div class="col-span-12 md:col-span-8 xl:col-span-7" v-if="privateFeaturesEnabled">
              <h2 :id="fassungenTabPanelTitleId" class="typo-headline3-bold">
                Weitere Fassungen dieser Einzelnorm
              </h2>

              <div class="my-16 md:my-24">
                <label :for="fassungenDateFilterInputId" class="typo-label2-regular"
                  >Gültig am</label
                >
                <UiDateInput
                  v-model="fassungenDateFilterValue"
                  class="max-w-240"
                  :id="fassungenDateFilterInputId"
                />
              </div>

              <DocumentsNormsArtikelFassungenList
                :current-legislation-identifier="norm.legislationIdentifier"
                :current-fassung-id="article.revision"
                :fassungen
                :date-filter="fassungenDateFilterValue"
              />
            </div>

            <div class="content-grid-textblock" v-else>
              <h2 :id="fassungenTabPanelTitleId" class="typo-headline3-bold mb-24">
                Fassungen sind noch nicht verfügbar
              </h2>
              <p>
                Mit dem Livegang des neuen Rechtsinformationsportals werden auch außer Kraft
                getretene und zukünftig in Kraft tretende Fassungen der Einzelnormen zur Verfügung
                gestellt.
              </p>

              <h3 class="typo-headline3-bold mt-48 mb-24">
                Unterstützen Sie uns bei der Entwicklung dieser Funktion
              </h3>

              <p>
                Unser Ziel ist es, Rechtsinformationen für Bürgerinnen und Bürger leichter
                zugänglich zu machen. Deshalb suchen wir Menschen, die ihre Erfahrungen mit uns
                teilen und unseren Service testen.
              </p>

              <UiButton :as="NuxtLink" class="mt-16" :to="{ name: 'nutzungstests' }">
                Mehr über Nutzungstest erfahren
              </UiButton>
            </div>
          </div>
        </section>
      </template>
    </DocumentsTabsLayout>
  </NuxtLayout>
</template>
