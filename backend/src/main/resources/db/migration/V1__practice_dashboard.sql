-- V1: everything the guitar dashboard shows.
-- The Markdown and CSV files in the private journal stay the source of truth. An import
-- replaces the student's rows in one transaction, so any table can be rebuilt at any time.

CREATE TABLE students (
    student_id SMALLSERIAL PRIMARY KEY,
    created_at TIMESTAMPTZ NOT NULL DEFAULT now()
);
-- The app has one password and one student. A second one needs accounts first.
INSERT INTO students DEFAULT VALUES;

-- One row per daily log file. Two sessions on one day are two rows.
CREATE TABLE practice_sessions (
    session_id   BIGSERIAL PRIMARY KEY,
    student_id   SMALLINT NOT NULL REFERENCES students (student_id),
    practised_on DATE     NOT NULL,
    instrument   TEXT     NOT NULL CHECK (instrument IN ('classical', 'electric', 'acoustic')),
    day_position SMALLINT NOT NULL DEFAULT 1 CHECK (day_position >= 1),  -- 2 for MM-DD-2.md
    mode         TEXT,                                                   -- #mode/ tag
    outcome      TEXT CHECK (outcome IN ('advance', 'repeat', 'simplify')),  -- #status/ tag
    focus        TEXT,                                                   -- #lesson/ tag
    source_path  TEXT     NOT NULL,                                      -- the log file it came from
    UNIQUE (student_id, practised_on, instrument, day_position)
);

-- One lesson that covers two instruments is two rows; count distinct dates for lessons.
CREATE TABLE teacher_lessons (
    student_id SMALLINT NOT NULL REFERENCES students (student_id),
    taught_on  DATE     NOT NULL,
    instrument TEXT     NOT NULL CHECK (instrument IN ('classical', 'electric', 'acoustic')),
    PRIMARY KEY (student_id, taught_on, instrument)
);

-- Course outlines, shared by all students: Werner, JustinGuitar, Stine.
CREATE TABLE courses (
    course_key TEXT PRIMARY KEY,   -- 'werner', 'justin', 'theory'
    name       TEXT NOT NULL,
    step_word  TEXT NOT NULL,      -- 'phase', 'module', 'topic'
    position   SMALLINT NOT NULL UNIQUE
);
INSERT INTO courses (course_key, name, step_word, position) VALUES
    ('werner', 'Werner Vol. 1, Part 1',     'phase',  1),
    ('justin', 'JustinGuitar Grades 1–3',   'module', 2),
    ('theory', 'Steve Stine, Module 1',     'topic',  3);

CREATE TABLE course_steps (
    course_key TEXT     NOT NULL REFERENCES courses (course_key),
    position   SMALLINT NOT NULL,
    title      TEXT     NOT NULL,
    PRIMARY KEY (course_key, position)
);

-- A step with no row here has not been started.
CREATE TABLE step_progress (
    student_id SMALLINT NOT NULL REFERENCES students (student_id),
    course_key TEXT     NOT NULL,
    position   SMALLINT NOT NULL,
    state      TEXT     NOT NULL CHECK (state IN ('current', 'done')),
    done_on    DATE,               -- NULL when done but the date was never written down
    PRIMARY KEY (student_id, course_key, position),
    FOREIGN KEY (course_key, position) REFERENCES course_steps (course_key, position),
    CHECK (state = 'done' OR done_on IS NULL)
);
CREATE UNIQUE INDEX one_current_step_per_course
    ON step_progress (student_id, course_key) WHERE state = 'current';

CREATE TABLE songs (
    song_id    SERIAL PRIMARY KEY,
    student_id SMALLINT NOT NULL REFERENCES students (student_id),
    title      TEXT     NOT NULL,
    instrument TEXT     NOT NULL CHECK (instrument IN ('classical', 'electric', 'acoustic')),
    lane       TEXT     NOT NULL CHECK (lane IN ('learning', 'polishing', 'maintenance')),
    state      TEXT     NOT NULL DEFAULT 'active'
               CHECK (state IN ('active', 'next', 'queued', 'parked')),
    note       TEXT,
    position   SMALLINT NOT NULL,  -- order inside the lane
    UNIQUE (student_id, title, instrument)
);

-- Every test is kept; the dashboard shows the latest per change.
CREATE TABLE chord_change_tests (
    student_id   SMALLINT NOT NULL REFERENCES students (student_id),
    chord_change TEXT     NOT NULL,           -- 'A to D'
    tested_on    DATE     NOT NULL,
    clean_min    SMALLINT NOT NULL,           -- notes give ranges, such as 14-15 of 20
    clean_max    SMALLINT NOT NULL,
    attempts     SMALLINT NOT NULL DEFAULT 20,
    bpm          SMALLINT,                    -- NULL = no metronome
    verdict      TEXT,
    PRIMARY KEY (student_id, chord_change, tested_on),
    CHECK (0 <= clean_min AND clean_min <= clean_max AND clean_max <= attempts)
);

-- "Where to pick up": one current note per track.
CREATE TABLE next_steps (
    student_id SMALLINT NOT NULL REFERENCES students (student_id),
    track      TEXT     NOT NULL CHECK (track IN ('classical', 'electric', 'acoustic', 'theory')),
    note       TEXT     NOT NULL,
    PRIMARY KEY (student_id, track)
);
