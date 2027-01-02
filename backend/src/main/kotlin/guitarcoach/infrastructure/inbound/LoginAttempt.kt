package guitarcoach.infrastructure.inbound

import jakarta.ws.rs.core.NewCookie
import java.security.MessageDigest
import java.security.SecureRandom
import java.util.Base64

/**
 * Ties the answer from GitHub to the browser that asked: the cookie holds both secrets, GitHub gets the
 * state and a hash of the verifier (PKCE).
 */
data class LoginAttempt(val state: String, val codeVerifier: String) {

    val codeChallenge: String
        get() = encode(MessageDigest.getInstance("SHA-256").digest(codeVerifier.toByteArray()))

    fun isAnsweredBy(state: String?): Boolean =
        state != null && MessageDigest.isEqual(state.toByteArray(), this.state.toByteArray())

    fun toCookie(): NewCookie = cookie("$state.$codeVerifier", LIFETIME_SECONDS)

    companion object {
        const val COOKIE_NAME = "guitar_coach_login"
        private const val LIFETIME_SECONDS = 600
        private val VALUE = Regex("""([\w-]{43})\.([\w-]{43})""")

        fun start() = LoginAttempt(randomText(), randomText())

        fun from(cookieValue: String?): LoginAttempt? =
            cookieValue?.let { VALUE.matchEntire(it) }?.destructured?.let { (state, verifier) -> LoginAttempt(state, verifier) }

        fun expiredCookie(): NewCookie = cookie("", 0)

        // Lax, not Strict: the browser comes back from github.com and has to send it.
        private fun cookie(value: String, maxAge: Int): NewCookie = NewCookie.Builder(COOKIE_NAME)
            .value(value)
            .path(LoginResource.PATH)
            .maxAge(maxAge)
            .httpOnly(true)
            .secure(true)
            .sameSite(NewCookie.SameSite.LAX)
            .build()

        private fun randomText(): String = encode(ByteArray(32).also { SecureRandom().nextBytes(it) })

        private fun encode(bytes: ByteArray): String = Base64.getUrlEncoder().withoutPadding().encodeToString(bytes)
    }
}
