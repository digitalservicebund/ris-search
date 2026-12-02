# 31. Prefix OpenSearch fields by document kind

Date: 2026-12-02

## Status

Accepted

## Context

Following [ADR 24](0024-use-german-for-domain-specific-terms-in-code.md) and
[ADR 27](0027-json-ld-with-german-fields-and-schema-org.md), we want to use
German terms for the OpenSearch index fields too. Today they mix English and
German.

The search across all document kinds queries all indices at once through the
`documents` alias, and there OpenSearch treats fields with the same name as one
field. With German names, fields of different document kinds would collide,
for example `dokumenttyp` or `datum`, although their meaning, mapping and boost
value can differ. Boosts are set per field name, so we could no longer weight
the same field differently for e.g. case law and literature.

## Decision

Index fields get their German name, prefixed with the first letter of the
German name of their document kind:

| Prefix | Stands for                  | Document kind             | Example         |
| ------ | --------------------------- | ------------------------- | --------------- |
| `r_`   | **R**echtsprechung          | Case law                  | `r_dokumenttyp` |
| `n_`   | **N**ormen                  | Legislation               | `n_dokumenttyp` |
| `l_`   | **L**iteratur               | Literature                | `l_dokumenttyp` |
| `v_`   | **V**erwaltungsvorschriften | Administrative directives | `v_dokumenttyp` |

New fields follow this rule. Existing fields are renamed index by index, with a
reindex. The field names users type in the advanced search, such as `DATUM` or
`NORM`, remain aliases without a prefix. The advanced search only queries one
index at a time, so they cannot collide.

## Consequences

- Index, API and LDML use the same German terms, and fields cannot collide.
- User queries in the advanced search keep working.
- Each rename needs changes to the index template, models, mappers and queries,
  and a reindex.
