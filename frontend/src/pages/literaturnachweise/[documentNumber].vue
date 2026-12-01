<script setup lang="ts">
import type { TabView } from "~/components/documents/TabsLayout.vue";
import type { TreeItem } from "~/components/TreeView.vue";
import { useSearchBackLink } from "~/composables/useSearchBackLink";
import { DocumentKind, type Literature } from "~/types/api";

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
if (!documentNumber) throw createError({ status: 404 });

const documentMetadataUrl = `/v1/literature/${documentNumber}`;

const [
  { data: literature, error: metadataError },
  { data: html, error: contentError },
] = await Promise.all([
  useRisBackend<Literature>(documentMetadataUrl),
  useDocumentHtml(`${documentMetadataUrl}.html`),
]);

if (metadataError?.value) throw createError(metadataError.value);
if (contentError?.value) throw createError(contentError.value);

useLiteratureSeo({
  documentTypes: literature.value?.documentTypes ?? [],
  yearsOfPublication: literature.value?.yearsOfPublication ?? [],
  headline: literature.value?.headline,
  alternativeHeadline: literature.value?.alternativeHeadline,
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

  return tabViews;
});

const textSectionId = useId();
const detailsSectionId = useId();

const title = computed(() => getTitle(literature.value));
const isEmptyDocument = computed(() => html.value?.isEmpty ?? true);

const tocEntries = computed<TreeItem[]>(() => {
  return (html.value?.text.sections ?? []).map((entry) => ({
    key: entry.id,
    subtitle: entry.title, // Subtitle for more subtle appearance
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
      <DocumentsActionMenuLiteratureActionMenu
        :literature="literature"
        class="mb-auto"
      />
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
            <DocumentsTableOfContents
              v-if="tocEntries.length"
              :table-of-contents="tocEntries"
            />
          </client-only>
        </template>
      </SidebarLayout>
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
