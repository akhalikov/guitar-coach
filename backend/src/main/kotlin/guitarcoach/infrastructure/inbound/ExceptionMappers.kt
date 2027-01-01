package guitarcoach.infrastructure.inbound

import com.fasterxml.jackson.databind.exc.MismatchedInputException
import guitarcoach.application.EmptyJournalException
import guitarcoach.application.InvalidPasswordException
import guitarcoach.application.UseCaseException
import jakarta.ws.rs.core.Response.Status
import org.jboss.resteasy.reactive.RestResponse
import org.jboss.resteasy.reactive.server.ServerExceptionMapper
import org.jooq.exception.IntegrityConstraintViolationException

class ExceptionMappers {

    @ServerExceptionMapper
    fun toResponse(exception: UseCaseException): RestResponse<ErrorResponse> {
        val status = when (exception) {
            is InvalidPasswordException -> Status.UNAUTHORIZED
            is EmptyJournalException -> Status.BAD_REQUEST
        }
        return RestResponse.status(status, ErrorResponse(exception.message))
    }

    // Quarkus answers with an empty body, and the import has to say which row is wrong.
    @ServerExceptionMapper
    fun toResponse(exception: MismatchedInputException): RestResponse<ErrorResponse> {
        val field = exception.path.joinToString(".") { it.fieldName ?: "row ${it.index + 1}" }
        return RestResponse.status(Status.BAD_REQUEST, ErrorResponse("$field: ${exception.originalMessage}"))
    }

    // Only the journal import writes, and the constraints hold its rules (one current step per course).
    @ServerExceptionMapper
    fun toResponse(exception: IntegrityConstraintViolationException): RestResponse<ErrorResponse> {
        val reason = exception.cause?.message?.lineSequence()?.first() ?: "a database rule failed"
        return RestResponse.status(Status.BAD_REQUEST, ErrorResponse("The journal was not saved: $reason"))
    }
}
