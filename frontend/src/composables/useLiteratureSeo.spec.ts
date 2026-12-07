import { mockNuxtImport } from "@nuxt/test-utils/runtime";
import { beforeEach, describe, expect, it, vi } from "vitest";
import { useLiteratureSeo } from "./useLiteratureSeo";

const { useSeo } = vi.hoisted(() => ({
  useSeo: vi.fn(),
}));

mockNuxtImport("useSeo", () => useSeo);

describe("useLiteratureSeo", () => {
  beforeEach(() => {
    vi.clearAllMocks();
  });

  describe("buildTitle", () => {
    it("builds title from documentType, year, and headline", () => {
      useLiteratureSeo({
        dokumenttypen: ["Aufsatz"],
        veroeffentlichungsJahre: ["2023"],
        haupttitel: "Grundrechte im digitalen Raum",
        dokumentarischerTitel: "Alternative Überschrift",
      });

      expect(useSeo).toHaveBeenCalledWith(
        expect.objectContaining({
          title: "Aufsatz, 2023, Grundrechte im digitalen Raum",
        }),
      );
    });

    it("falls back to the documentary title when the headline is missing", () => {
      useLiteratureSeo({
        dokumenttypen: ["Aufsatz"],
        veroeffentlichungsJahre: ["2023"],
        dokumentarischerTitel: "Alternative Überschrift",
      });

      expect(useSeo).toHaveBeenCalledWith(
        expect.objectContaining({
          title: "Aufsatz, 2023, Alternative Überschrift",
        }),
      );
    });

    it("uses fallback when documentTypes is empty", () => {
      useLiteratureSeo({
        dokumenttypen: [],
        veroeffentlichungsJahre: ["2023"],
        haupttitel: "Grundrechte im digitalen Raum",
      });

      expect(useSeo).toHaveBeenCalledWith(
        expect.objectContaining({
          title: "Literaturnachweis, 2023, Grundrechte im digitalen Raum",
        }),
      );
    });

    it("omits year when yearsOfPublication is empty", () => {
      useLiteratureSeo({
        dokumenttypen: ["Aufsatz"],
        veroeffentlichungsJahre: [],
        haupttitel: "Grundrechte im digitalen Raum",
      });

      expect(useSeo).toHaveBeenCalledWith(
        expect.objectContaining({
          title: "Aufsatz, Grundrechte im digitalen Raum",
        }),
      );
    });

    it("omits the headline when both headline and documentary title are missing", () => {
      useLiteratureSeo({
        dokumenttypen: ["Aufsatz"],
        veroeffentlichungsJahre: ["2023"],
      });

      expect(useSeo).toHaveBeenCalledWith(
        expect.objectContaining({
          title: "Aufsatz, 2023",
        }),
      );
    });

    it("uses only first documentType and first year when multiple are present", () => {
      useLiteratureSeo({
        dokumenttypen: ["Aufsatz", "Monografie"],
        veroeffentlichungsJahre: ["2023", "2024"],
        haupttitel: "Ein Titel",
      });

      expect(useSeo).toHaveBeenCalledWith(
        expect.objectContaining({
          title: "Aufsatz, 2023, Ein Titel",
        }),
      );
    });

    it("uses fallback when all fields are missing", () => {
      useLiteratureSeo({
        dokumenttypen: [],
        veroeffentlichungsJahre: [],
      });

      expect(useSeo).toHaveBeenCalledWith(
        expect.objectContaining({
          title: "Literaturnachweis",
        }),
      );
    });
  });
});
