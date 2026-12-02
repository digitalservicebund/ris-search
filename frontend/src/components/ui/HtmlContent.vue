<script lang="ts">
import { defineComponent, h, type PropType } from "vue";
import type { ProcessedHtml } from "../../utils/html/processHtml";

/**
 * Renders HTML from `processHtml` or `processSnippet`. Use this instead of `v-html`, so all HTML
 * shown to users has been processed.
 *
 * This uses a render function instead of `<component :is>` in a template. That avoids the SSR
 * issues with `<component>` and setting `v-html` on `<component :is>`, which is an anti-pattern.
 * Since the tag is a string prop, the render function can only produce HTML tags, not components,
 * It also avoids an extra wrapping span. It lives in a `.vue` file instead of a `.ts` file so it's
 * recognizable as a component by its name.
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
