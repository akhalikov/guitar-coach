export function mockSystemTheme(initialTheme: 'light' | 'dark', { isNarrow = false } = {}) {
  let theme = initialTheme
  const themeQuery = new EventTarget()
  Object.defineProperty(themeQuery, 'matches', { get: () => theme === 'dark' })
  const widthQuery = Object.assign(new EventTarget(), { matches: isNarrow })
  return {
    matchMedia: (query: string) => (query.includes('width') ? widthQuery : themeQuery),
    change(newTheme: 'light' | 'dark') {
      theme = newTheme
      themeQuery.dispatchEvent(new Event('change'))
    },
  }
}
