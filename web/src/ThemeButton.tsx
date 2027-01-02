import { Moon, Sun } from 'lucide-react'
import { useState } from 'react'
import { useMediaQuery } from './useMediaQuery'

// Follows the system until a mode is chosen; index.html applies the saved choice before the first paint.
export function ThemeButton() {
  const isSystemDark = useMediaQuery('(prefers-color-scheme: dark)')
  const [chosenTheme, setChosenTheme] = useState(document.documentElement.dataset.theme)
  const isDark = chosenTheme ? chosenTheme === 'dark' : isSystemDark
  const Icon = isDark ? Sun : Moon

  function changeTheme() {
    const newTheme = isDark ? 'light' : 'dark'
    document.documentElement.dataset.theme = newTheme
    setChosenTheme(newTheme)
    localStorage.setItem('theme', newTheme)
  }

  return (
    <button type="button" className="menu-item theme-button" onClick={changeTheme}>
      <Icon aria-hidden="true" />
      {isDark ? 'Light mode' : 'Dark mode'}
    </button>
  )
}
