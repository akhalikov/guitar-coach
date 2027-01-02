package guitarcoach.application

import guitarcoach.domain.ChordChangeTest
import guitarcoach.domain.CourseStep
import guitarcoach.domain.NextStep
import guitarcoach.domain.PracticeSession
import guitarcoach.domain.PracticeSummary
import guitarcoach.domain.Song
import guitarcoach.domain.TeacherLesson
import guitarcoach.infrastructure.outbound.Course
import guitarcoach.infrastructure.outbound.JournalRepository
import jakarta.enterprise.context.ApplicationScoped
import java.time.Clock
import java.time.LocalDate

data class Dashboard(
    val today: LocalDate,
    val summary: PracticeSummary?,
    val sessions: List<PracticeSession>,
    val lessons: List<TeacherLesson>,
    val courses: List<CourseProgress>,
    val songs: List<Song>,
    val chordChangeTests: List<ChordChangeTest>,
    val nextSteps: List<NextStep>,
)

data class CourseProgress(val course: Course, val steps: List<CourseStep>)

@ApplicationScoped
class DashboardQuery(private val journalRepository: JournalRepository, private val clock: Clock) {

    fun get(): Dashboard {
        val today = LocalDate.now(clock)
        val journal = journalRepository.getJournal()
        val courseKeyToSteps = journal.courseSteps.groupBy { it.course }
        return Dashboard(
            today = today,
            summary = journal.practiceSummary(today),
            sessions = journal.sessions,
            lessons = journal.lessons,
            courses = journalRepository.getCourses().map { CourseProgress(it, courseKeyToSteps[it.key].orEmpty()) },
            songs = journal.songs,
            chordChangeTests = journal.latestChordChangeTests(),
            nextSteps = journal.nextSteps,
        )
    }
}
