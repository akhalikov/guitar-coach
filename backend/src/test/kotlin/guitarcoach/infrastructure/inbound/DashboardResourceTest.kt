package guitarcoach.infrastructure.inbound

import guitarcoach.application.UpdateJournalAction
import guitarcoach.domain.TestJournal
import io.quarkus.test.junit.QuarkusTest
import jakarta.inject.Inject
import org.junit.jupiter.api.Test
import kotlin.test.assertEquals

@QuarkusTest
class DashboardResourceTest {

    @Inject
    lateinit var updateJournalAction: UpdateJournalAction

    @Inject
    lateinit var testSession: TestSession

    @Test
    fun `get returns everything the page shows`() {
        // given
        updateJournalAction.update(UpdateJournalAction.Params(TestJournal.JOURNAL))

        // when
        val response = testSession.given().get("/api/dashboard")

        // then
        assertEquals(200, response.statusCode)
        val json = response.jsonPath()
        assertEquals("2026-12-02", json.getString("today"))
        assertEquals("2026-11-20", json.getString("summary.lastPractisedOn"))
        assertEquals(12, json.getInt("summary.daysSinceLastPractice"))
        assertEquals(listOf("werner", "justin", "theory"), json.getList<String>("courses.course.key"))
        assertEquals(listOf("DONE", "CURRENT", null), json.getList<String?>("courses[1].steps.state"))
        assertEquals(listOf("Zebra Song", "Apple Song"), json.getList<String>("songs.title"))
        assertEquals(listOf(12), json.getList<Int>("chordChangeTests.cleanMin"))
        assertEquals("ACOUSTIC", json.getString("nextSteps[0].track"))
    }
}
