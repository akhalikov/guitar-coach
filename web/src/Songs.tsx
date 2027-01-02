import type { Lane, Song } from './api'
import { capitalize } from './format'

const LANES: { lane: Lane; meaning: string }[] = [
  { lane: 'LEARNING', meaning: 'Still being built' },
  { lane: 'POLISHING', meaning: 'Playable, still rough' },
  { lane: 'MAINTENANCE', meaning: 'Solid, kept warm' },
]

export function Songs({ songs, isInstrumentShown = true }: { songs: Song[]; isInstrumentShown?: boolean }) {
  return (
    <div className="lanes">
      {LANES.map(({ lane, meaning }) => (
        <div key={lane}>
          <h3>{capitalize(lane)}</h3>
          <p className="muted small">{meaning}</p>
          <ul>
            {songs
              .filter((song) => song.lane === lane)
              .map((song) => (
                <li key={`${song.instrument} ${song.title}`} className={song.state === 'ACTIVE' ? '' : 'waiting'}>
                  <div className="song">
                    <span className="title">{song.title}</span>
                    {isInstrumentShown && <span className="muted small">{song.instrument.toLowerCase()}</span>}
                  </div>
                  <p className="muted small">
                    {[song.state === 'ACTIVE' ? null : capitalize(song.state), song.note].filter(Boolean).join('. ')}
                  </p>
                </li>
              ))}
          </ul>
        </div>
      ))}
    </div>
  )
}
