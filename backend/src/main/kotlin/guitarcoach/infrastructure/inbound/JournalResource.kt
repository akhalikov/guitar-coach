package guitarcoach.infrastructure.inbound

import guitarcoach.application.UpdateJournalAction
import guitarcoach.domain.Journal
import jakarta.ws.rs.Consumes
import jakarta.ws.rs.PUT
import jakarta.ws.rs.Path
import jakarta.ws.rs.Produces
import jakarta.ws.rs.core.MediaType

@Path(JournalResource.PATH)
@Consumes(MediaType.APPLICATION_JSON)
@Produces(MediaType.APPLICATION_JSON)
class JournalResource(private val updateJournalAction: UpdateJournalAction) {

    @PUT
    fun update(journal: Journal) = updateJournalAction.update(UpdateJournalAction.Params(journal))

    companion object {
        const val PATH = "/api/journal"
    }
}
