package guitarcoach.application

import guitarcoach.domain.Journal
import guitarcoach.infrastructure.outbound.JournalRepository
import jakarta.enterprise.context.ApplicationScoped
import jakarta.transaction.Transactional

@ApplicationScoped
class UpdateJournalAction(private val journalRepository: JournalRepository) {

    data class Params(val journal: Journal)

    @Transactional
    fun update(params: Params) {
        // An import that read the wrong folder must not wipe the dashboard.
        if (params.journal.sessions.isEmpty()) throw EmptyJournalException()
        journalRepository.update(params.journal)
    }
}
