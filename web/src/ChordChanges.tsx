import type { ChordChangeTest } from './api'
import { cleanRange, formatDate } from './format'

const LOCKED_SHARE = 18 / 20

export function ChordChanges({ tests }: { tests: ChordChangeTest[] }) {
  return (
    <div className="changes">
      <p className="muted">Clean changes in the latest test. A change is locked at 18 of 20 with a 60 BPM metronome.</p>
      {tests.map((test) => {
        const share = (count: number) => `${(count / test.attempts) * 100}%`
        const clean = cleanRange(test.cleanMin, test.cleanMax, test.attempts)
        return (
          <div key={test.chordChange} className="change">
            <h3>{test.chordChange}</h3>
            <div>
              <div className="track" role="img" aria-label={`${clean} of ${test.attempts} clean`}>
                <span className="clean" style={{ width: share(test.cleanMin) }} />
                <span className="maybe" style={{ left: share(test.cleanMin), width: share(test.cleanMax - test.cleanMin) }} />
                <span className="locked" style={{ left: `${LOCKED_SHARE * 100}%` }} title="Locked at 18 of 20" />
              </div>
              <p className="small">
                <b>
                  {clean} of {test.attempts}
                </b>
                , {test.bpm ? `${test.bpm} BPM` : 'no metronome'}. {test.verdict && `${test.verdict}. `}
                <span className="muted">{formatDate(test.testedOn)}</span>
              </p>
            </div>
          </div>
        )
      })}
    </div>
  )
}
