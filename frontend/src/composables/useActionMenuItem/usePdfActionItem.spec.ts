import { mockNuxtImport } from "@nuxt/test-utils/runtime";
import { describe, expect, it, vi } from "vitest";
import PdfIcon from "~icons/custom/pdf";
import { usePdfActionItem } from "~/composables/useActionMenuItem/usePdfActionItem";

const { trackMock } = vi.hoisted(() => ({ trackMock: vi.fn() }));

mockNuxtImport("useTracking", () => () => ({ track: trackMock }));

describe("usePdfActionItem", () => {
  it("creates an ActionMenuItem with the pdf url", async () => {
    const pdfItem = usePdfActionItem("https://example.com/foo.pdf");

    expect(pdfItem.label).toEqual("Als PDF speichern");
    expect(pdfItem.iconComponent).toEqual(PdfIcon);
    expect(pdfItem.disabled).toBeFalsy();
    expect(pdfItem.url).toEqual("https://example.com/foo.pdf");
  });

  it("is disabled without a url", async () => {
    const pdfItem = usePdfActionItem();

    expect(pdfItem.label).toEqual("Als PDF speichern");
    expect(pdfItem.iconComponent).toEqual(PdfIcon);
    expect(pdfItem.disabled).toBeTruthy();
    expect(pdfItem.url).toBeUndefined();
  });

  it("tracks the download", async () => {
    const pdfItem = usePdfActionItem("https://example.com/foo.pdf");

    await pdfItem.command?.();

    expect(trackMock).toHaveBeenCalledWith("pdf_downloaded");
  });
});
