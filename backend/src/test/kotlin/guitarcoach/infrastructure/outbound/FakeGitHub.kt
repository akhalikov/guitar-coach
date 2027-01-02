package guitarcoach.infrastructure.outbound

import com.sun.net.httpserver.HttpExchange
import com.sun.net.httpserver.HttpServer
import io.quarkus.test.common.QuarkusTestResourceLifecycleManager
import java.net.InetSocketAddress
import java.net.URLDecoder
import java.security.MessageDigest
import java.util.Base64

/** Stands in for github.com. The code "<user id>:<code challenge>" signs that user in if the verifier fits. */
class FakeGitHub : QuarkusTestResourceLifecycleManager {
    private val server = HttpServer.create(InetSocketAddress("localhost", 0), 0)

    override fun start(): Map<String, String> {
        server.createContext("/login/oauth/access_token") { exchange ->
            val form = exchange.requestBody.reader().readText().split("&")
                .associate { it.substringBefore("=") to URLDecoder.decode(it.substringAfter("="), Charsets.UTF_8) }
            val digest = MessageDigest.getInstance("SHA-256").digest(form.getValue("code_verifier").toByteArray())
            val challenge = Base64.getUrlEncoder().withoutPadding().encodeToString(digest)
            val (userId, expectedChallenge) = form.getValue("code").split(":")
            val isRight = form["client_id"] == "test-client" && form["client_secret"] == "test-secret" && challenge == expectedChallenge
            exchange.answer(200, if (isRight) """{"access_token": "token-$userId"}""" else """{"error": "bad_verification_code"}""")
        }
        server.createContext("/user") { exchange ->
            val userId = exchange.requestHeaders.getFirst("Authorization").removePrefix("Bearer token-")
            if (userId == "500") exchange.answer(500, "broken") else exchange.answer(200, """{"id": $userId, "login": "someone"}""")
        }
        server.start()
        val url = "http://localhost:${server.address.port}"
        return mapOf("app.github.url" to url, "app.github.api-url" to url)
    }

    override fun stop() = server.stop(0)

    private fun HttpExchange.answer(status: Int, body: String) {
        sendResponseHeaders(status, body.length.toLong())
        responseBody.use { it.write(body.toByteArray()) }
    }
}
