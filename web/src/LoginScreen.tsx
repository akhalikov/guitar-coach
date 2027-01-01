// The backend sends the browser back with ?login=<reason> when the sign-in did not work.
const MESSAGES: Record<string, string> = {
  'wrong-account': 'This GitHub account has no access to the dashboard.',
  failed: 'GitHub did not confirm the sign-in. Please try again.',
}

export function LoginScreen() {
  const error = MESSAGES[new URLSearchParams(window.location.search).get('login') ?? '']
  return (
    <main className="login">
      <img src="/icon.svg" alt="" width="56" height="56" />
      <h1>Guitar Coach</h1>
      {error && <p role="alert">{error}</p>}
      <a className="button" href="/api/login">
        Sign in with GitHub
      </a>
    </main>
  )
}
