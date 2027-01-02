package guitarcoach.infrastructure.inbound

import jakarta.ws.rs.container.ContainerRequestContext
import jakarta.ws.rs.core.HttpHeaders
import jakarta.ws.rs.core.MediaType
import jakarta.ws.rs.core.Response.Status
import org.jboss.resteasy.reactive.RestResponse
import org.jboss.resteasy.reactive.server.ServerRequestFilter

class SessionFilter(
    private val sessionCookie: SessionCookie,
    private val importToken: ImportToken,
) {

    @ServerRequestFilter(preMatching = true)
    fun filter(requestContext: ContainerRequestContext): RestResponse<ErrorResponse>? {
        if (isAllowed(requestContext)) return null
        return RestResponse.ResponseBuilder.create(Status.UNAUTHORIZED, ErrorResponse("Not logged in."))
            .type(MediaType.APPLICATION_JSON_TYPE)
            .build()
    }

    // Every path under /api needs a session unless it is listed here, so a new resource is protected by default.
    private fun isAllowed(requestContext: ContainerRequestContext): Boolean {
        val path = requestContext.uriInfo.path
        return when {
            path != "/api" && !path.startsWith("/api/") -> true
            path == LoginResource.PATH || path == LoginResource.CALLBACK_PATH -> true
            // The import is a script: it has its own token, and that token opens nothing else.
            path == JournalResource.PATH -> importToken.isValid(requestContext.getHeaderString(HttpHeaders.AUTHORIZATION))
            else -> sessionCookie.isValid(requestContext.cookies[SessionCookie.NAME]?.value)
        }
    }
}
