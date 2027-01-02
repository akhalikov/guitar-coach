import { LogOut } from 'lucide-react'
import { useState } from 'react'
import { api } from './api'
import { linkTo, MENU, type Page } from './pages'
import { ThemeButton } from './ThemeButton'

interface Props {
  currentPage: Page
  onNavigate: () => void
  onLoggedOut: () => void
}

export function Menu({ currentPage, onNavigate, onLoggedOut }: Props) {
  const [hasLogOutFailed, setHasLogOutFailed] = useState(false)

  async function logOut() {
    try {
      await api.logOut()
      onLoggedOut()
    } catch {
      setHasLogOutFailed(true)
    }
  }

  return (
    <div className="menu" id="menu">
      <a className="brand" href={linkTo('')} onClick={onNavigate}>
        <img src="/icon.svg" alt="" width="38" height="38" />
        Guitar Coach
      </a>
      <nav aria-label="Main">
        {MENU.map(({ heading, pages }) => (
          <div key={heading ?? 'top'} role="group" aria-label={heading}>
            {heading && (
              <p className="menu-heading" aria-hidden="true">
                {heading}
              </p>
            )}
            {pages.map((page) => (
              <a
                key={page.path}
                className="menu-item"
                href={linkTo(page.path)}
                aria-current={page === currentPage ? 'page' : undefined}
                onClick={onNavigate}
              >
                <page.icon aria-hidden="true" />
                {page.title}
              </a>
            ))}
          </div>
        ))}
      </nav>
      <div className="menu-footer">
        <ThemeButton />
        <button type="button" className="menu-item" onClick={logOut}>
          <LogOut aria-hidden="true" />
          Log out
        </button>
        {hasLogOutFailed && (
          <p className="small" role="alert">
            Could not log out. Please try again.
          </p>
        )}
      </div>
    </div>
  )
}
