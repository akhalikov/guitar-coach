import { act, render, screen } from '@testing-library/react'
import userEvent from '@testing-library/user-event'
import { describe, expect, it, vi } from 'vitest'
import { App } from '../App'
import dashboard from './dashboard.json'
import { json, mockFetch } from './mockFetch'
import { mockSystemTheme } from './mockSystemTheme'

describe('App', () => {
  it('shows every section of the dashboard', async () => {
    // given
    mockFetch({ 'GET /api/dashboard': () => json(200, dashboard) })

    // when
    const { container } = render(<App />)

    // then
    expect(await screen.findByText('20 Oct 2026', { selector: '.lede b' })).toBeInTheDocument()
    expect(container.querySelector('.lede')).toHaveTextContent('43 days ago. So far: 3 practice sessions on 2 days, and 1 lesson with a teacher.')
    expect(screen.getByText('Learn the chorus.')).toBeInTheDocument()
    expect(screen.getByRole('img', { name: '1 of 3 done' })).toBeInTheDocument()
    expect(screen.getByText('Parked. Main riff')).toBeInTheDocument()
    expect(screen.getByRole('img', { name: '18 or more of 20 clean' })).toBeInTheDocument()
    expect(container.querySelectorAll('circle.practice')).toHaveLength(2)
    expect(container.querySelectorAll('circle.lesson')).toHaveLength(1)
    expect(screen.getByText('Nothing logged')).toBeInTheDocument()
  })

  it('says so when nothing was imported yet', async () => {
    // given
    mockFetch({ 'GET /api/dashboard': () => json(200, { ...dashboard, summary: null, sessions: [], lessons: [] }) })

    // when
    render(<App />)

    // then
    expect(await screen.findByText('No practice here yet')).toBeInTheDocument()
  })

  it('offers the GitHub sign-in when nobody is logged in', async () => {
    // given
    mockFetch({ 'GET /api/dashboard': () => json(401, { message: 'Not logged in.' }) })

    // when
    render(<App />)

    // then
    expect(await screen.findByRole('link', { name: 'Sign in with GitHub' })).toHaveAttribute('href', '/api/login')
    expect(screen.queryByRole('alert')).not.toBeInTheDocument()
  })

  it('says why the sign-in did not work', async () => {
    // given
    mockFetch({ 'GET /api/dashboard': () => json(401, { message: 'Not logged in.' }) })
    window.history.replaceState(null, '', '/?login=wrong-account')

    // when
    render(<App />)

    // then
    expect(await screen.findByRole('alert')).toHaveTextContent('This GitHub account has no access to the dashboard.')
    window.history.replaceState(null, '', '/')
  })

  it('shows the server error and loads again on request', async () => {
    // given
    let isBroken = true
    mockFetch({ 'GET /api/dashboard': () => (isBroken ? json(500, { message: 'Database is down.' }) : json(200, dashboard)) })
    render(<App />)
    expect(await screen.findByRole('alert')).toHaveTextContent('Database is down.')
    isBroken = false

    // when
    await userEvent.click(screen.getByRole('button', { name: 'Try again' }))

    // then
    expect(await screen.findByText('Where my guitar learning stands')).toBeInTheDocument()
  })
})

describe('ThemeButton', () => {
  it('turns on light mode over a dark system and remembers it', async () => {
    // given
    vi.stubGlobal('matchMedia', mockSystemTheme('dark').matchMedia)
    mockFetch({ 'GET /api/dashboard': () => json(200, dashboard) })
    render(<App />)

    // when
    await userEvent.click(screen.getByRole('button', { name: 'Light mode' }))

    // then
    expect(screen.getByRole('button', { name: 'Dark mode' })).toBeInTheDocument()
    expect(document.documentElement.dataset.theme).toBe('light')
    expect(localStorage.getItem('theme')).toBe('light')
  })

  it('follows the system until a mode is chosen', async () => {
    // given
    const systemTheme = mockSystemTheme('light')
    vi.stubGlobal('matchMedia', systemTheme.matchMedia)
    mockFetch({ 'GET /api/dashboard': () => json(200, dashboard) })
    render(<App />)
    expect(screen.getByRole('button', { name: 'Dark mode' })).toBeInTheDocument()

    // when
    act(() => systemTheme.change('dark'))

    // then
    expect(screen.getByRole('button', { name: 'Light mode' })).toBeInTheDocument()
    expect(document.documentElement.dataset.theme).toBeUndefined()
  })
})
