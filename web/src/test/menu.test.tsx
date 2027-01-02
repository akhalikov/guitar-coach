import { render, screen, within } from '@testing-library/react'
import userEvent from '@testing-library/user-event'
import { beforeEach, describe, expect, it, vi } from 'vitest'
import { App } from '../App'
import dashboard from './dashboard.json'
import { json, mockFetch } from './mockFetch'
import { mockSystemTheme } from './mockSystemTheme'

const menu = () => within(screen.getByRole('navigation'))

describe('Menu', () => {
  beforeEach(() => {
    mockFetch({ 'GET /api/dashboard': () => json(200, dashboard) })
  })

  it('opens an instrument with only its own numbers and songs', async () => {
    // given
    const { container } = render(<App />)
    await screen.findByText('Where to pick up')

    // when
    await userEvent.click(menu().getByRole('link', { name: 'Acoustic' }))

    // then
    expect(await screen.findByRole('heading', { level: 1, name: 'Acoustic' })).toBeInTheDocument()
    expect(container.querySelector('.lede')).toHaveTextContent('3 Oct 2026. So far: 2 practice sessions and 0 lessons with a teacher.')
    expect(screen.getByText('Learn the chorus.')).toBeInTheDocument()
    expect(container.querySelector('[aria-current=step]')).toHaveTextContent('Second (current)')
    expect(screen.getByText('Zebra Song')).toBeInTheDocument()
    expect(screen.queryByText('Apple Song')).not.toBeInTheDocument()
  })

  it('opens the page that is in the address', async () => {
    // given
    window.history.replaceState(null, '', '/#/chord-changes')

    // when
    render(<App />)

    // then
    expect(await screen.findByRole('img', { name: '18 or more of 20 clean' })).toBeInTheDocument()
    expect(menu().getByRole('link', { current: 'page' })).toHaveTextContent('Chord changes')
  })

  it('shows the songs of every instrument on one page', async () => {
    // given
    window.history.replaceState(null, '', '/#/songs')

    // when
    render(<App />)

    // then
    expect(await screen.findByText('Zebra Song')).toBeInTheDocument()
    expect(screen.getByText('Parked. Main riff')).toBeInTheDocument()
  })

  it('hides and comes back', async () => {
    // given
    render(<App />)
    const toggle = screen.getByRole('button', { name: 'Menu', expanded: true })

    // when
    await userEvent.click(toggle)

    // then
    expect(screen.queryByRole('navigation')).not.toBeInTheDocument()
    await userEvent.click(toggle)
    expect(screen.getByRole('navigation')).toBeInTheDocument()
  })

  it('starts closed on a phone and closes after a choice', async () => {
    // given
    vi.stubGlobal('matchMedia', mockSystemTheme('light', { isNarrow: true }).matchMedia)
    render(<App />)
    expect(screen.queryByRole('navigation')).not.toBeInTheDocument()
    await userEvent.click(screen.getByRole('button', { name: 'Menu' }))

    // when
    await userEvent.click(menu().getByRole('link', { name: 'Theory' }))

    // then
    expect(await screen.findByRole('heading', { level: 1, name: 'Theory' })).toBeInTheDocument()
    expect(screen.queryByRole('navigation')).not.toBeInTheDocument()
  })

  it('logs out', async () => {
    // given
    mockFetch({ 'GET /api/dashboard': () => json(200, dashboard), 'DELETE /api/login': () => json(204) })
    render(<App />)

    // when
    await userEvent.click(screen.getByRole('button', { name: 'Log out' }))

    // then
    expect(await screen.findByRole('link', { name: 'Sign in with GitHub' })).toBeInTheDocument()
  })

  it('says so when logging out fails', async () => {
    // given
    mockFetch({ 'GET /api/dashboard': () => json(200, dashboard), 'DELETE /api/login': () => json(500) })
    render(<App />)

    // when
    await userEvent.click(screen.getByRole('button', { name: 'Log out' }))

    // then
    expect(await screen.findByRole('alert')).toHaveTextContent('Could not log out. Please try again.')
  })
})
