package guitarcoach.application

import guitarcoach.domain.TestJournal
import guitarcoach.infrastructure.outbound.JournalRepository
import org.junit.jupiter.api.Test
import org.mockito.Mockito.mock
import org.mockito.Mockito.verifyNoInteractions
import kotlin.test.assertFailsWith

class UpdateJournalActionTest {
    private val journalRepository = mock(JournalRepository::class.java)
    private val action = UpdateJournalAction(journalRepository)

    @Test
    fun `update refuses a journal without sessions and writes nothing`() {
        // given
        val emptyJournal = TestJournal.JOURNAL.copy(sessions = emptyList())

        // when
        assertFailsWith<EmptyJournalException> { action.update(UpdateJournalAction.Params(emptyJournal)) }

        // then
        verifyNoInteractions(journalRepository)
    }
}
