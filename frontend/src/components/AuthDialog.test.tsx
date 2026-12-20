import { screen, waitFor, within } from '@testing-library/react'
import userEvent from '@testing-library/user-event'
import { describe, expect, it } from 'vitest'
import { DEMO_PASSWORD } from '../mocks/data.ts'
import { getDb, saveDb } from '../mocks/db.ts'
import { renderApp } from '../test/renderApp.tsx'

/** Types a seeded test account's email and password into the login form. */
async function fillLogin(user: ReturnType<typeof userEvent.setup>, dialog: HTMLElement, email: string) {
  await user.type(within(dialog).getByLabelText('Email'), email)
  await user.type(within(dialog).getByLabelText('Password'), DEMO_PASSWORD)
}

async function openDialog(name: 'Login' | 'Register') {
  const user = userEvent.setup()
  renderApp('/')
  await user.click(screen.getByRole('button', { name }))
  return { user, dialog: await screen.findByRole('dialog') }
}

describe('Login / Register dialog', () => {
  it('opens from the top bar and closes with Esc', async () => {
    const { user, dialog } = await openDialog('Login')
    expect(within(dialog).getByRole('heading', { name: 'Login' })).toBeInTheDocument()
    await user.keyboard('{Escape}')
    await waitFor(() => expect(screen.queryByRole('dialog')).not.toBeInTheDocument())
  })

  it('shows validation errors on an empty registration', async () => {
    const { user, dialog } = await openDialog('Register')
    await user.click(within(dialog).getByRole('button', { name: 'Create account' }))
    expect(within(dialog).getByText('Name is required')).toBeInTheDocument()
    expect(within(dialog).getByText('Email is required')).toBeInTheDocument()
    expect(within(dialog).getByText('Password is required')).toBeInTheDocument()
  })

  it('rejects a short password and mismatched confirmation', async () => {
    const { user, dialog } = await openDialog('Register')
    await user.type(within(dialog).getByLabelText('Name'), 'Asha')
    await user.type(within(dialog).getByLabelText('Email'), 'asha@test.com')
    await user.type(within(dialog).getByLabelText('Password'), 'short')
    await user.type(within(dialog).getByLabelText('Confirm password'), 'other')
    await user.click(within(dialog).getByRole('button', { name: 'Create account' }))
    expect(within(dialog).getByText('Use at least 8 characters with at least 1 number')).toBeInTheDocument()
    expect(within(dialog).getByText('Passwords do not match')).toBeInTheDocument()
  })

  it('registers, shows the success screen, then switches to login with the email filled', async () => {
    const { user, dialog } = await openDialog('Register')
    await user.type(within(dialog).getByLabelText('Name'), 'Asha')
    await user.type(within(dialog).getByLabelText('Email'), 'asha@test.com')
    await user.type(within(dialog).getByLabelText('Password'), 'secret123')
    await user.type(within(dialog).getByLabelText('Confirm password'), 'secret123')
    await user.click(within(dialog).getByRole('button', { name: 'Create account' }))

    expect(await within(dialog).findByText('Registration successful 🎉')).toBeInTheDocument()
    expect(within(dialog).getByText(/Welcome, Asha!/)).toBeInTheDocument()

    await user.click(within(dialog).getByRole('button', { name: 'Login now' }))
    expect(within(dialog).getByLabelText('Email')).toHaveValue('asha@test.com')
  })

  it('shows an error inside the dialog for a wrong password', async () => {
    const { user, dialog } = await openDialog('Login')
    await user.type(within(dialog).getByLabelText('Email'), 'user1@eventzone.com')
    await user.type(within(dialog).getByLabelText('Password'), 'wrong-pass1')
    await user.click(within(dialog).getByRole('button', { name: 'Login' }))
    expect(await within(dialog).findByRole('alert')).toHaveTextContent('Invalid email or password')
    expect(screen.getByRole('dialog')).toBeInTheDocument()
  })

  it('blocks login for a user the admin deactivated', async () => {
    const user = getDb().users.find((u) => u.email === 'user1@eventzone.com')!
    user.active = false
    saveDb()
    const { user: ui, dialog } = await openDialog('Login')
    await fillLogin(ui, dialog, 'user1@eventzone.com')
    await ui.click(within(dialog).getByRole('button', { name: 'Login' }))
    expect(await within(dialog).findByRole('alert')).toHaveTextContent('Your account has been deactivated')
  })

  it('shows an error when the selected role does not match the account', async () => {
    const { user, dialog } = await openDialog('Login')
    await fillLogin(user, dialog, 'org1@eventzone.com')
    await user.selectOptions(within(dialog).getByLabelText('Login as'), 'ATTENDEE')
    await user.click(within(dialog).getByRole('button', { name: 'Login' }))
    expect(await within(dialog).findByRole('alert')).toHaveTextContent('Please select the correct role.')
  })

  it('has no demo account shortcuts', async () => {
    const { dialog } = await openDialog('Login')
    expect(within(dialog).queryByText(/Demo accounts/)).not.toBeInTheDocument()
  })

  it('sends an organiser to the dashboard after login', async () => {
    const { user, dialog } = await openDialog('Login')
    await fillLogin(user, dialog, 'org1@eventzone.com')
    await user.selectOptions(within(dialog).getByLabelText('Login as'), 'ORGANISER')
    await user.click(within(dialog).getByRole('button', { name: 'Login' }))

    expect(await within(dialog).findByText('Welcome back, Arjun Events!')).toBeInTheDocument()
    await user.click(within(dialog).getByRole('button', { name: 'OK' }))
    expect(await screen.findByRole('heading', { name: 'Organiser Dashboard' })).toBeInTheDocument()
  })
})
