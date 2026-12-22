import PdfIcon from "~icons/custom/pdf";
import type { ActionMenuItem } from "~/components/documents/actionMenu/ActionMenu.vue";
import { useNavigateActionItem } from "~/composables/useActionMenuItem/useNavigateActionItem";

export function usePdfActionItem(pdfUrl?: string): ActionMenuItem {
  const { track } = useTracking();

  return {
    ...useNavigateActionItem("Als PDF speichern", PdfIcon, pdfUrl),
    command: () => track("pdf_downloaded"),
  };
}
