package guitarcoach.application

import guitarcoach.infrastructure.outbound.GitHubClient
import org.junit.jupiter.api.Test
import org.mockito.BDDMockito.given
import org.mockito.Mockito.mock
import java.time.Clock
import java.time.Instant
import java.time.ZoneOffset
import kotlin.test.assertEquals

class SignInActionTest {
    private val clock = Clock.fixed(Instant.parse("2026-12-02T09:00:00Z"), ZoneOffset.UTC)
    private val gitHubClient = mock(GitHubClient::class.java)
    private val action = SignInAction(clock, gitHubClient, ownerUserId = 42)
    private val params = SignInAction.Params("code", "verifier")

    @Test
    fun `signIn opens a session for 30 days for the owner`() {
        // given
        given(gitHubClient.getUserId("code", "verifier")).willReturn(42)

        // when
        val result = action.signIn(params)

        // then
        assertEquals(SignInResult.Accepted(Session(Instant.parse("2027-01-01T09:00:00Z"))), result)
    }

    @Test
    fun `signIn refuses any other GitHub user`() {
        // given
        given(gitHubClient.getUserId("code", "verifier")).willReturn(43)

        // when
        val result = action.signIn(params)

        // then
        assertEquals(SignInResult.WrongAccount, result)
    }

    @Test
    fun `signIn fails when GitHub does not confirm the code`() {
        // given
        given(gitHubClient.getUserId("code", "verifier")).willReturn(null)

        // when
        val result = action.signIn(params)

        // then
        assertEquals(SignInResult.Failed, result)
    }
}
