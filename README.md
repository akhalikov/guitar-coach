# guitar-coach

A private practice dashboard for one guitar student: where each course stands, which songs are in
which lane, when practice and lessons happened, and where to pick up next.

```
private journal (Markdown + CSV) ──▶ pipeline/ (Python) ──▶ backend/ (Kotlin + Quarkus) ──▶ Postgres
                                                                 └── serves web/ (React)
```

| Folder | What |
|---|---|
| `backend/` | Kotlin + Quarkus + jOOQ + Flyway: the login, `GET /api/dashboard`, `PUT /api/journal` |
| `web/` | The dashboard, React + Vite + TypeScript, hand-drawn SVG |
| `pipeline/` | Reads the journal folder and sends it to the app |
| `docs/adr/` | Why it is built this way |

One Docker image serves the page and the API from one address, on Railway
([ADR 0001](docs/adr/0001-dashboard-on-railway.md)).

## Run it locally

Needs JDK 21, Node 22 and Docker.

```bash
cd backend && ./gradlew quarkusDev     # API on :8080; starts its own Postgres; needs APP_PASSWORD in backend/.env
cd web && npm install && npm run dev   # page on :5173, proxies /api to :8080
GUITAR_COACH_URL=http://localhost:8080 APP_PASSWORD=... python3 pipeline/import_journal.py <journal-dir>
```

Tests: `./gradlew test` in `backend/`, `npm test` in `web/`, `pytest` in `pipeline/`.

## Journal files

The import reads `logs/<instrument>/<year>/MM-DD[-N].md` (the `#lesson/`, `#mode/` and `#status/` tags),
`lessons.txt`, and four CSV files in `data/`:

| File | Columns |
|---|---|
| `course_steps.csv` | `course` (`werner`, `justin`, `theory`), `position`, `title`, `state` (`done`, `current` or empty), `done_on` |
| `songs.csv` | `lane`, `title`, `instrument`, `state` (`active`, `next`, `queued`, `parked`), `note` |
| `chord_changes.csv` | `change`, `tested_on`, `clean_min`, `clean_max`, `attempts`, `bpm`, `verdict` |
| `next_steps.csv` | `track` (an instrument or `theory`), `note` |

## Personal data

This repo is public and holds none. Tests use invented data. The journal lives in a private repo.

## Licence

[MIT](LICENSE)
