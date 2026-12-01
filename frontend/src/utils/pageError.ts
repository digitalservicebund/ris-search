import type { NuxtError } from "#app";

/**
 * Creates an error that shows the error page when thrown during a page's setup.
 *
 * Nuxt only shows the error page for a `createError` thrown on the client if
 * the error is fatal. Without it, client-side navigation ends on a blank page.
 */
export function createPageError(
  input: string | Error | Partial<NuxtError>,
): NuxtError {
  const error = createError(input);
  error.fatal = true;
  return error;
}
