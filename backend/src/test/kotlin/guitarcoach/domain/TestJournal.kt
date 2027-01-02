package guitarcoach.domain

import java.time.LocalDate

// Invented data: nothing here comes from a real journal.
object TestJournal {
    val JOURNAL = Journal(
        sessions = listOf(
            PracticeSession(LocalDate.of(2026, 11, 3), Instrument.ACOUSTIC, 1, "full", Outcome.ADVANCE, "g-chord", "logs/a.md"),
            PracticeSession(LocalDate.of(2026, 11, 3), Instrument.ACOUSTIC, 2, null, null, null, "logs/a-2.md"),
            PracticeSession(LocalDate.of(2026, 11, 20), Instrument.CLASSICAL, 1, "full", Outcome.REPEAT, "study-1", "logs/c.md"),
        ),
        lessons = listOf(
            TeacherLesson(LocalDate.of(2026, 11, 7), Instrument.ACOUSTIC),
            TeacherLesson(LocalDate.of(2026, 11, 7), Instrument.ELECTRIC),
        ),
        courseSteps = listOf(
            CourseStep("justin", 1, "First", StepState.DONE, LocalDate.of(2026, 11, 3)),
            CourseStep("justin", 2, "Second", StepState.CURRENT, null),
            CourseStep("justin", 3, "Third", null, null),
        ),
        songs = listOf(
            Song("Zebra Song", Instrument.ACOUSTIC, Lane.LEARNING, SongState.ACTIVE, "Chorus next"),
            Song("Apple Song", Instrument.ELECTRIC, Lane.MAINTENANCE, SongState.PARKED, null),
        ),
        chordChangeTests = listOf(
            ChordChangeTest("G to C", LocalDate.of(2026, 11, 3), 8, 9, 20, null, null),
            ChordChangeTest("G to C", LocalDate.of(2026, 11, 10), 12, 13, 20, 60, "Better"),
        ),
        nextSteps = listOf(NextStep(Track.ACOUSTIC, "Learn the chorus.")),
    )
}
