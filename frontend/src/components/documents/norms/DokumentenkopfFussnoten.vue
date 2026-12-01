<script setup lang="ts">
import type { ProcessedHtml } from "~/utils/html/processHtml";
const { html, textLength = 0 } = defineProps<{
  html: ProcessedHtml;
  textLength?: number;
}>();

const threshold = 3 * 60;

const wrapFootnote = computed(() => textLength > threshold);
</script>

<template>
  <div class="dokumentenkopf-fussnoten">
    <UiAccordion
      v-if="wrapFootnote"
      class="print:hidden"
      header-expanded="Fußnote ausblenden"
      header-collapsed="Fußnote anzeigen"
    >
      <UiHtmlContent :html="html" />
    </UiAccordion>

    <UiHtmlContent
      :data-show="!wrapFootnote"
      class="hidden data-[show=true]:block print:block"
      :html="html"
    />
  </div>
</template>

<style scoped>
@reference "~/assets/main.css";

.dokumentenkopf-fussnoten {
  :deep(.fussnoten) {
    @apply ris-label3-regular md:ris-label2-regular my-0 list-none space-y-12 pl-0 text-gray-900;
  }

  :deep(.fussnoten:before) {
    @apply hidden;
  }

  :deep(.rueckverweis) {
    @apply hidden;
  }

  :deep(.fussnote) {
    display: flex;
  }

  :deep(.fussnote .marker) {
    @apply min-w-32 align-super text-sm;
  }
}
</style>
