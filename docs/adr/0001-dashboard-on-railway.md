# 0001 — Serve the practice dashboard from one Railway app, fed by the private journal

- **Status**: Accepted; decision 4 replaced by [ADR 0002](0002-github-sign-in.md)
- **Date**: 2027-01-01

## Context

The practice journal is a set of Markdown logs in a private repo, written by the coach after each
session. The dashboard needs a database, a web address and a login, because the data is personal and
this repo is public. Multisport already runs on Railway with the same needs.

## Decision

1. **Same setup as multisport**: Kotlin + Quarkus + jOOQ + Flyway, a React page in the same Docker
   image, Railway Postgres in its own project.
2. **The journal stays the source of truth.** The import sends the whole journal to `PUT /api/journal`
   and the app replaces all rows in one transaction. The database can be rebuilt at any time.
3. **The import goes through the API**, not straight into Postgres, so the database needs no public
   address and the rules are checked in one place.
4. **One password, one signed cookie** for everything under `/api`, as in multisport. A new password
   ends every session. Use 20 or more random characters: nothing limits wrong guesses.
5. **Songs, course steps, chord tests and next steps come from small CSV files** in the journal. In
   the notes they are prose, and reading prose would break silently.

## Alternatives considered

- **Supabase** (the earlier proposal) — ready-made accounts, but a second platform, and one student
  needs no accounts.
- **A Node backend** — lighter, but a second stack to maintain.
- **The app as the place to write practice** — the coach already writes the logs; two sources would drift.

## Consequences

- The coach must update the CSV files with the notes, or the dashboard shows old songs and steps.
- Every personal table has a `student_id`, but the app serves one student. A second one needs
  accounts, and course outlines that an import does not replace.
- Block ratings are not stored. The accuracy scale in the logs changed direction on 2026-07-25, so they
  need converting first.

## Verification

Tests cover the login, the import with its rollback, and the page. The packaged app was run against
Postgres 16: a real journal imported twice gave the same counts, and the page was checked at 1280 px and 390 px.
