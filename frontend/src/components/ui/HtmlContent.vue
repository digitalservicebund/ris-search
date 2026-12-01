<script lang="ts">
import { defineComponent, h, type PropType } from "vue";
import type { ProcessedHtml } from "../../utils/html/processHtml";

/**
 * Renders HTML from `processHtml` or `processSnippet`. Use this instead of
 * `v-html`, so all HTML shown to users has been processed.
 *
 * Written as a render function because `v-html` on a dynamic `<component>` is
 * not rendered on the server.
 */
export default defineComponent({
  props: {
    html: {
      // The brand only exists for type checking, at runtime it's a string
      type: String as unknown as PropType<ProcessedHtml>,
      default: undefined,
    },
    /** The element that wraps the HTML */
    as: { type: String, default: "div" },
  },
  setup(props) {
    return () => h(props.as, { innerHTML: props.html ?? "" });
  },
});
</script>
