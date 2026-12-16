import { useEffect, useRef, useState, type FormEvent } from 'react'
import { useNavigate } from 'react-router-dom'
import type { OpenLoginOptions } from '../context/AuthDialogContext.ts'
import { useAuth } from '../hooks/useAuth.ts'
import { DEMO_ACCOUNTS, DEMO_PASSWORD } from '../mocks/data.ts'
import { getErrorMessage } from '../services/apiClient.ts'
import * as authService from '../services/authService.ts'
import type { AuthUser } from '../types/user.ts'
import { EMAIL_PATTERN, validateRegister, type RegisterValues } from '../utils/validation.ts'
import FormField from './FormField.tsx'
import Modal from './Modal.tsx'
import PasswordInput from './PasswordInput.tsx'
import Spinner from './Spinner.tsx'
import './AuthDialog.css'

export type AuthView = 'login' | 'register'
type Screen = AuthView | 'login-success' | 'register-success'

interface AuthDialogProps {
  initialView: AuthView
  options: OpenLoginOptions
  onClose: () => void
}

const TITLES: Record<Screen, string> = {
  login: 'Login',
  register: 'Create account',
  'login-success': 'Login successful',
  'register-success': 'Registration successful',
}
/** How long the "Login successful" screen stays before closing by itself. */
export const LOGIN_SUCCESS_MS = 1500

/** Login and Register in one dialog, opened from anywhere with useAuthDialog(). */
function AuthDialog({ initialView, options, onClose }: AuthDialogProps) {
  const [screen, setScreen] = useState<Screen>(initialView)
  const [email, setEmail] = useState(options.email ?? '')
  const [registeredName, setRegisteredName] = useState('')
  const [loggedInUser, setLoggedInUser] = useState<AuthUser | null>(null)
  const { login } = useAuth()
  const navigate = useNavigate()
  const finished = useRef(false)

  /** After login: close, then go where the user's role belongs. */
  function finishLogin(user: AuthUser) {
    if (finished.current) return
    finished.current = true
    onClose()
    if (user.role === 'ORGANISER') navigate('/organiser')
    else if (user.role === 'ADMIN') navigate('/admin')
    else if (options.redirectTo) navigate(options.redirectTo)
    options.onSuccess?.(user)
  }

  const finishRef = useRef(finishLogin)
  useEffect(() => {
    finishRef.current = finishLogin
  })

  useEffect(() => {
    if (screen !== 'login-success' || !loggedInUser) return
    const timer = setTimeout(() => finishRef.current(loggedInUser), LOGIN_SUCCESS_MS)
    return () => clearTimeout(timer)
  }, [screen, loggedInUser])

  const closeDialog = () => {
    if (screen === 'login-success' && loggedInUser) finishLogin(loggedInUser)
    else onClose()
  }

  return (
    <Modal title={TITLES[screen]} onClose={closeDialog} size="sm">
      {screen === 'login' && (
        <LoginForm
          email={email}
          onEmailChange={setEmail}
          onSwitch={() => setScreen('register')}
          onSuccess={(user) => {
            login(user)
            setLoggedInUser(user)
            setScreen('login-success')
          }}
        />
      )}
      {screen === 'register' && (
        <RegisterForm
          onSwitch={() => setScreen('login')}
          onSuccess={(user) => {
            setRegisteredName(user.name)
            setEmail(user.email)
            setScreen('register-success')
          }}
        />
      )}
      {screen === 'register-success' && (
        <div className="auth-success">
          <div className="auth-success-icon" aria-hidden="true">
            ✓
          </div>
          <h3>Registration successful 🎉</h3>
          <p className="muted">Welcome, {registeredName}! Your account has been created.</p>
          <button type="button" className="btn btn-primary btn-block" onClick={() => setScreen('login')} data-autofocus>
            Login now
          </button>
        </div>
      )}
      {screen === 'login-success' && loggedInUser && (
        <div className="auth-success">
          <div className="auth-success-icon" aria-hidden="true">
            ✓
          </div>
          <h3>Welcome back, {loggedInUser.name}!</h3>
          <p className="muted">You are now logged in.</p>
          <button type="button" className="btn btn-primary btn-block" onClick={() => finishLogin(loggedInUser)} data-autofocus>
            OK
          </button>
        </div>
      )}
    </Modal>
  )
}

interface LoginFormProps {
  email: string
  onEmailChange: (email: string) => void
  onSwitch: () => void
  onSuccess: (user: AuthUser) => void
}

function LoginForm({ email, onEmailChange, onSwitch, onSuccess }: LoginFormProps) {
  const [password, setPassword] = useState('')
  const [errors, setErrors] = useState<{ email?: string; password?: string }>({})
  const [formError, setFormError] = useState('')
  const [busy, setBusy] = useState(false)

  async function submit(e: FormEvent) {
    e.preventDefault()
    const next: typeof errors = {}
    if (!email.trim()) next.email = 'Email is required'
    else if (!EMAIL_PATTERN.test(email.trim())) next.email = 'Enter a valid email'
    if (!password) next.password = 'Password is required'
    setErrors(next)
    setFormError('')
    if (Object.keys(next).length > 0) return
    setBusy(true)
    try {
      onSuccess(await authService.login({ email, password }))
    } catch (err) {
      setFormError(getErrorMessage(err))
      setBusy(false)
    }
  }

  return (
    <form onSubmit={submit} noValidate>
      <p className="muted auth-intro">Log in to book tickets and manage your events.</p>
      {formError && (
        <div className="alert alert-error" role="alert">
          {formError}
        </div>
      )}
      <FormField label="Email" error={errors.email}>
        <input
          type="email"
          autoComplete="email"
          value={email}
          onChange={(e) => onEmailChange(e.target.value)}
          data-autofocus={!email || undefined}
        />
      </FormField>
      <FormField label="Password" error={errors.password}>
        <PasswordInput
          autoComplete="current-password"
          value={password}
          onChange={(e) => setPassword(e.target.value)}
          data-autofocus={email ? true : undefined}
        />
      </FormField>
      <button type="submit" className="btn btn-primary btn-block" disabled={busy}>
        {busy && <Spinner />}
        {busy ? 'Logging in…' : 'Login'}
      </button>

      <div className="demo-box">
        <span className="demo-title">Demo accounts (password {DEMO_PASSWORD})</span>
        <div className="demo-buttons">
          {DEMO_ACCOUNTS.map((a) => (
            <button
              key={a.email}
              type="button"
              className="btn btn-outline btn-sm"
              onClick={() => {
                onEmailChange(a.email)
                setPassword(DEMO_PASSWORD)
                setErrors({})
                setFormError('')
              }}
            >
              {a.label}
            </button>
          ))}
        </div>
      </div>

      <p className="auth-switch">
        New here?{' '}
        <button type="button" className="link-btn" onClick={onSwitch}>
          Create an account
        </button>
      </p>
    </form>
  )
}

interface RegisterFormProps {
  onSwitch: () => void
  onSuccess: (user: AuthUser) => void
}

function RegisterForm({ onSwitch, onSuccess }: RegisterFormProps) {
  const [values, setValues] = useState<RegisterValues>({ name: '', email: '', password: '', confirm: '' })
  const [errors, setErrors] = useState<Partial<Record<keyof RegisterValues, string>>>({})
  const [formError, setFormError] = useState('')
  const [busy, setBusy] = useState(false)

  const set = (field: keyof RegisterValues) => (e: { target: { value: string } }) =>
    setValues((v) => ({ ...v, [field]: e.target.value }))

  async function submit(e: FormEvent) {
    e.preventDefault()
    const next = validateRegister(values)
    setErrors(next)
    setFormError('')
    if (Object.keys(next).length > 0) return
    setBusy(true)
    try {
      onSuccess(await authService.register({ name: values.name, email: values.email, password: values.password }))
    } catch (err) {
      setFormError(getErrorMessage(err))
      setBusy(false)
    }
  }

  return (
    <form onSubmit={submit} noValidate>
      <p className="muted auth-intro">Create a free account to start booking events.</p>
      {formError && (
        <div className="alert alert-error" role="alert">
          {formError}
        </div>
      )}
      <FormField label="Name" error={errors.name}>
        <input autoComplete="name" value={values.name} onChange={set('name')} data-autofocus />
      </FormField>
      <FormField label="Email" error={errors.email}>
        <input type="email" autoComplete="email" value={values.email} onChange={set('email')} />
      </FormField>
      <FormField label="Password" error={errors.password} hint="At least 8 characters with 1 number">
        <PasswordInput autoComplete="new-password" value={values.password} onChange={set('password')} />
      </FormField>
      <FormField label="Confirm password" error={errors.confirm}>
        <PasswordInput autoComplete="new-password" value={values.confirm} onChange={set('confirm')} />
      </FormField>
      <button type="submit" className="btn btn-primary btn-block" disabled={busy}>
        {busy && <Spinner />}
        {busy ? 'Creating account…' : 'Create account'}
      </button>
      <p className="auth-switch">
        Already have an account?{' '}
        <button type="button" className="link-btn" onClick={onSwitch}>
          Login
        </button>
      </p>
    </form>
  )
}

export default AuthDialog
