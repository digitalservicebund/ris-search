import { describe, expect, it } from "vitest";
import { createPageError } from "~/utils/pageError";

describe("pageError", () => {
  describe("createPageError", () => {
    it("creates a fatal error from error details", () => {
      const error = createPageError({ status: 404, statusMessage: "Missing" });

      expect(isNuxtError(error)).toBe(true);
      expect(error.fatal).toBe(true);
      expect(error.status).toBe(404);
      expect(error.statusMessage).toBe("Missing");
    });

    it("makes an existing error fatal and keeps its status and message", () => {
      const existing = createError({ status: 503, message: "Unavailable" });

      const error = createPageError(existing);

      expect(error.fatal).toBe(true);
      expect(error.status).toBe(503);
      expect(error.message).toBe("Unavailable");
    });

    it("creates a fatal error from a message", () => {
      const error = createPageError("Something broke");

      expect(error.fatal).toBe(true);
      expect(error.message).toBe("Something broke");
    });
  });
});
