import { describe, expect, it } from "vitest";
import PdfIcon from "~icons/custom/pdf";
import { usePdfActionItem } from "~/composables/useActionMenuItem/usePdfActionItem";

describe("usePdfActionItem", () => {
  it("creates an ActionMenuItem with the pdf url", async () => {
    const pdfItem = usePdfActionItem("https://example.com/foo.pdf");

    expect(pdfItem.label).toEqual("Als PDF speichern");
    expect(pdfItem.iconComponent).toEqual(PdfIcon);
    expect(pdfItem.disabled).toBeFalsy();
    expect(pdfItem.url).toEqual("https://example.com/foo.pdf");
    expect(pdfItem.command).toBeUndefined();
  });

  it("is disabled without a url", async () => {
    const pdfItem = usePdfActionItem();

    expect(pdfItem.label).toEqual("Als PDF speichern");
    expect(pdfItem.iconComponent).toEqual(PdfIcon);
    expect(pdfItem.disabled).toBeTruthy();
    expect(pdfItem.url).toBeUndefined();
    expect(pdfItem.command).toBeUndefined();
  });
});
