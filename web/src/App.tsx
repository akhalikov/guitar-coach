import { useState } from 'react'
import { api, type Dashboard } from './api'
import { ChordChanges } from './ChordChanges'
import { Courses } from './Courses'
import { capitalize, formatDate, plural } from './format'
import { LoginScreen } from './LoginScreen'
import { PracticeTimeline } from './PracticeTimeline'
import { Songs } from './Songs'
import { ThemeButton } from './ThemeButton'
import { NotLoggedInContext, useLoad } from './useLoad'

export function App() {
  const [isLoggedOut, setIsLoggedOut] = useState(false)

  if (isLoggedOut) return <LoginScreen />
  return (
    <NotLoggedInContext.Provider value={() => setIsLoggedOut(true)}>
      <DashboardPage />
    </NotLoggedInContext.Provider>
  )
}

function DashboardPage() {
  const { data, error, isLoading, reload } = useLoad(api.getDashboard, [])
  return (
    <>
      <div className="top-bar">
        <img src="/icon.svg" alt="" width="34" height="34" />
        <strong>Guitar Coach</strong>
        <ThemeButton />
      </div>
      <main className="dashboard">
        {error && (
          <div className="error" role="alert">
            <p>{error}</p>
            <button onClick={reload}>Try again</button>
          </div>
        )}
        {!data && isLoading && <p className="muted">Loading…</p>}
        {data && (data.summary ? <Sections dashboard={data} summary={data.summary} /> : <EmptyDashboard />)}
      </main>
    </>
  )
}

function EmptyDashboard() {
  return (
    <header>
      <h1>No practice here yet</h1>
      <p className="lede">The dashboard fills up after the first journal import.</p>
    </header>
  )
}

function Sections({ dashboard, summary }: { dashboard: Dashboard; summary: NonNullable<Dashboard['summary']> }) {
  const { daysSinceLastPractice } = summary
  return (
    <>
      <header>
        <h1>Where my guitar learning stands</h1>
        <p className="lede">
          Last logged practice: <b>{formatDate(summary.lastPractisedOn)}</b>,{' '}
          {daysSinceLastPractice === 0 ? 'today' : `${plural(daysSinceLastPractice, 'day')} ago`}. So far:{' '}
          <b>{plural(summary.sessions, 'practice session')}</b> on {plural(summary.practiceDays, 'day')}, and{' '}
          <b>{plural(summary.lessons, 'lesson')}</b> with a teacher.
        </p>
      </header>

      <section aria-labelledby="next">
        <h2 id="next">Where to pick up</h2>
        <dl className="next-steps">
          {dashboard.nextSteps.map((step) => (
            <div key={step.track}>
              <dt>{capitalize(step.track)}</dt>
              <dd>{step.note}</dd>
            </div>
          ))}
        </dl>
      </section>

      <section aria-labelledby="courses">
        <h2 id="courses">Position in each course</h2>
        <Courses courses={dashboard.courses} />
      </section>

      <section aria-labelledby="practice">
        <h2 id="practice">Practice and lessons over time</h2>
        <PracticeTimeline dashboard={dashboard} />
      </section>

      <section aria-labelledby="songs">
        <h2 id="songs">Songs and pieces</h2>
        <Songs songs={dashboard.songs} />
      </section>

      <section aria-labelledby="changes">
        <h2 id="changes">Chord changes</h2>
        <p className="muted">Clean changes in the latest test. A change is locked at 18 of 20 with a 60 BPM metronome.</p>
        <ChordChanges tests={dashboard.chordChangeTests} />
      </section>
    </>
  )
}
