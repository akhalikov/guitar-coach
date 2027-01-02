import { AudioLines, Guitar, Home, ListMusic, type LucideIcon, Music, Repeat, Zap } from 'lucide-react'
import { useSyncExternalStore } from 'react'
import type { Track } from './api'

export interface Page {
  path: string
  title: string
  icon: LucideIcon
  track?: Track
}

export const OVERVIEW: Page = { path: '', title: 'Overview', icon: Home }
export const SONGS: Page = { path: 'songs', title: 'Songs and pieces', icon: ListMusic }
export const CHORD_CHANGES: Page = { path: 'chord-changes', title: 'Chord changes', icon: Repeat }

const TRACKS: Page[] = [
  { path: 'classical', title: 'Classical', icon: Guitar, track: 'CLASSICAL' },
  { path: 'electric', title: 'Electric', icon: Zap, track: 'ELECTRIC' },
  { path: 'acoustic', title: 'Acoustic', icon: AudioLines, track: 'ACOUSTIC' },
  { path: 'theory', title: 'Theory', icon: Music, track: 'THEORY' },
]

export const MENU: { heading?: string; pages: Page[] }[] = [
  { pages: [OVERVIEW] },
  { heading: 'Curriculum', pages: TRACKS },
  { heading: 'Practice', pages: [SONGS, CHORD_CHANGES] },
]

export const linkTo = (path: string) => `#/${path}`

// The page lives in the hash, so the browser's back button and a reload work and the server needs no routes.
export function useCurrentPage(): Page {
  const hash = useSyncExternalStore(subscribeToHash, () => window.location.hash)
  return MENU.flatMap((group) => group.pages).find((page) => linkTo(page.path) === hash) ?? OVERVIEW
}

function subscribeToHash(onChange: () => void) {
  window.addEventListener('hashchange', onChange)
  return () => window.removeEventListener('hashchange', onChange)
}
