// Shapes of GET /api/dashboard; they mirror Dashboard and Journal in the backend by hand.

export type Instrument = 'CLASSICAL' | 'ELECTRIC' | 'ACOUSTIC'
export type Track = Instrument | 'THEORY'
export type Lane = 'LEARNING' | 'POLISHING' | 'MAINTENANCE'

export interface PracticeSession {
  practisedOn: string
  instrument: Instrument
  dayPosition: number
  mode: string | null
  outcome: 'ADVANCE' | 'REPEAT' | 'SIMPLIFY' | null
  focus: string | null
}

export interface TeacherLesson {
  taughtOn: string
  instrument: Instrument
}

export interface CourseStep {
  position: number
  title: string
  state: 'CURRENT' | 'DONE' | null
  doneOn: string | null
}

export interface CourseProgress {
  course: { key: string; name: string; stepWord: string }
  steps: CourseStep[]
}

export interface Song {
  title: string
  instrument: Instrument
  lane: Lane
  state: 'ACTIVE' | 'NEXT' | 'QUEUED' | 'PARKED'
  note: string | null
}

export interface ChordChangeTest {
  chordChange: string
  testedOn: string
  cleanMin: number
  cleanMax: number
  attempts: number
  bpm: number | null
  verdict: string | null
}

export interface Dashboard {
  today: string
  summary: {
    sessions: number
    practiceDays: number
    lessons: number
    lastPractisedOn: string
    daysSinceLastPractice: number
  } | null
  sessions: PracticeSession[]
  lessons: TeacherLesson[]
  courses: CourseProgress[]
  songs: Song[]
  chordChangeTests: ChordChangeTest[]
  nextSteps: { track: Track; note: string }[]
}

export class NotLoggedInError extends Error {}

async function messageOf(response: Response): Promise<string | null> {
  try {
    const body = await response.json()
    return typeof body?.message === 'string' ? body.message : null
  } catch {
    return null
  }
}

async function request<T>(path: string, init: RequestInit = {}): Promise<T> {
  const response = await fetch(path, {
    ...init,
    credentials: 'same-origin',
    headers: { Accept: 'application/json', ...(init.body ? { 'Content-Type': 'application/json' } : {}) },
  })
  if (response.status === 401) throw new NotLoggedInError((await messageOf(response)) ?? 'Not logged in.')
  if (!response.ok) throw new Error((await messageOf(response)) ?? `The server answered ${response.status}.`)
  if (response.status === 204) return undefined as T
  return (await response.json()) as T
}

export const api = {
  getDashboard: () => request<Dashboard>('/api/dashboard'),
  createSession: (password: string) =>
    request<void>('/api/login', { method: 'POST', body: JSON.stringify({ password }) }),
}
