package guitarcoach.infrastructure.inbound

import io.restassured.RestAssured
import io.restassured.specification.RequestSpecification
import jakarta.enterprise.context.ApplicationScoped
import guitarcoach.application.Session
import org.eclipse.microprofile.config.inject.ConfigProperty
import java.time.Clock
import java.time.Duration

@ApplicationScoped
class TestSession(
    clock: Clock,
    sessionCookie: SessionCookie,
    @param:ConfigProperty(name = "app.import-token") private val importToken: String,
) {
    private val cookie = sessionCookie.create(Session(clock.instant().plus(Duration.ofDays(30))))

    fun given(): RequestSpecification = RestAssured.given().cookie(cookie.name, cookie.value)

    fun givenImport(): RequestSpecification = RestAssured.given().header("Authorization", "Bearer $importToken")
}
