import type { CourseProgress, CourseStep } from './api'
import { capitalize, formatDate, plural } from './format'

const stateText = (step: CourseStep) =>
  step.state === 'DONE' ? (step.doneOn ? `done ${formatDate(step.doneOn)}` : 'done') : step.state === 'CURRENT' ? 'current' : 'not started'

export function Courses({ courses }: { courses: CourseProgress[] }) {
  return (
    <div className="courses">
      {courses.map(({ course, steps }) => {
        const doneCount = steps.filter((step) => step.state === 'DONE').length
        const current = steps.find((step) => step.state === 'CURRENT')
        return (
          <div className="course" key={course.key}>
            <div>
              <h3>{course.name}</h3>
              <p>
                <strong className="figure">{doneCount}</strong> of {plural(steps.length, course.stepWord)} done
              </p>
            </div>
            <div>
              <div className="steps" role="img" aria-label={`${doneCount} of ${steps.length} done`}>
                {steps.map((step) => (
                  <span
                    key={step.position}
                    className={`step ${step.state?.toLowerCase() ?? 'ahead'}`}
                    title={`${capitalize(course.stepWord)} ${step.position}: ${step.title} (${stateText(step)})`}
                  />
                ))}
              </div>
              {current && (
                <p>
                  <span className="muted">Now:</span> {current.title}
                </p>
              )}
              <details>
                <summary>All {course.stepWord}s</summary>
                <ol>
                  {steps.map((step) => (
                    <li key={step.position} className={step.state ? '' : 'muted'}>
                      {step.title} <span className="muted">({stateText(step)})</span>
                    </li>
                  ))}
                </ol>
              </details>
            </div>
          </div>
        )
      })}
    </div>
  )
}
