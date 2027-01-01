package guitarcoach.domain

import org.junit.jupiter.api.Test
import java.time.LocalDate
import kotlin.test.assertEquals
import kotlin.test.assertNull

class JournalTest {

    @Test
    fun `practiceSummary counts two sessions on one day as one day and a two-instrument lesson once`() {
        // when
        val summary = TestJournal.JOURNAL.practiceSummary(today = LocalDate.of(2026, 12, 2))

        // then
        assertEquals(PracticeSummary(3, 2, 1, LocalDate.of(2026, 11, 20), 12), summary)
    }

    @Test
    fun `practiceSummary is missing when there are no sessions`() {
        // when
        val summary = TestJournal.JOURNAL.copy(sessions = emptyList()).practiceSummary(LocalDate.of(2026, 12, 2))

        // then
        assertNull(summary)
    }

    @Test
    fun `latestChordChangeTests keeps the newest test of each change`() {
        // when
        val tests = TestJournal.JOURNAL.latestChordChangeTests()

        // then
        assertEquals(listOf(12), tests.map { it.cleanMin })
    }
}
