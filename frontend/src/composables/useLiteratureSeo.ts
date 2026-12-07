export type UseLiteratureSeoInput = {
  dokumenttypen: string[];
  veroeffentlichungsJahre: string[];
  haupttitel?: string;
  dokumentarischerTitel?: string;
};

export function useLiteratureSeo({
  dokumenttypen,
  veroeffentlichungsJahre,
  haupttitel,
  dokumentarischerTitel,
}: UseLiteratureSeoInput) {
  useSeo({
    title: buildTitle({
      dokumenttypen,
      veroeffentlichungsJahre,
      haupttitel,
      dokumentarischerTitel,
    }),
  });
}

function buildTitle({
  dokumenttypen,
  veroeffentlichungsJahre,
  haupttitel,
  dokumentarischerTitel,
}: {
  dokumenttypen: string[];
  veroeffentlichungsJahre: string[];
  haupttitel?: string;
  dokumentarischerTitel?: string;
}) {
  const parts = [
    dokumenttypen[0] ?? "Literaturnachweis",
    veroeffentlichungsJahre[0] ?? "",
    (haupttitel || dokumentarischerTitel) ?? "",
  ].filter((it) => !isStringEmpty(it));

  return parts.join(", ");
}
