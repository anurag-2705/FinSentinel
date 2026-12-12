
import { useState, type FormEvent } from 'react'
import { ShieldCheck } from 'lucide-react'
import api from './services/api'

interface LoginProps {
  onLogin: () => void
}

function Login({ onLogin }: LoginProps) {
  const [mode, setMode] = useState<'login' | 'register'>('login')

  const [firstName, setFirstName] = useState('')
  const [lastName, setLastName] = useState('')
  const [email, setEmail] = useState('')
  const [phoneNumber, setPhoneNumber] = useState('')
  const [password, setPassword] = useState('')

  const [loading, setLoading] = useState(false)
  const [error, setError] = useState('')
  const [success, setSuccess] = useState('')

  // LOGIN
  const handleLogin = async (event: FormEvent<HTMLFormElement>) => {
    event.preventDefault()

    try {
      setLoading(true)
      setError('')
      setSuccess('')

      const response = await api.post('/api/v1/auth/login', {
        email,
        password,
      })

      localStorage.setItem(
        'finsentinel_access_token',
        response.data.accessToken
      )

      localStorage.setItem(
        'finsentinel_user_roles',
        JSON.stringify(response.data.roles)
      )

      localStorage.setItem(
        'finsentinel_user_name',
        `${response.data.firstName} ${response.data.lastName}`
      )

      onLogin()
    } catch (err) {
      console.error('Login error:', err)

      const message = (
        err as { response?: { data?: { message?: string } } }
      )?.response?.data?.message

      setError(message || 'Login failed. Check your email and password.')
    } finally {
      setLoading(false)
    }
  }

  // RESEND VERIFICATION EMAIL
  const handleResendVerification = async () => {
    if (!email.trim()) {
      setError('Please enter your email address first.')
      return
    }

    try {
      setLoading(true)
      setError('')
      setSuccess('')

      const response = await api.post(
        '/api/v1/auth/resend-verification',
        { email: email.trim() }
      )

      setSuccess(
        response.data ||
          'If your account requires verification, a verification email will be sent.'
      )
    } catch (err) {
      console.error('Resend verification error:', err)

      const message = (
        err as { response?: { data?: { message?: string } } }
      )?.response?.data?.message

      setError(
        message ||
          'Unable to resend verification email. Please try again.'
      )
    } finally {
      setLoading(false)
    }
  }

  // REGISTER
  const handleRegister = async (event: FormEvent<HTMLFormElement>) => {
    event.preventDefault()

    try {
      setLoading(true)
      setError('')
      setSuccess('')

      await api.post('/api/v1/auth/register', {
        firstName,
        lastName,
        email,
        phoneNumber: phoneNumber || null,
        password,
      })

      setSuccess(
        'Account created successfully! Please check your email and verify your account before signing in.'
      )

      setMode('login')
      setPassword('')
      setFirstName('')
      setLastName('')
      setPhoneNumber('')
    } catch (err) {
      console.error('Registration error:', err)

      const message = (
        err as { response?: { data?: { message?: string } } }
      )?.response?.data?.message

      setError(
        message ||
          'Registration failed. Please check your details and try again.'
      )
    } finally {
      setLoading(false)
    }
  }

  // SWITCH LOGIN / REGISTER
  const switchMode = (newMode: 'login' | 'register') => {
    setMode(newMode)
    setError('')
    setSuccess('')
  }

  return (
    <div
      style={{
        minHeight: '100vh',
        display: 'flex',
        justifyContent: 'center',
        alignItems: 'center',
        background: '#0f172a',
        padding: '20px',
      }}
    >
      <form
        onSubmit={mode === 'login' ? handleLogin : handleRegister}
        style={{
          width: '100%',
          maxWidth: '420px',
          padding: '35px',
          background: '#1e293b',
          borderRadius: '14px',
          color: 'white',
        }}
      >
        {/* BRAND */}
        <div style={{ textAlign: 'center', marginBottom: '25px' }}>
          <ShieldCheck size={45} />
          <h2>FinSentinel</h2>
          <p>Secure Banking & Fraud Monitoring</p>
        </div>

        <h3 style={{ textAlign: 'center' }}>
          {mode === 'login' ? 'Sign In' : 'Create New Account'}
        </h3>

        {/* REGISTRATION FIELDS */}
        {mode === 'register' && (
          <>
            <label>First Name</label>
            <input
              type="text"
              value={firstName}
              onChange={(event) => setFirstName(event.target.value)}
              placeholder="Enter your first name"
              required
              maxLength={100}
              style={inputStyle}
            />

            <label>Last Name</label>
            <input
              type="text"
              value={lastName}
              onChange={(event) => setLastName(event.target.value)}
              placeholder="Enter your last name"
              required
              maxLength={100}
              style={inputStyle}
            />
          </>
        )}

        {/* EMAIL */}
        <label>Email Address</label>
        <input
          type="email"
          value={email}
          onChange={(event) => setEmail(event.target.value)}
          placeholder="Enter your email"
          required
          maxLength={320}
          style={inputStyle}
        />

        {/* PHONE */}
        {mode === 'register' && (
          <>
            <label>Phone Number (Optional)</label>
            <input
              type="tel"
              value={phoneNumber}
              onChange={(event) => setPhoneNumber(event.target.value)}
              placeholder="+919876543210"
              pattern="\+?[1-9]\d{7,14}"
              style={inputStyle}
            />
          </>
        )}

        {/* PASSWORD */}
        <label>Password</label>
        <input
          type="password"
          value={password}
          onChange={(event) => setPassword(event.target.value)}
          placeholder={
            mode === 'register'
              ? 'Create a password (12–72 characters)'
              : 'Enter your password'
          }
          required
          minLength={mode === 'register' ? 12 : undefined}
          maxLength={72}
          autoComplete={
            mode === 'login' ? 'current-password' : 'new-password'
          }
          style={inputStyle}
        />

        {/* ERROR MESSAGE */}
        {error && (
          <p
            style={{
              color: '#f87171',
              fontSize: '14px',
              lineHeight: '1.5',
            }}
            role="alert"
          >
            {error}
          </p>
        )}

        {/* SUCCESS MESSAGE */}
        {success && (
          <p
            style={{
              color: '#4ade80',
              fontSize: '14px',
              lineHeight: '1.5',
            }}
            role="status"
          >
            {success}
          </p>
        )}

        {/* SUBMIT */}
        <button
          type="submit"
          disabled={loading}
          style={{
            ...buttonStyle,
            opacity: loading ? 0.7 : 1,
          }}
        >
          {loading
            ? 'Please wait...'
            : mode === 'login'
              ? 'Sign In'
              : 'Create Account'}
        </button>

        {/* RESEND VERIFICATION */}
        {mode === 'login' && (
          <button
            type="button"
            onClick={handleResendVerification}
            disabled={loading}
            style={{
              ...buttonStyle,
              background: 'transparent',
              border: '1px solid #475569',
              color: '#93c5fd',
              marginTop: '10px',
              opacity: loading ? 0.7 : 1,
            }}
          >
            Resend Verification Email
          </button>
        )}

        {/* MODE SWITCH */}
        <p style={{ textAlign: 'center', marginTop: '22px' }}>
          {mode === 'login'
            ? "Don't have an account?"
            : 'Already have an account?'}
        </p>

        <button
          type="button"
          onClick={() =>
            switchMode(mode === 'login' ? 'register' : 'login')
          }
          disabled={loading}
          style={{
            ...buttonStyle,
            background: 'transparent',
            border: '1px solid #3b82f6',
            color: '#60a5fa',
            marginTop: '0',
          }}
        >
          {mode === 'login' ? 'Create New Account' : 'Back to Sign In'}
        </button>
      </form>
    </div>
  )
}

// INPUT STYLING
const inputStyle: React.CSSProperties = {
  display: 'block',
  width: '100%',
  padding: '12px',
  margin: '8px 0 18px',
  boxSizing: 'border-box',
  borderRadius: '8px',
  border: '1px solid #475569',
  background: '#334155',
  color: 'white',
}

// BUTTON STYLING
const buttonStyle: React.CSSProperties = {
  width: '100%',
  padding: '12px',
  marginTop: '15px',
  background: '#2563eb',
  color: 'white',
  border: 'none',
  borderRadius: '8px',
  cursor: 'pointer',
}

export default Login
