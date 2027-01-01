import { render, screen } from '@testing-library/react'
import userEvent from '@testing-library/user-event'
import { describe, expect, it } from 'vitest'
import { App } from '../App'
import dashboard from './dashboard.json'
import { json, mockFetch } from './mockFetch'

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

  it('asks for the password and shows the dashboard after a good one', async () => {
    // given
    let isLoggedIn = false
    mockFetch({
      'GET /api/dashboard': () => (isLoggedIn ? json(200, dashboard) : json(401, { message: 'Not logged in.' })),
      'POST /api/login': ({ init }) => {
        isLoggedIn = JSON.parse(init.body as string).password === 'right'
        return isLoggedIn ? json(204) : json(401, { message: 'Wrong password.' })
      },
    })
    render(<App />)

    // when
    await userEvent.type(await screen.findByLabelText('Password'), 'wrong')
    await userEvent.click(screen.getByRole('button', { name: 'Log in' }))

    // then
    expect(await screen.findByRole('alert')).toHaveTextContent('Wrong password.')

    // when
    await userEvent.clear(screen.getByLabelText('Password'))
    await userEvent.type(screen.getByLabelText('Password'), 'right')
    await userEvent.click(screen.getByRole('button', { name: 'Log in' }))

    // then
    expect(await screen.findByText('Where my guitar learning stands')).toBeInTheDocument()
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
