<script setup lang="ts">
import type { LegislationExpression } from "~/types/api";

const { html, metadata } = defineProps<{
  html?: NormHtml;
  metadata: LegislationExpression;
}>();

const normTitle = computed(() => getNormTitle(metadata));
</script>

<template>
  <div class="dokumentenkopf">
    <hgroup>
      <!-- only show the alternate name as secondary if it isn't already being used as the main title -->
      <p
        v-if="html?.parts.titel"
        class="word-wrap typo-headline3-regular mb-8 wrap-break-word hyphens-auto"
      >
        {{ metadata.alternateName }}
      </p>

      <UiHtmlContent
        v-if="html?.parts.titel"
        class="wrap-break-word hyphens-auto"
        :html="html.parts.titel"
      />
      <div v-else class="titel wrap-break-word">
        {{ normTitle }}
      </div>
    </hgroup>

    <div class="content-grid">
      <DocumentsNormsDokumentenkopfFussnoten
        v-if="html?.parts.amtlicheFussnoten"
        class="content-grid-textblock mt-8"
        :html="html.parts.amtlicheFussnoten"
        :text-length="html.text.amtlicheFussnotenLength"
      />
    </div>
  </div>
</template>

<style scoped>
@reference "~/assets/main.css";

.dokumentenkopf {
  :deep(.titel) {
    @apply typo-headline1-bold hyphens-auto;
  }
}
</style>
