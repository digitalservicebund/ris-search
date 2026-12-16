<script setup lang="ts">
import type { TabView } from "~/components/documents/TabsLayout.vue";
import type { TreeItem } from "~/components/TreeView.vue";
import { useSearchBackLink } from "~/composables/useSearchBackLink";
import { DocumentKind, type Literaturnachweis } from "~/types/api";

definePageMeta({
  layout: false,
  skipLinks: [
    { label: "Zum Inhalt", to: "#main" },
    { label: "Zum Text", to: "#content" },
    { label: "Zum Fußbereich", to: "#footer" },
  ],
});

const route = useRoute();

const documentNumber = route.params.documentNumber?.toString();
if (!documentNumber) throw createPageError({ status: 404 });

const documentMetadataUrl = `/v1/literaturnachweise/${documentNumber}`;

const [{ data: literature, error: metadataError }, { data: html, error: contentError }] =
  await Promise.all([
    useRisBackend<Literaturnachweis>(documentMetadataUrl),
    // Mirrors the HTML contentUrl from EncodingSchemaFactory.literatureEncodingSchemas, built
    // locally so it can be fetched in parallel with the metadata
    useDocumentHtml(`${documentMetadataUrl}/${documentNumber}.html`),
  ]);

if (metadataError?.value) throw createPageError(metadataError.value);
if (contentError?.value) throw createPageError(contentError.value);

useLiteratureSeo({
  dokumenttypen: literature.value?.dokumenttypen ?? [],
  veroeffentlichungsJahre: literature.value?.veroeffentlichungsJahre ?? [],
  haupttitel: literature.value?.haupttitel,
  dokumentarischerTitel: literature.value?.dokumentarischerTitel,
});

const zitierungen = computed(() => {
  if (!literature.value) return undefined;
  const fromQueryString = searchParamToString(route.query.from);
  return getLiteraturnachweisZitierungen(literature.value, fromQueryString);
});

// Page contents ------------------------------------------

const views = computed<TabView[]>(() => {
  const tabViews: TabView[] = [];

  if (!isEmptyDocument.value) {
    tabViews.push({ path: "text", label: "Text" });
  }

  tabViews.push({
    path: "details",
    label: "Details",
  });

  if (zitierungen.value) {
    tabViews.push({ path: "zitierungen", label: "Zitierungen" });
  }

  return tabViews;
});

const textSectionId = useId();
const detailsSectionId = useId();
const zitierungenSectionId = useId();

const title = computed(() => getTitle(literature.value));
const isEmptyDocument = computed(() => html.value?.isEmpty ?? true);

const tocEntries = computed<TreeItem[]>(() => {
  return (html.value?.text.sections ?? []).map((entry) => ({
    key: entry.id,
    subtitle: entry.title,
    to: { hash: `#${entry.id}`, query: { from: route.query.from } },
  }));
});

const searchBackLink = useSearchBackLink(DocumentKind.Literature);

const breadcrumbs = computed(() => [
  {
    label: searchBackLink.value.label,
    route: searchBackLink.value.route,
  },
  { label: title.value ?? "Titelzeile nicht vorhanden" },
]);

const metadata = computed(() => getLiteratureMetadataItems(literature.value));

const detailItems = computed(() => getLiteratureDetailItems(literature.value));
</script>

<template>
  <NuxtLayout name="document" :breadcrumbs :metadata :title :views>
    <template #actionMenu>
      <DocumentsActionMenuLiteratureActionMenu :literature="literature" class="mb-auto" />
    </template>

    <template #details>
      <section
        :role="isEmptyDocument ? undefined : 'tabpanel'"
        :aria-labelledby="detailsSectionId"
        class="pt-32 pb-32 md:pb-56"
      >
        <h2 :id="detailsSectionId" class="typo-headline3-bold">Details</h2>
        <DocumentsIncompleteDataMessage class="my-24" />
        <DocumentsDetailsList :items="detailItems" />
      </section>
    </template>

    <template #text>
      <SidebarLayout>
        <section role="tabpanel" :aria-labelledby="textSectionId">
          <h2 :id="textSectionId" class="sr-only">Text</h2>
          <DocumentsIncompleteDataMessage class="my-24" />
          <UiHtmlContent class="literature" :html="html?.body" />
        </section>

        <template #sidebar>
          <client-only>
            <DocumentsTableOfContents v-if="tocEntries.length" :table-of-contents="tocEntries" />
          </client-only>
        </template>
      </SidebarLayout>
    </template>

    <template #zitierungen>
      <section
        v-if="zitierungen"
        role="tabpanel"
        :aria-labelledby="zitierungenSectionId"
        class="pt-32 pb-32 md:pb-56"
      >
        <h2 :id="zitierungenSectionId" class="typo-headline2-bold pb-24 2xl:pb-40">Zitierungen</h2>
        <DocumentsZitierungen :sections="zitierungen" />
      </section>
    </template>
  </NuxtLayout>
</template>

<style scoped>
@reference "~/assets/main.css";

:deep(.literature h1) {
  @apply hidden;
}

:deep(.literature h2) {
  @apply typo-headline2-bold my-24 inline-block;
}

:deep(.literature h3) {
  @apply typo-body-bold my-8;
}

:deep(.literature p) {
  @apply mb-16 wrap-break-word hyphens-auto;
}

:deep(.literature ul) {
  @apply mb-16;
}
</style>
