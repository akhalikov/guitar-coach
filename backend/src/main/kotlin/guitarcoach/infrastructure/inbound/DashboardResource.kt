package guitarcoach.infrastructure.inbound

import guitarcoach.application.Dashboard
import guitarcoach.application.DashboardQuery
import jakarta.ws.rs.GET
import jakarta.ws.rs.Path
import jakarta.ws.rs.Produces
import jakarta.ws.rs.core.MediaType

@Path("/api/dashboard")
@Produces(MediaType.APPLICATION_JSON)
class DashboardResource(private val dashboardQuery: DashboardQuery) {

    @GET
    fun get(): Dashboard = dashboardQuery.get()
}
