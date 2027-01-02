# 0003 — Record progress in the app, as pieces and exercises

- **Status**: Proposed
- **Date**: 2027-01-02
- Replaces decisions 2, 3 and 5 of [ADR 0001](0001-dashboard-on-railway.md) and decision 5 of [ADR 0002](0002-github-sign-in.md).

## Context

Progress reaches the dashboard only through an import from the private journal, so every update needs a
file edit and a push. The student wants to record it in the app.

The current tables also do not fit how the student practises:

- **`songs` holds whole songs only.** What is being learned is often a part: the main riff, the minor
  section, the song with singing added. Today that hides in the free-text `note`.
- **`songs` mixes two things.** A classical study is not a song, and one song played on two guitars is two
  unrelated rows.
- **`chord_change_tests` holds one kind of drill.** A fingerpicking pattern would need its own table.

## Decision

1. **The app is where progress is recorded, and its database is the main record.** The import, its token
   and `pipeline/` go away, because an import replaces every row and would delete what was typed in.
2. **A piece is the unit of learning**: a small, complete bit of music that is worth playing by itself. A
   classical study, a solo, a riff, a strumming pattern from a song, or the whole song.
3. **A piece has one state**, which replaces today's `lane` and `state` columns:

   | State | Meaning |
   |---|---|
   | `queued` | Planned, not started |
   | `learning` | Being built, cannot be played from start to end yet |
   | `polishing` | Can be played from start to end, still rough |
   | `maintenance` | Solid, played now and then to keep it |
   | `parked` | Put aside for now |

4. **A song only groups pieces.** It has no state and no instrument. A classical piece has no song.
5. **Combining is a piece too.** The pieces of a song have an order, and that order is the plan:

   | # | Piece | State |
   |---|---|---|
   | 1 | Solo | polishing |
   | 2 | Strumming | learning |
   | 3 | Solo and strumming together | queued |
   | 4 | With singing | queued |

6. **An exercise is a drill with a result that can be measured**, repeated until it reaches a target. A
   chord change is one kind. Each attempt is a row in `exercise_results`.
7. **The line between the two**: music you would play for its own sake is a piece. Something you repeat to
   get better at other music is an exercise. So the picking pattern of one song is a piece, and a
   general picking pattern is an exercise.
8. **A practice session lists the pieces it covered**, so the page can show what has not been played for a while.
9. **A daily copy goes to the private repo.** A scheduled GitHub workflow there fetches everything as one
   JSON file, with a token that can only read, and commits it. The student pushes nothing.

## Database structure

```mermaid
erDiagram
    songs |o--o{ pieces : "groups"
    practice_sessions ||--o{ session_pieces : ""
    pieces ||--o{ session_pieces : "played in"
    exercises ||--o{ exercise_results : "measured by"

    songs {
        text title
        text artist
    }
    pieces {
        int song_id "empty for a classical piece"
        text title "Solo, Strumming, Whole song"
        text instrument
        text state "queued, learning, polishing, maintenance, parked"
        text note
        int position "order in the song or the list"
    }
    exercises {
        text name "A to D"
        text kind "chord_change, fingerpicking, ..."
        int target_clean "18"
        int target_attempts "20"
        int target_bpm "60"
    }
    exercise_results {
        date done_on
        text instrument
        int clean "empty if not counted"
        int attempts
        int bpm "empty = no metronome"
        text note
    }
    practice_sessions {
        date practised_on
        text instrument
        text mode
        text outcome
        text focus
    }
```

`students`, `courses`, `course_steps`, `step_progress`, `teacher_lessons` and `next_steps` do not change.

### New tables

```sql
CREATE TABLE songs (
    song_id    SERIAL PRIMARY KEY,
    student_id SMALLINT NOT NULL REFERENCES students (student_id),
    title      TEXT     NOT NULL,
    artist     TEXT,
    UNIQUE NULLS NOT DISTINCT (student_id, title, artist)
);

CREATE TABLE pieces (
    piece_id   SERIAL PRIMARY KEY,
    student_id SMALLINT NOT NULL REFERENCES students (student_id),
    song_id    INTEGER  REFERENCES songs (song_id),   -- NULL = a piece of its own, such as a classical study
    title      TEXT     NOT NULL,                     -- 'Solo', 'Strumming', 'Whole song'
    instrument TEXT     NOT NULL CHECK (instrument IN ('classical', 'electric', 'acoustic')),
    state      TEXT     NOT NULL
               CHECK (state IN ('queued', 'learning', 'polishing', 'maintenance', 'parked')),
    note       TEXT,
    position   SMALLINT NOT NULL,
    UNIQUE NULLS NOT DISTINCT (student_id, song_id, title, instrument)
);

CREATE TABLE session_pieces (
    session_id BIGINT  NOT NULL REFERENCES practice_sessions (session_id) ON DELETE CASCADE,
    piece_id   INTEGER NOT NULL REFERENCES pieces (piece_id) ON DELETE CASCADE,
    PRIMARY KEY (session_id, piece_id)
);

CREATE TABLE exercises (
    exercise_id     SERIAL PRIMARY KEY,
    student_id      SMALLINT NOT NULL REFERENCES students (student_id),
    name            TEXT     NOT NULL,                -- 'A to D'
    kind            TEXT     NOT NULL
                    CHECK (kind IN ('chord_change', 'fingerpicking', 'strumming', 'scale', 'other')),
    target_clean    SMALLINT,                         -- 18 of 20 at 60 BPM; NULL = no target
    target_attempts SMALLINT,
    target_bpm      SMALLINT,
    UNIQUE (student_id, kind, name),
    CHECK ((target_clean IS NULL) = (target_attempts IS NULL)),
    CHECK (0 <= target_clean AND target_clean <= target_attempts)
);

-- Every result is kept; the page shows the latest one against the target.
CREATE TABLE exercise_results (
    result_id   BIGSERIAL PRIMARY KEY,
    exercise_id INTEGER  NOT NULL REFERENCES exercises (exercise_id) ON DELETE CASCADE,
    done_on     DATE     NOT NULL,
    instrument  TEXT     CHECK (instrument IN ('classical', 'electric', 'acoustic')),  -- NULL = not written down
    clean       SMALLINT,                             -- NULL when only the tempo counts
    attempts    SMALLINT,
    bpm         SMALLINT,                             -- NULL = no metronome
    note        TEXT,
    CHECK ((clean IS NULL) = (attempts IS NULL)),
    CHECK (0 <= clean AND clean <= attempts)
);
```

`practice_sessions` loses `day_position` and its unique rule, so a second session on one day is just
another row. `source_path` becomes optional and stays only for the sessions that came from log files.

### What happens to the current rows

| Now | After |
|---|---|
| A classical row in `songs` | A piece without a song |
| Any other row in `songs` | A song, plus a piece called "Whole song" with the same note |
| State `active` | The lane becomes the state: `learning`, `polishing` or `maintenance` |
| State `next` or `queued` | `queued`, with `next` in first place |
| State `parked` | `parked`; if it was past learning, the note keeps how far it got |
| A row in `chord_change_tests` | An exercise of kind `chord_change` with the target 18 of 20 at 60 BPM, plus a result |
| A range such as 12–14 clean | 12, with the range kept in the note |

A parked "Whole song" whose note says "Main riff" is renamed by hand in the app afterwards. The migration
cannot read prose.

## Alternatives considered

- **Keep `songs` and add a `song_parts` table** — then classical studies stay songs, and a state has to live in
  two places.
- **One table for pieces and exercises** — they share only a name. A piece moves through states; an exercise
  collects numbers.
- **A table that links a combined piece to its parts** — the order inside the song already shows the path.
  It can be added when a combination has to be computed, not only shown.
- **Keep `lane` and `state` as two columns** — two words for one question, "where am I with this piece?". The
  cost of one column is that a parked piece no longer stores how far it got, except in its note.
- **A `kind` on pieces (solo, riff, strumming)** — the title says it, and nothing in the app would use it.
- **Keep the import next to the editing** — two sources, and the import would win by deleting.
- **Railway's own backups** — need the Pro plan.

## Consequences

- The coach in the private repo no longer updates the dashboard by writing logs. It can read the daily
  copy. Letting it write to the app is a later decision.
- The Markdown logs up to the switch stay as history in the private repo.
- A new kind of exercise needs a one-line migration.
- The same exercise on two guitars is one exercise with results on both.
- Pieces are not linked to course steps, although the classical course consists of pieces. That can
  be added later without changing these tables.

## Verification

The structure and the move of the current rows were tried on Postgres 16 with real data: no row was lost.
