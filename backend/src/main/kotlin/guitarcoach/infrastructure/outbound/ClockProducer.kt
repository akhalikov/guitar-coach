package guitarcoach.infrastructure.outbound

import jakarta.enterprise.context.ApplicationScoped
import jakarta.enterprise.inject.Produces
import jakarta.inject.Singleton
import java.time.Clock
import java.time.ZoneId

@ApplicationScoped
class ClockProducer {

    // The server runs on UTC, but "today" is the player's date.
    @Produces
    @Singleton
    fun clock(): Clock = Clock.system(ZoneId.of("Europe/Warsaw"))
}
