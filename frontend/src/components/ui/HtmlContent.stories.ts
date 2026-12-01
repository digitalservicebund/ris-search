import type { Meta, StoryObj } from "@storybook/vue3-vite";
import type { ProcessedHtml } from "../../utils/html/processHtml";
import { html } from "../../utils/tags";
import UiHtmlContent from "./HtmlContent.vue";

const meta: Meta<typeof UiHtmlContent> = {
  title: "HtmlContent",
  component: UiHtmlContent,
  tags: ["autodocs"],
  args: {
    html: "<p>Text with <b>bold</b> and <mark>highlighted</mark> parts</p>" as ProcessedHtml,
    as: "div",
  },
};

export default meta;
type Story = StoryObj<typeof meta>;

export const Default: Story = {
  render: (args) => ({
    components: { UiHtmlContent },
    setup() {
      return { args };
    },
    template: html`<UiHtmlContent v-bind="args" />`,
  }),
};
