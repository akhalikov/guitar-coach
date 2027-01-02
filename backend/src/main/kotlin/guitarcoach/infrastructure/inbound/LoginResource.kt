package guitarcoach.infrastructure.inbound

import guitarcoach.application.SignInAction
import guitarcoach.application.SignInResult
import guitarcoach.infrastructure.outbound.GitHubClient
import jakarta.ws.rs.CookieParam
import jakarta.ws.rs.DELETE
import jakarta.ws.rs.GET
import jakarta.ws.rs.Path
import jakarta.ws.rs.QueryParam
import jakarta.ws.rs.core.HttpHeaders
import jakarta.ws.rs.core.Response

@Path(LoginResource.PATH)
class LoginResource(
    private val gitHubClient: GitHubClient,
    private val signInAction: SignInAction,
    private val sessionCookie: SessionCookie,
) {

    @GET
    fun start(): Response {
        val attempt = LoginAttempt.start()
        return Response.seeOther(gitHubClient.getSignInUrl(attempt.state, attempt.codeChallenge))
            .cookie(attempt.toCookie())
            .build()
    }

    @GET
    @Path("/callback")
    fun finish(
        @QueryParam("code") code: String?,
        @QueryParam("state") state: String?,
        @CookieParam(LoginAttempt.COOKIE_NAME) attemptCookie: String?,
    ): Response {
        val attempt = LoginAttempt.from(attemptCookie)?.takeIf { it.isAnsweredBy(state) }
        // GitHub sends no code when the user presses Cancel.
        val result = if (attempt == null || code == null) SignInResult.Failed
        else signInAction.signIn(SignInAction.Params(code, attempt.codeVerifier))

        return when (result) {
            is SignInResult.Accepted -> backTo("/").cookie(sessionCookie.create(result.session))
            SignInResult.WrongAccount -> backTo("/?login=wrong-account")
            SignInResult.Failed -> backTo("/?login=failed")
        }.build()
    }

    @DELETE
    fun logOut(): Response = Response.noContent().cookie(sessionCookie.expired()).build()

    // Not seeOther(): it would add the address as the app sees it behind Railway's proxy, with http.
    private fun backTo(page: String) =
        Response.status(Response.Status.SEE_OTHER).header(HttpHeaders.LOCATION, page).cookie(LoginAttempt.expiredCookie())

    companion object {
        const val PATH = "/api/login"
        const val CALLBACK_PATH = "$PATH/callback"
    }
}
