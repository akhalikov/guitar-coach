import { useState, useSyncExternalStore } from 'react'

const DARK_SYSTEM = '(prefers-color-scheme: dark)'
const MOON = 'M20 14.5A8.5 8.5 0 0 1 9.5 4 8.5 8.5 0 1 0 20 14.5Z'
const SUN = 'M12 3v2M12 19v2M3 12h2M19 12h2M5.6 5.6 7 7M17 17l1.4 1.4M18.4 5.6 17 7M7 17l-1.4 1.4M12 8a4 4 0 1 0 0 8 4 4 0 0 0 0-8Z'

// Follows the system until a mode is chosen; index.html applies the saved choice before the first paint.
export function ThemeButton() {
  const isSystemDark = useSyncExternalStore(subscribeToSystemTheme, () => window.matchMedia(DARK_SYSTEM).matches)
  const [chosenTheme, setChosenTheme] = useState(document.documentElement.dataset.theme)
  const isDark = chosenTheme ? chosenTheme === 'dark' : isSystemDark

  function changeTheme() {
    const newTheme = isDark ? 'light' : 'dark'
    document.documentElement.dataset.theme = newTheme
    setChosenTheme(newTheme)
    localStorage.setItem('theme', newTheme)
  }

  return (
    <button type="button" className="theme-button" onClick={changeTheme}>
      <svg className="icon" viewBox="0 0 24 24" aria-hidden="true">
        <path d={isDark ? SUN : MOON} />
      </svg>
      {isDark ? 'Light mode' : 'Dark mode'}
    </button>
  )
}

function subscribeToSystemTheme(onChange: () => void) {
  const darkSystem = window.matchMedia(DARK_SYSTEM)
  darkSystem.addEventListener('change', onChange)
  return () => darkSystem.removeEventListener('change', onChange)
}
