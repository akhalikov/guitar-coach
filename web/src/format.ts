// API dates are ISO calendar dates. UTC on both sides, so no time zone moves them by a day.
export const toTime = (isoDate: string) => Date.parse(`${isoDate}T00:00:00Z`)

export const formatDate = (isoDate: string) =>
  new Date(toTime(isoDate)).toLocaleDateString('en-GB', { day: 'numeric', month: 'short', year: 'numeric', timeZone: 'UTC' })

export const formatDay = (isoDate: string) =>
  new Date(toTime(isoDate)).toLocaleDateString('en-GB', { weekday: 'long', day: 'numeric', month: 'long', timeZone: 'UTC' })

export const capitalize = (word: string) => word[0].toUpperCase() + word.slice(1).toLowerCase()

export const plural = (count: number, word: string) => `${count} ${word}${count === 1 ? '' : 's'}`

export const cleanRange = (min: number, max: number, attempts: number) =>
  min === max ? `${min}` : max === attempts ? `${min} or more` : `${min}–${max}`
