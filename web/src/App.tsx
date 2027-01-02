import { PanelLeft } from 'lucide-react'
import { useEffect, useState } from 'react'
import { api, type Dashboard } from './api'
import { ChordChanges } from './ChordChanges'
import { formatDay } from './format'
import { LoginScreen } from './LoginScreen'
import { Menu } from './Menu'
import { Overview } from './Overview'
import { CHORD_CHANGES, type Page, SONGS, useCurrentPage } from './pages'
import { Songs } from './Songs'
import { TrackPage } from './TrackPage'
import { NotLoggedInContext, useLoad } from './useLoad'
import { useMediaQuery } from './useMediaQuery'

export function App() {
  const [isLoggedOut, setIsLoggedOut] = useState(false)

  if (isLoggedOut) return <LoginScreen />
  return (
    <NotLoggedInContext.Provider value={() => setIsLoggedOut(true)}>
      <DashboardPage onLoggedOut={() => setIsLoggedOut(true)} />
    </NotLoggedInContext.Provider>
  )
}

function DashboardPage({ onLoggedOut }: { onLoggedOut: () => void }) {
  const { data, error, isLoading, reload } = useLoad(api.getDashboard, [])
  const page = useCurrentPage()
  // The same width as in styles.css: below it the menu lies over the page and starts closed.
  const isNarrow = useMediaQuery('(max-width: 800px)')
  const [isOpenOnNarrow, setIsOpenOnNarrow] = useState(false)
  const [isOpenOnWide, setIsOpenOnWide] = useState(true)
  const isMenuOpen = isNarrow ? isOpenOnNarrow : isOpenOnWide
  const closeOverlay = () => setIsOpenOnNarrow(false)

  // In braces: newer browsers return a promise from scrollTo, which React would take for a cleanup function.
  useEffect(() => {
    window.scrollTo(0, 0)
  }, [page])

  useEffect(() => {
    const onKeyDown = (event: KeyboardEvent) => event.key === 'Escape' && closeOverlay()
    window.addEventListener('keydown', onKeyDown)
    return () => window.removeEventListener('keydown', onKeyDown)
  }, [])

  return (
    <div className="layout">
      {isMenuOpen && <Menu currentPage={page} onNavigate={closeOverlay} onLoggedOut={onLoggedOut} />}
      {isNarrow && isMenuOpen && <div className="backdrop" onClick={closeOverlay} />}
      <div className="content">
        <header className="page-header">
          <button
            type="button"
            className="menu-toggle"
            aria-label="Menu"
            aria-expanded={isMenuOpen}
            aria-controls="menu"
            onClick={() => (isNarrow ? setIsOpenOnNarrow(!isMenuOpen) : setIsOpenOnWide(!isMenuOpen))}
          >
            <PanelLeft aria-hidden="true" />
          </button>
          <h1>{page.title}</h1>
          {data && <p className="muted">{formatDay(data.today)}</p>}
        </header>
        <main>
          {error && (
            <div className="error" role="alert">
              <p>{error}</p>
              <button onClick={reload}>Try again</button>
            </div>
          )}
          {!data && isLoading && <p className="muted">Loading…</p>}
          {data && <PageContent page={page} dashboard={data} />}
        </main>
      </div>
    </div>
  )
}

function PageContent({ page, dashboard }: { page: Page; dashboard: Dashboard }) {
  if (!dashboard.summary) {
    return (
      <section>
        <h2>No practice here yet</h2>
        <p className="muted">The dashboard fills up after the first journal import.</p>
      </section>
    )
  }
  if (page.track) return <TrackPage dashboard={dashboard} track={page.track} />
  if (page === SONGS) return <Songs songs={dashboard.songs} />
  if (page === CHORD_CHANGES) return <ChordChanges tests={dashboard.chordChangeTests} />
  return <Overview dashboard={dashboard} summary={dashboard.summary} />
}
