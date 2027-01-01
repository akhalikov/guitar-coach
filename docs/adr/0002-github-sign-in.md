# 0002 — Sign in with GitHub instead of a password

- **Status**: Accepted
- **Date**: 2027-01-01

## Context

The dashboard had one shared password ([ADR 0001](0001-dashboard-on-railway.md)), which the journal
import used as well. The student already has a GitHub account, with its own two-factor login.

## Decision

1. **GitHub OAuth, one allowed account.** The app compares the GitHub user id with `GITHUB_USER_ID`. The
   id, not the login, because a login can be renamed and then taken by someone else.
2. **No scope.** The app only asks who the user is. It uses the access token once and does not store it.
3. **State and PKCE**, kept for 10 minutes in a cookie, so that only the browser that started a sign-in
   can finish it.
4. **The signed session cookie stays**: 30 days. The OAuth client secret signs it, so a new
   secret ends every session.
5. **The import has its own token.** `IMPORT_TOKEN` opens `PUT /api/journal` and nothing else, and a
   browser session cannot write the journal.

## Alternatives considered

- **`quarkus-oidc`** — has a GitHub preset, but replaces the session and the filter to serve one user.
- **A GitHub App** — GitHub's suggestion for new integrations, for its fine-grained access to
  repositories. This app needs none.
- **Keeping the password as a second way in** — then the password would still decide how safe the page is.

## Consequences

- No sign-in while GitHub is down. Open sessions keep working.
- Removing access at GitHub does not end an open session; a new client secret does.
- Local development needs its own OAuth app: the app names no `redirect_uri`, so GitHub always uses the
  first callback URL.
