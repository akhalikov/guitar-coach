package guitarcoach.infrastructure.outbound

import guitarcoach.domain.ChordChangeTest
import guitarcoach.domain.CourseStep
import guitarcoach.domain.Instrument
import guitarcoach.domain.Journal
import guitarcoach.domain.Lane
import guitarcoach.domain.NextStep
import guitarcoach.domain.Outcome
import guitarcoach.domain.PracticeSession
import guitarcoach.domain.Song
import guitarcoach.domain.SongState
import guitarcoach.domain.StepState
import guitarcoach.domain.TeacherLesson
import guitarcoach.domain.Track
import guitarcoach.jooq.tables.references.CHORD_CHANGE_TESTS
import guitarcoach.jooq.tables.references.COURSES
import guitarcoach.jooq.tables.references.COURSE_STEPS
import guitarcoach.jooq.tables.references.NEXT_STEPS
import guitarcoach.jooq.tables.references.PRACTICE_SESSIONS
import guitarcoach.jooq.tables.references.SONGS
import guitarcoach.jooq.tables.references.STEP_PROGRESS
import guitarcoach.jooq.tables.references.STUDENTS
import guitarcoach.jooq.tables.references.TEACHER_LESSONS
import jakarta.enterprise.context.ApplicationScoped
import org.jooq.DSLContext

data class Course(val key: String, val name: String, val stepWord: String)

@ApplicationScoped
class JournalRepository(private val dsl: DSLContext) {

    fun getCourses(): List<Course> = dsl.selectFrom(COURSES).orderBy(COURSES.POSITION)
        .fetch { Course(key = it.courseKey!!, name = it.name!!, stepWord = it.stepWord!!) }

    fun getJournal(): Journal {
        val studentId = getStudentId()
        return Journal(
            sessions = getSessions(studentId),
            lessons = getLessons(studentId),
            courseSteps = getCourseSteps(studentId),
            songs = getSongs(studentId),
            chordChangeTests = getChordChangeTests(studentId),
            nextSteps = getNextSteps(studentId),
        )
    }

    fun update(journal: Journal) {
        val studentId = getStudentId()
        // The row lock makes two imports that arrive together run one after the other.
        dsl.selectFrom(STUDENTS).where(STUDENTS.STUDENT_ID.eq(studentId)).forUpdate().fetch()
        delete(studentId)
        journal.sessions.forEach { create(studentId, it) }
        journal.lessons.forEach { create(studentId, it) }
        journal.courseSteps.forEach { create(studentId, it) }
        journal.songs.forEachIndexed { index, song -> create(studentId, song, position = index + 1) }
        journal.chordChangeTests.forEach { create(studentId, it) }
        journal.nextSteps.forEach { create(studentId, it) }
    }

    private fun getStudentId(): Short =
        dsl.select(STUDENTS.STUDENT_ID).from(STUDENTS).orderBy(STUDENTS.STUDENT_ID).limit(1).fetchOne()?.value1()
            ?: error("The students table is empty.")

    private fun getSessions(studentId: Short) = dsl.selectFrom(PRACTICE_SESSIONS)
        .where(PRACTICE_SESSIONS.STUDENT_ID.eq(studentId))
        .orderBy(PRACTICE_SESSIONS.PRACTISED_ON, PRACTICE_SESSIONS.INSTRUMENT, PRACTICE_SESSIONS.DAY_POSITION)
        .fetch {
            PracticeSession(
                practisedOn = it.practisedOn!!,
                instrument = Instrument.valueOf(it.instrument!!.uppercase()),
                dayPosition = it.dayPosition!!.toInt(),
                mode = it.mode,
                outcome = it.outcome?.let { outcome -> Outcome.valueOf(outcome.uppercase()) },
                focus = it.focus,
                sourcePath = it.sourcePath!!,
            )
        }

    private fun getLessons(studentId: Short) = dsl.selectFrom(TEACHER_LESSONS)
        .where(TEACHER_LESSONS.STUDENT_ID.eq(studentId))
        .orderBy(TEACHER_LESSONS.TAUGHT_ON, TEACHER_LESSONS.INSTRUMENT)
        .fetch { TeacherLesson(it.taughtOn!!, Instrument.valueOf(it.instrument!!.uppercase())) }

    private fun getCourseSteps(studentId: Short) =
        dsl.select(
            COURSE_STEPS.COURSE_KEY,
            COURSE_STEPS.POSITION,
            COURSE_STEPS.TITLE,
            STEP_PROGRESS.STATE,
            STEP_PROGRESS.DONE_ON,
        )
            .from(COURSE_STEPS)
            .leftJoin(STEP_PROGRESS).on(
                STEP_PROGRESS.COURSE_KEY.eq(COURSE_STEPS.COURSE_KEY),
                STEP_PROGRESS.POSITION.eq(COURSE_STEPS.POSITION),
                STEP_PROGRESS.STUDENT_ID.eq(studentId),
            )
            .orderBy(COURSE_STEPS.COURSE_KEY, COURSE_STEPS.POSITION)
            .fetch {
                CourseStep(
                    course = it[COURSE_STEPS.COURSE_KEY]!!,
                    position = it[COURSE_STEPS.POSITION]!!.toInt(),
                    title = it[COURSE_STEPS.TITLE]!!,
                    state = it[STEP_PROGRESS.STATE]?.let { state -> StepState.valueOf(state.uppercase()) },
                    doneOn = it[STEP_PROGRESS.DONE_ON],
                )
            }

    private fun getSongs(studentId: Short) = dsl.selectFrom(SONGS)
        .where(SONGS.STUDENT_ID.eq(studentId))
        .orderBy(SONGS.POSITION)
        .fetch {
            Song(
                title = it.title!!,
                instrument = Instrument.valueOf(it.instrument!!.uppercase()),
                lane = Lane.valueOf(it.lane!!.uppercase()),
                state = SongState.valueOf(it.state!!.uppercase()),
                note = it.note,
            )
        }

    private fun getChordChangeTests(studentId: Short) = dsl.selectFrom(CHORD_CHANGE_TESTS)
        .where(CHORD_CHANGE_TESTS.STUDENT_ID.eq(studentId))
        .orderBy(CHORD_CHANGE_TESTS.TESTED_ON, CHORD_CHANGE_TESTS.CHORD_CHANGE)
        .fetch {
            ChordChangeTest(
                chordChange = it.chordChange!!,
                testedOn = it.testedOn!!,
                cleanMin = it.cleanMin!!.toInt(),
                cleanMax = it.cleanMax!!.toInt(),
                attempts = it.attempts!!.toInt(),
                bpm = it.bpm?.toInt(),
                verdict = it.verdict,
            )
        }

    private fun getNextSteps(studentId: Short) = dsl.selectFrom(NEXT_STEPS)
        .where(NEXT_STEPS.STUDENT_ID.eq(studentId))
        .fetch { NextStep(Track.valueOf(it.track!!.uppercase()), it.note!!) }
        .sortedBy { it.track }

    private fun delete(studentId: Short) {
        dsl.deleteFrom(PRACTICE_SESSIONS).where(PRACTICE_SESSIONS.STUDENT_ID.eq(studentId)).execute()
        dsl.deleteFrom(TEACHER_LESSONS).where(TEACHER_LESSONS.STUDENT_ID.eq(studentId)).execute()
        dsl.deleteFrom(STEP_PROGRESS).where(STEP_PROGRESS.STUDENT_ID.eq(studentId)).execute()
        // The outlines are shared, but with one student they come whole with every journal.
        dsl.deleteFrom(COURSE_STEPS).execute()
        dsl.deleteFrom(SONGS).where(SONGS.STUDENT_ID.eq(studentId)).execute()
        dsl.deleteFrom(CHORD_CHANGE_TESTS).where(CHORD_CHANGE_TESTS.STUDENT_ID.eq(studentId)).execute()
        dsl.deleteFrom(NEXT_STEPS).where(NEXT_STEPS.STUDENT_ID.eq(studentId)).execute()
    }

    private fun create(studentId: Short, session: PracticeSession) {
        dsl.insertInto(PRACTICE_SESSIONS)
            .set(PRACTICE_SESSIONS.STUDENT_ID, studentId)
            .set(PRACTICE_SESSIONS.PRACTISED_ON, session.practisedOn)
            .set(PRACTICE_SESSIONS.INSTRUMENT, session.instrument.name.lowercase())
            .set(PRACTICE_SESSIONS.DAY_POSITION, session.dayPosition.toShort())
            .set(PRACTICE_SESSIONS.MODE, session.mode)
            .set(PRACTICE_SESSIONS.OUTCOME, session.outcome?.name?.lowercase())
            .set(PRACTICE_SESSIONS.FOCUS, session.focus)
            .set(PRACTICE_SESSIONS.SOURCE_PATH, session.sourcePath)
            .execute()
    }

    private fun create(studentId: Short, lesson: TeacherLesson) {
        dsl.insertInto(TEACHER_LESSONS)
            .set(TEACHER_LESSONS.STUDENT_ID, studentId)
            .set(TEACHER_LESSONS.TAUGHT_ON, lesson.taughtOn)
            .set(TEACHER_LESSONS.INSTRUMENT, lesson.instrument.name.lowercase())
            .execute()
    }

    private fun create(studentId: Short, step: CourseStep) {
        dsl.insertInto(COURSE_STEPS)
            .set(COURSE_STEPS.COURSE_KEY, step.course)
            .set(COURSE_STEPS.POSITION, step.position.toShort())
            .set(COURSE_STEPS.TITLE, step.title)
            .execute()
        if (step.state == null) return
        dsl.insertInto(STEP_PROGRESS)
            .set(STEP_PROGRESS.STUDENT_ID, studentId)
            .set(STEP_PROGRESS.COURSE_KEY, step.course)
            .set(STEP_PROGRESS.POSITION, step.position.toShort())
            .set(STEP_PROGRESS.STATE, step.state.name.lowercase())
            .set(STEP_PROGRESS.DONE_ON, step.doneOn)
            .execute()
    }

    private fun create(studentId: Short, song: Song, position: Int) {
        dsl.insertInto(SONGS)
            .set(SONGS.STUDENT_ID, studentId)
            .set(SONGS.TITLE, song.title)
            .set(SONGS.INSTRUMENT, song.instrument.name.lowercase())
            .set(SONGS.LANE, song.lane.name.lowercase())
            .set(SONGS.STATE, song.state.name.lowercase())
            .set(SONGS.NOTE, song.note)
            .set(SONGS.POSITION, position.toShort())
            .execute()
    }

    private fun create(studentId: Short, test: ChordChangeTest) {
        dsl.insertInto(CHORD_CHANGE_TESTS)
            .set(CHORD_CHANGE_TESTS.STUDENT_ID, studentId)
            .set(CHORD_CHANGE_TESTS.CHORD_CHANGE, test.chordChange)
            .set(CHORD_CHANGE_TESTS.TESTED_ON, test.testedOn)
            .set(CHORD_CHANGE_TESTS.CLEAN_MIN, test.cleanMin.toShort())
            .set(CHORD_CHANGE_TESTS.CLEAN_MAX, test.cleanMax.toShort())
            .set(CHORD_CHANGE_TESTS.ATTEMPTS, test.attempts.toShort())
            .set(CHORD_CHANGE_TESTS.BPM, test.bpm?.toShort())
            .set(CHORD_CHANGE_TESTS.VERDICT, test.verdict)
            .execute()
    }

    private fun create(studentId: Short, nextStep: NextStep) {
        dsl.insertInto(NEXT_STEPS)
            .set(NEXT_STEPS.STUDENT_ID, studentId)
            .set(NEXT_STEPS.TRACK, nextStep.track.name.lowercase())
            .set(NEXT_STEPS.NOTE, nextStep.note)
            .execute()
    }
}
