package guitarcoach.infrastructure.inbound

import jakarta.enterprise.context.ApplicationScoped
import org.eclipse.microprofile.config.inject.ConfigProperty
import java.security.MessageDigest

@ApplicationScoped
class ImportToken(@ConfigProperty(name = "app.import-token") importToken: String) {
    // Both sides are hashed to the same length, so the comparison time does not depend on the input.
    private val expectedDigest = sha256("Bearer $importToken")

    fun isValid(authorizationHeader: String?): Boolean =
        authorizationHeader != null && MessageDigest.isEqual(sha256(authorizationHeader), expectedDigest)

    private fun sha256(text: String): ByteArray = MessageDigest.getInstance("SHA-256").digest(text.toByteArray())
}
