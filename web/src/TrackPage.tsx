import type { Dashboard, Track } from './api'
import { Courses } from './Courses'
import { formatDate, plural } from './format'
import { Songs } from './Songs'

// Electric and acoustic follow the same course.
const COURSE_KEY: Record<Track, string> = { CLASSICAL: 'werner', ELECTRIC: 'justin', ACOUSTIC: 'justin', THEORY: 'theory' }

export function TrackPage({ dashboard, track }: { dashboard: Dashboard; track: Track }) {
  const nextStep = dashboard.nextSteps.find((step) => step.track === track)
  const courses = dashboard.courses.filter(({ course }) => course.key === COURSE_KEY[track])
  const songs = dashboard.songs.filter((song) => song.instrument === track)
  const practiceDates = dashboard.sessions.filter((session) => session.instrument === track).map((session) => session.practisedOn)
  const lessonCount = dashboard.lessons.filter((lesson) => lesson.instrument === track).length
  return (
    <>
      {track !== 'THEORY' && (
        <p className="lede">
          {practiceDates.length > 0 ? (
            <>
              Last logged practice: <b>{formatDate(practiceDates.sort().at(-1)!)}</b>. So far:{' '}
            </>
          ) : (
            'So far: '
          )}
          <b>{plural(practiceDates.length, 'practice session')}</b> and <b>{plural(lessonCount, 'lesson')}</b> with a teacher.
        </p>
      )}

      {nextStep && (
        <section aria-labelledby="next">
          <h2 id="next">Where to pick up</h2>
          <p className="card">{nextStep.note}</p>
        </section>
      )}

      {courses.length > 0 && (
        <section aria-labelledby="course">
          <h2 id="course">Course</h2>
          {COURSE_KEY[track] === 'justin' && <p className="muted">Electric and acoustic share this course.</p>}
          <Courses courses={courses} isStepListShown />
        </section>
      )}

      {songs.length > 0 && (
        <section aria-labelledby="songs">
          <h2 id="songs">Songs and pieces</h2>
          <Songs songs={songs} isInstrumentShown={false} />
        </section>
      )}
    </>
  )
}
