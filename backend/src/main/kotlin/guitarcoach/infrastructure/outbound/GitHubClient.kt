package guitarcoach.infrastructure.outbound

import com.fasterxml.jackson.databind.JsonNode
import com.fasterxml.jackson.databind.ObjectMapper
import jakarta.enterprise.context.ApplicationScoped
import org.eclipse.microprofile.config.inject.ConfigProperty
import org.jboss.logging.Logger
import java.io.IOException
import java.net.URI
import java.net.URLEncoder
import java.net.http.HttpClient
import java.net.http.HttpRequest
import java.net.http.HttpResponse
import java.time.Duration

@ApplicationScoped
class GitHubClient(
    private val objectMapper: ObjectMapper,
    @param:ConfigProperty(name = "app.github.url") private val gitHubUrl: String,
    @param:ConfigProperty(name = "app.github.api-url") private val gitHubApiUrl: String,
    @param:ConfigProperty(name = "app.github.client-id") private val clientId: String,
    @param:ConfigProperty(name = "app.github.client-secret") private val clientSecret: String,
) {
    private val httpClient = HttpClient.newBuilder().connectTimeout(TIMEOUT).build()

    // No scope: the app only asks who the user is, and public profile data needs none.
    fun getSignInUrl(state: String, codeChallenge: String): URI = URI.create(
        "$gitHubUrl/login/oauth/authorize?" + formOf(
            "client_id" to clientId,
            "state" to state,
            "code_challenge" to codeChallenge,
            "code_challenge_method" to "S256",
            "allow_signup" to "false",
        ),
    )

    /** The id of the user who signed in, or null when GitHub does not confirm the code. */
    fun getUserId(code: String, codeVerifier: String): Long? =
        try {
            getAccessToken(code, codeVerifier)?.let { getUserId(it) }
        } catch (exception: IOException) {
            LOG.warn("GitHub sign-in failed", exception)
            null
        }

    private fun getAccessToken(code: String, codeVerifier: String): String? {
        val form = formOf(
            "client_id" to clientId,
            "client_secret" to clientSecret,
            "code" to code,
            "code_verifier" to codeVerifier,
        )
        val answer = send(
            HttpRequest.newBuilder(URI.create("$gitHubUrl/login/oauth/access_token"))
                .header("Content-Type", "application/x-www-form-urlencoded")
                .POST(HttpRequest.BodyPublishers.ofString(form)),
        )
        // GitHub answers 200 also for a wrong code or client secret, with the reason in "error".
        val token = answer.path("access_token").asText("")
        if (token.isEmpty()) LOG.warnf("GitHub gave no access token: %s", answer.path("error").asText("no reason"))
        return token.ifEmpty { null }
    }

    private fun getUserId(accessToken: String): Long? {
        val user = send(HttpRequest.newBuilder(URI.create("$gitHubApiUrl/user")).header("Authorization", "Bearer $accessToken"))
        return user.path("id").takeIf { it.isIntegralNumber }?.asLong()
    }

    private fun send(request: HttpRequest.Builder): JsonNode {
        val response = httpClient.send(
            request.header("Accept", "application/json").timeout(TIMEOUT).build(),
            HttpResponse.BodyHandlers.ofString(),
        )
        if (response.statusCode() != 200) throw IOException("${response.uri().path} answered ${response.statusCode()}")
        return objectMapper.readTree(response.body())
    }

    private fun formOf(vararg fields: Pair<String, String>): String =
        fields.joinToString("&") { (name, value) -> "$name=${URLEncoder.encode(value, Charsets.UTF_8)}" }

    private companion object {
        val LOG: Logger = Logger.getLogger(GitHubClient::class.java)
        val TIMEOUT: Duration = Duration.ofSeconds(10)
    }
}
