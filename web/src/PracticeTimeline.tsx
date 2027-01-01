import { useEffect, useRef, useState } from 'react'
import type { Dashboard, Instrument } from './api'
import { capitalize, formatDate, toTime } from './format'

const INSTRUMENTS: Instrument[] = ['CLASSICAL', 'ELECTRIC', 'ACOUSTIC']
const ROW_HEIGHT = 64
const AXIS_HEIGHT = 24
const DAY_MS = 86_400_000
const QUIET_DAYS = 30
// The browser can report 0 before the first layout.
const MIN_WIDTH = 240

interface Mark {
  date: string
  instrument: Instrument
  count: number
}

function marksOf(entries: { date: string; instrument: Instrument }[]): Mark[] {
  const keyToMark = new Map<string, Mark>()
  for (const { date, instrument } of entries) {
    const key = `${date} ${instrument}`
    keyToMark.set(key, { date, instrument, count: (keyToMark.get(key)?.count ?? 0) + 1 })
  }
  return [...keyToMark.values()]
}

function monthStarts(from: number, to: number): Date[] {
  const starts: Date[] = []
  const month = new Date(from)
  month.setUTCDate(1)
  for (; month.getTime() <= to; month.setUTCMonth(month.getUTCMonth() + 1)) starts.push(new Date(month))
  return starts
}

export function PracticeTimeline({ dashboard }: { dashboard: Dashboard }) {
  const container = useRef<HTMLDivElement>(null)
  const [width, setWidth] = useState(900)
  const [tip, setTip] = useState<{ x: number; y: number; text: string } | null>(null)

  useEffect(() => {
    const element = container.current
    if (!element || !('ResizeObserver' in window)) return
    const observer = new ResizeObserver(() => setWidth(Math.max(element.clientWidth, MIN_WIDTH)))
    observer.observe(element)
    return () => observer.disconnect()
  }, [])

  const practice = marksOf(dashboard.sessions.map((session) => ({ date: session.practisedOn, instrument: session.instrument })))
  const lessons = marksOf(dashboard.lessons.map((lesson) => ({ date: lesson.taughtOn, instrument: lesson.instrument })))
  const times = [...practice, ...lessons].map((mark) => toTime(mark.date))
  const first = new Date(Math.min(...times))
  const from = Date.UTC(first.getUTCFullYear(), first.getUTCMonth(), 1)
  const to = Math.max(toTime(dashboard.today), ...times)
  const x = (time: number) => 10 + ((time - from) / Math.max(to - from, DAY_MS)) * (width - 20)
  const bottom = ROW_HEIGHT * INSTRUMENTS.length
  const lastPractice = Math.max(...practice.map((mark) => toTime(mark.date)))
  const quietStart = x(lastPractice) + 12
  const months = monthStarts(from, to)
  const labelEvery = Math.max(1, Math.ceil(months.length / (width / 60)))

  function markEvents(mark: Mark, label: string, y: number) {
    return {
      onPointerEnter: () => setTip({ x: x(toTime(mark.date)), y, text: `${formatDate(mark.date)}: ${label}` }),
      onPointerLeave: () => setTip(null),
    }
  }

  return (
    <div>
      <p className="legend small">
        <span className="key practice" /> Practice session <span className="key lesson" /> Lesson with teacher
      </p>
      <div className="timeline" ref={container}>
        <svg
          width={width}
          height={bottom + AXIS_HEIGHT}
          role="img"
          aria-label={`Practice sessions and lessons by instrument since ${formatDate(new Date(from).toISOString().slice(0, 10))}`}
        >
          {to - lastPractice > QUIET_DAYS * DAY_MS && (
            <>
              <rect className="quiet" x={quietStart} y={0} width={x(to) + 10 - quietStart} height={bottom} rx={6} />
              {x(to) - quietStart > 90 && (
                <text x={(quietStart + x(to) + 10) / 2} y={bottom / 2 + 4} textAnchor="middle">
                  Nothing logged
                </text>
              )}
            </>
          )}
          {months.map(
            (month, index) =>
              index % labelEvery === 0 && (
                <text key={month.getTime()} x={x(month.getTime())} y={bottom + 18} textAnchor={index === 0 ? 'start' : x(month.getTime()) > width - 30 ? 'end' : 'middle'}>
                  {month.toLocaleDateString('en-GB', {
                    month: 'short',
                    timeZone: 'UTC',
                    ...(month.getUTCMonth() === 0 && index > 0 ? { year: '2-digit' } : {}),
                  })}
                </text>
              ),
          )}
          {INSTRUMENTS.map((instrument, row) => {
            const y = row * ROW_HEIGHT + 50
            return (
              <g key={instrument}>
                <line x1={0} x2={Math.min(width, to - lastPractice > QUIET_DAYS * DAY_MS ? quietStart : width)} y1={y} y2={y} />
                <text className="row-name" x={0} y={y - 32}>
                  {capitalize(instrument)}
                </text>
                {lessons
                  .filter((mark) => mark.instrument === instrument)
                  .map((mark) => (
                    <circle
                      key={`lesson ${mark.date}`}
                      className="lesson"
                      cx={x(toTime(mark.date))}
                      cy={y - 15}
                      r={5.5}
                      {...markEvents(mark, 'lesson with teacher', y - 15)}
                    />
                  ))}
                {practice
                  .filter((mark) => mark.instrument === instrument)
                  .map((mark) => (
                    <circle
                      key={`practice ${mark.date}`}
                      className="practice"
                      cx={x(toTime(mark.date))}
                      cy={y}
                      r={5.5}
                      {...markEvents(mark, mark.count > 1 ? `${mark.count} practice sessions` : 'practice session', y)}
                    />
                  ))}
              </g>
            )
          })}
        </svg>
        {tip && (
          <div className="tip small" style={{ left: Math.max(100, Math.min(tip.x, width - 100)), top: tip.y - 10 }}>
            {tip.text}
          </div>
        )}
      </div>
    </div>
  )
}
