import type { Dashboard } from './api'
import { Courses } from './Courses'
import { capitalize, formatDate, plural } from './format'
import { linkTo } from './pages'
import { PracticeTimeline } from './PracticeTimeline'

export function Overview({ dashboard, summary }: { dashboard: Dashboard; summary: NonNullable<Dashboard['summary']> }) {
  const { daysSinceLastPractice } = summary
  return (
    <>
      <p className="lede">
        Last logged practice: <b>{formatDate(summary.lastPractisedOn)}</b>,{' '}
        {daysSinceLastPractice === 0 ? 'today' : `${plural(daysSinceLastPractice, 'day')} ago`}. So far:{' '}
        <b>{plural(summary.sessions, 'practice session')}</b> on {plural(summary.practiceDays, 'day')}, and{' '}
        <b>{plural(summary.lessons, 'lesson')}</b> with a teacher.
      </p>

      <section aria-labelledby="next">
        <h2 id="next">Where to pick up</h2>
        <dl className="next-steps">
          {dashboard.nextSteps.map((step) => (
            <div key={step.track} className="card">
              <dt>
                <a href={linkTo(step.track.toLowerCase())}>{capitalize(step.track)}</a>
              </dt>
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
    </>
  )
}
