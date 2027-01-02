package guitarcoach.infrastructure.inbound

import guitarcoach.infrastructure.outbound.FakeGitHub
import io.quarkus.test.common.QuarkusTestResource
import io.quarkus.test.junit.QuarkusTest
import io.restassured.RestAssured.given
import io.restassured.response.Response
import jakarta.inject.Inject
import org.junit.jupiter.api.Test
import java.net.URI
import kotlin.test.assertContains
import kotlin.test.assertEquals
import kotlin.test.assertNull
import kotlin.test.assertTrue

@QuarkusTest
@QuarkusTestResource(FakeGitHub::class)
class LoginResourceTest {

    @Inject
    lateinit var sessionCookie: SessionCookie

    @Test
    fun `start sends the browser to GitHub and remembers the attempt`() {
        // when
        val response = start()

        // then
        assertEquals(303, response.statusCode)
        val query = queryOf(response)
        assertEquals("test-client", query["client_id"])
        assertEquals("S256", query["code_challenge_method"])
        val setCookie = response.header("Set-Cookie")
        assertContains(setCookie, "guitar_coach_login=${query["state"]}.")
        assertContains(setCookie, "Path=/api/login")
        assertContains(setCookie, "Secure")
        assertContains(setCookie, "HttpOnly")
        assertContains(setCookie, "SameSite=Lax")
    }

    @Test
    fun `finish opens a session for the owner`() {
        // given
        val started = start()

        // when
        val response = finish(started, code = codeFor(OWNER, started))

        // then
        assertEquals(303, response.statusCode)
        assertEquals("/", response.header("Location"))
        assertTrue(sessionCookie.isValid(response.cookie("guitar_coach_session")))
        val setCookie = response.headers.getValues("Set-Cookie").single { it.startsWith("guitar_coach_session=") }
        assertContains(setCookie, "Path=/")
        assertContains(setCookie, "Max-Age=2592000")
        assertContains(setCookie, "Secure")
        assertContains(setCookie, "HttpOnly")
        assertContains(setCookie, "SameSite=Strict")
        assertEquals("", response.cookie("guitar_coach_login"))
    }

    @Test
    fun `finish gives another GitHub user no session`() {
        // given
        val started = start()

        // when
        val response = finish(started, code = codeFor(userId = 43, started))

        // then
        assertRefused(response, "/?login=wrong-account")
    }

    @Test
    fun `finish refuses an answer with another state`() {
        // given
        val started = start()

        // when
        val response = finish(started, code = codeFor(OWNER, started), state = queryOf(start())["state"])

        // then
        assertRefused(response, "/?login=failed")
    }

    @Test
    fun `finish refuses an answer in a browser that did not start the sign-in`() {
        // given
        val started = start()

        // when
        val response = given().redirects().follow(false)
            .queryParam("code", codeFor(OWNER, started)).queryParam("state", queryOf(started)["state"])
            .get("/api/login/callback")

        // then
        assertRefused(response, "/?login=failed")
    }

    @Test
    fun `finish refuses a code that belongs to another sign-in`() {
        // given
        val started = start()

        // when
        val response = finish(started, code = codeFor(OWNER, start()))

        // then
        assertRefused(response, "/?login=failed")
    }

    @Test
    fun `finish refuses a sign-in that the user cancelled`() {
        // when
        val response = finish(start(), code = null)

        // then
        assertRefused(response, "/?login=failed")
    }

    @Test
    fun `finish refuses the sign-in when GitHub is broken`() {
        // given
        val started = start()

        // when
        val response = finish(started, code = codeFor(userId = 500, started))

        // then
        assertRefused(response, "/?login=failed")
    }

    @Test
    fun `logOut removes the session cookie`() {
        // when
        val response = given().cookie("guitar_coach_session", "any-value").delete("/api/login")

        // then
        assertEquals(204, response.statusCode)
        val setCookie = response.header("Set-Cookie")
        assertContains(setCookie, "guitar_coach_session=;")
        assertContains(setCookie, "Path=/;")
        assertContains(setCookie, "Max-Age=0")
    }

    private fun start(): Response = given().redirects().follow(false).get("/api/login")

    private fun finish(started: Response, code: String?, state: String? = queryOf(started)["state"]): Response {
        val request = given().redirects().follow(false)
            .cookie("guitar_coach_login", started.cookie("guitar_coach_login"))
            .queryParam("state", state)
        return (if (code == null) request else request.queryParam("code", code)).get("/api/login/callback")
    }

    private fun codeFor(userId: Long, started: Response) = "$userId:${queryOf(started)["code_challenge"]}"

    private fun queryOf(response: Response): Map<String, String> =
        URI.create(response.header("Location")).query.split("&").associate { it.substringBefore("=") to it.substringAfter("=") }

    private fun assertRefused(response: Response, page: String) {
        assertEquals(303, response.statusCode)
        assertEquals(page, response.header("Location"))
        assertNull(response.cookie("guitar_coach_session"))
    }

    private companion object {
        const val OWNER = 42L
    }
}
