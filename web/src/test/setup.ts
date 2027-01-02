import '@testing-library/jest-dom/vitest'
import { cleanup } from '@testing-library/react'
import { afterEach, beforeEach, vi } from 'vitest'
import { mockSystemTheme } from './mockSystemTheme'

// jsdom has no matchMedia and no scrolling.
beforeEach(() => {
  vi.stubGlobal('matchMedia', mockSystemTheme('light').matchMedia)
  vi.stubGlobal('scrollTo', () => Promise.resolve())
})

afterEach(() => {
  cleanup()
  vi.unstubAllGlobals()
  localStorage.clear()
  window.history.replaceState(null, '', '/')
  delete document.documentElement.dataset.theme
})
