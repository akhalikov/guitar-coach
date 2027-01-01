package guitarcoach.infrastructure.inbound

import guitarcoach.application.UpdateJournalAction
import guitarcoach.domain.StepState
import guitarcoach.domain.TestJournal
import guitarcoach.infrastructure.outbound.JournalRepository
import io.quarkus.test.junit.QuarkusTest
import io.restassured.http.ContentType
import jakarta.inject.Inject
import org.junit.jupiter.api.Test
import kotlin.test.assertContains
import kotlin.test.assertEquals

@QuarkusTest
class JournalResourceTest {

    @Inject
    lateinit var updateJournalAction: UpdateJournalAction

    @Inject
    lateinit var journalRepository: JournalRepository

    @Inject
    lateinit var testSession: TestSession

    @Test
    fun `update replaces the stored journal`() {
        // given
        updateJournalAction.update(UpdateJournalAction.Params(TestJournal.JOURNAL))
        val body = """
            {
              "sessions": [{"practisedOn": "2026-12-01", "instrument": "electric", "dayPosition": 1,
                            "mode": "full", "outcome": "repeat", "focus": "riff", "sourcePath": "logs/e.md"}],
              "lessons": [], "courseSteps": [], "chordChangeTests": [], "nextSteps": [],
              "songs": [{"title": "New Song", "instrument": "electric", "lane": "polishing", "state": "next", "note": null}]
            }
        """

        // when
        val response = testSession.givenImport().contentType(ContentType.JSON).body(body).put("/api/journal")

        // then
        assertEquals(204, response.statusCode)
        val journal = journalRepository.getJournal()
        assertEquals(listOf("logs/e.md"), journal.sessions.map { it.sourcePath })
        assertEquals(listOf("New Song"), journal.songs.map { it.title })
        assertEquals(emptyList(), journal.courseSteps)
    }

    // An integration test for an error case, because only the real database can show the rollback.
    @Test
    fun `update keeps the old journal when a row breaks a rule`() {
        // given
        updateJournalAction.update(UpdateJournalAction.Params(TestJournal.JOURNAL))
        val twoCurrentSteps = TestJournal.JOURNAL.copy(
            songs = emptyList(),
            courseSteps = TestJournal.JOURNAL.courseSteps.map { it.copy(state = StepState.CURRENT, doneOn = null) },
        )

        // when
        val response = testSession.givenImport().contentType(ContentType.JSON).body(twoCurrentSteps).put("/api/journal")

        // then
        assertEquals(400, response.statusCode)
        assertContains(response.jsonPath().getString("message"), "one_current_step_per_course")
        assertEquals(TestJournal.JOURNAL.songs, journalRepository.getJournal().songs)
    }

    // An integration test, because Quarkus has its own mapper for this error and ours must win.
    @Test
    fun `update names the row with an unknown value`() {
        // given
        val body = """{"sessions": [], "lessons": [{"taughtOn": "2026-12-01", "instrument": "banjo"}]}"""

        // when
        val response = testSession.givenImport().contentType(ContentType.JSON).body(body).put("/api/journal")

        // then
        assertEquals(400, response.statusCode)
        assertContains(response.jsonPath().getString("message"), "lessons.row 1.instrument")
    }
}
