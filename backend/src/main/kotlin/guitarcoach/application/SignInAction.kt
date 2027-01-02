package guitarcoach.application

import guitarcoach.infrastructure.outbound.GitHubClient
import jakarta.enterprise.context.ApplicationScoped
import org.eclipse.microprofile.config.inject.ConfigProperty
import java.time.Clock
import java.time.Duration
import java.time.Instant

data class Session(val expiresAt: Instant)

sealed interface SignInResult {
    data class Accepted(val session: Session) : SignInResult
    data object WrongAccount : SignInResult
    data object Failed : SignInResult
}

@ApplicationScoped
class SignInAction(
    private val clock: Clock,
    private val gitHubClient: GitHubClient,
    // The number, not the login: a login can be renamed and then taken by someone else.
    @param:ConfigProperty(name = "app.github.user-id") private val ownerUserId: Long,
) {
    data class Params(val code: String, val codeVerifier: String)

    fun signIn(params: Params): SignInResult =
        when (gitHubClient.getUserId(params.code, params.codeVerifier)) {
            null -> SignInResult.Failed
            ownerUserId -> SignInResult.Accepted(Session(clock.instant().plus(Duration.ofDays(SESSION_LIFETIME_DAYS))))
            else -> SignInResult.WrongAccount
        }

    private companion object {
        const val SESSION_LIFETIME_DAYS = 30L
    }
}
