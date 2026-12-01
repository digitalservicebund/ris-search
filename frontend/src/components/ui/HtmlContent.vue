<script lang="ts">
import { defineComponent, h, type PropType } from "vue";
import type { ProcessedHtml } from "../../utils/html/processHtml";

/**
 * Renders HTML from `processHtml` or `processSnippet`. Use this instead of
 * `v-html`, so all HTML shown to users has been processed.
 */
export default defineComponent({
  props: {
    html: {
      type: String as unknown as PropType<ProcessedHtml>,
      default: undefined,
    },
    as: { type: String, default: "div" },
  },
  setup(props) {
    return () => h(props.as, { innerHTML: props.html ?? "" });
  },
});
</script>
