package guitarcoach.domain

import java.time.LocalDate

enum class Instrument { CLASSICAL, ELECTRIC, ACOUSTIC }

enum class Outcome { ADVANCE, REPEAT, SIMPLIFY }

enum class StepState { CURRENT, DONE }

enum class Lane { LEARNING, POLISHING, MAINTENANCE }

enum class SongState { ACTIVE, NEXT, QUEUED, PARKED }

enum class Track { CLASSICAL, ELECTRIC, ACOUSTIC, THEORY }

data class PracticeSession(
    val practisedOn: LocalDate,
    val instrument: Instrument,
    val dayPosition: Int,
    val mode: String?,
    val outcome: Outcome?,
    val focus: String?,
    val sourcePath: String,
)

data class TeacherLesson(val taughtOn: LocalDate, val instrument: Instrument)

/** A step without a [state] has not been started. */
data class CourseStep(
    val course: String,
    val position: Int,
    val title: String,
    val state: StepState?,
    val doneOn: LocalDate?,
)

data class Song(
    val title: String,
    val instrument: Instrument,
    val lane: Lane,
    val state: SongState,
    val note: String?,
)

/** The notes give ranges, such as 14-15 clean of 20. No [bpm] means no metronome. */
data class ChordChangeTest(
    val chordChange: String,
    val testedOn: LocalDate,
    val cleanMin: Int,
    val cleanMax: Int,
    val attempts: Int,
    val bpm: Int?,
    val verdict: String?,
)

data class NextStep(val track: Track, val note: String)

/** Everything the private journal says about one student. */
data class Journal(
    val sessions: List<PracticeSession>,
    val lessons: List<TeacherLesson>,
    val courseSteps: List<CourseStep>,
    val songs: List<Song>,
    val chordChangeTests: List<ChordChangeTest>,
    val nextSteps: List<NextStep>,
) {
    fun practiceSummary(today: LocalDate): PracticeSummary? {
        val lastPractisedOn = sessions.maxOfOrNull { it.practisedOn } ?: return null
        return PracticeSummary(
            sessions = sessions.size,
            practiceDays = sessions.distinctBy { it.practisedOn }.size,
            // One lesson can cover two instruments.
            lessons = lessons.distinctBy { it.taughtOn }.size,
            lastPractisedOn = lastPractisedOn,
            daysSinceLastPractice = (today.toEpochDay() - lastPractisedOn.toEpochDay()).toInt(),
        )
    }

    fun latestChordChangeTests(): List<ChordChangeTest> =
        chordChangeTests.groupBy { it.chordChange }.values.map { tests -> tests.maxBy { it.testedOn } }
}

data class PracticeSummary(
    val sessions: Int,
    val practiceDays: Int,
    val lessons: Int,
    val lastPractisedOn: LocalDate,
    val daysSinceLastPractice: Int,
)
