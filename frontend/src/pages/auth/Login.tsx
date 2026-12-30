
import { useState, type FormEvent } from 'react'
import { useLocation, useNavigate } from 'react-router-dom'
import { Eye, EyeOff, Coffee, Loader2 } from 'lucide-react'
import { useAuth } from '../../context/AuthContext'

interface LoginResponse {
  token: string
  tokenType?: string
  userId: number
  name: string
  email: string
  role: string
}

const API_URL = (
  import.meta.env.VITE_API_BASE_URL || 'http://localhost:8081'
).replace(/\/+$/, '')

function Login() {
  const navigate = useNavigate()
  const location = useLocation()
  const { setAuth } = useAuth()

  const [email, setEmail] = useState('')
  const [password, setPassword] = useState('')
  const [showPassword, setShowPassword] = useState(false)
  const [loading, setLoading] = useState(false)
  const [error, setError] = useState('')

  const handleLogin = async (event: FormEvent<HTMLFormElement>) => {
    event.preventDefault()
    setError('')

    if (!email.trim() || !password) {
      setError('Please enter your email and password.')
      return
    }

    try {
      setLoading(true)

      const response = await fetch(`${API_URL}/api/auth/login`, {
        method: 'POST',
        headers: {
          'Content-Type': 'application/json',
        },
        body: JSON.stringify({
          email: email.trim(),
          password,
        }),
      })

      const data = await response.json().catch(() => null)

      if (!response.ok) {
        if (response.status === 429) {
          throw new Error(
            'Too many login attempts. Please try again later.'
          )
        }

        throw new Error(
          data?.message ||
          data?.error ||
          'Invalid email or password.'
        )
      }

      const loginData = data as LoginResponse

      if (
        !loginData.token ||
        !loginData.userId ||
        !loginData.email ||
        !loginData.role
      ) {
        throw new Error('Invalid login response received from server.')
      }

      const loggedInUser = {
        userId: loginData.userId,
        name: loginData.name,
        email: loginData.email,
        role: loginData.role.toUpperCase(),
      }

      // Save JWT and user details in AuthContext
      setAuth(loginData.token, loggedInUser)

      // Redirect according to user role
      const requestedPath = location.state?.from?.pathname

      if (loggedInUser.role === 'CUSTOMER') {
        navigate('/customer/home', { replace: true })
      } else {
        const enterpriseRoles = [
          'SUPER_ADMIN',
          'BRANCH_MANAGER',
          'STAFF',
          'BUSINESS_ANALYST',
        ]

        if (!enterpriseRoles.includes(loggedInUser.role)) {
          setError('Your account does not have portal access.')
          return
        }

        // Use the originally requested page if available
        navigate(
          requestedPath && requestedPath !== '/login'
            ? requestedPath
            : '/dashboard',
          { replace: true }
        )
      }
    } catch (err) {
      if (err instanceof TypeError) {
        setError(
          'Unable to connect to the server. Please check whether the backend is running.'
        )
      } else {
        setError(
          err instanceof Error
            ? err.message
            : 'Something went wrong. Please try again.'
        )
      }
    } finally {
      setLoading(false)
    }
  }

  return (
    <div className="flex min-h-screen items-center justify-center bg-slate-950 px-4 py-10">

      <div className="grid w-full max-w-5xl overflow-hidden rounded-2xl bg-white shadow-2xl md:grid-cols-2">

        {/* Left Side - Branding */}
        <div className="hidden flex-col justify-between bg-gradient-to-br from-amber-950 via-stone-900 to-slate-950 p-10 text-white md:flex">

          <div>
            <div className="flex items-center gap-3">
              <div className="rounded-xl bg-amber-500 p-3">
                <Coffee size={28} className="text-white" />
              </div>

              <div>
                <h1 className="text-2xl font-bold">
                  BrewOps AI
                </h1>
                <p className="text-sm text-amber-200">
                  Coffeehouse Intelligence Platform
                </p>
              </div>
            </div>

            <div className="mt-24">
              <h2 className="text-4xl font-bold leading-tight">
                Manage smarter.
                <br />
                Serve better.
                <br />
                Grow faster.
              </h2>

              <p className="mt-6 max-w-sm text-base leading-7 text-slate-300">
                One intelligent platform for coffeehouse operations,
                inventory, orders, analytics and customer experiences.
              </p>
            </div>
          </div>

          <p className="text-sm text-slate-400">
            © 2026 BrewOps AI. All rights reserved.
          </p>
        </div>

        {/* Right Side - Login Form */}
        <div className="flex items-center justify-center px-6 py-12 sm:px-12">

          <div className="w-full max-w-md">

            <div className="mb-8 text-center md:text-left">
              <div className="mb-4 inline-flex rounded-xl bg-amber-100 p-3 md:hidden">
                <Coffee size={30} className="text-amber-800" />
              </div>

              <h2 className="text-3xl font-bold text-slate-900">
                Welcome Back
              </h2>

              <p className="mt-2 text-sm text-slate-500">
                Sign in to continue to your BrewOps AI account.
              </p>
            </div>

            <form onSubmit={handleLogin} className="space-y-5">

              {/* Email */}
              <div>
                <label
                  htmlFor="email"
                  className="mb-2 block text-sm font-medium text-slate-700"
                >
                  Email Address
                </label>

                <input
                  id="email"
                  type="email"
                  value={email}
                  onChange={(event) => setEmail(event.target.value)}
                  placeholder="Enter your email"
                  autoComplete="username"
                  required
                  disabled={loading}
                  className="w-full rounded-lg border border-slate-300 px-4 py-3 text-sm outline-none transition focus:border-amber-600 focus:ring-2 focus:ring-amber-100 disabled:bg-slate-100"
                />
              </div>

              {/* Password */}
              <div>
                <label
                  htmlFor="password"
                  className="mb-2 block text-sm font-medium text-slate-700"
                >
                  Password
                </label>

                <div className="relative">
                  <input
                    id="password"
                    type={showPassword ? 'text' : 'password'}
                    value={password}
                    onChange={(event) => setPassword(event.target.value)}
                    placeholder="Enter your password"
                    autoComplete="current-password"
                    required
                    disabled={loading}
                    className="w-full rounded-lg border border-slate-300 px-4 py-3 pr-12 text-sm outline-none transition focus:border-amber-600 focus:ring-2 focus:ring-amber-100 disabled:bg-slate-100"
                  />

                  <button
                    type="button"
                    onClick={() => setShowPassword(!showPassword)}
                    className="absolute right-4 top-1/2 -translate-y-1/2 text-slate-500 hover:text-slate-800"
                    aria-label={showPassword ? 'Hide password' : 'Show password'}
                  >
                    {showPassword ? (
                      <EyeOff size={19} />
                    ) : (
                      <Eye size={19} />
                    )}
                  </button>
                </div>
              </div>

              {/* Error Message */}
              {error && (
                <div
                  role="alert"
                  className="rounded-lg border border-red-200 bg-red-50 px-4 py-3 text-sm text-red-700"
                >
                  {error}
                </div>
              )}

              {/* Submit */}
              <button
                type="submit"
                disabled={loading}
                className="flex w-full items-center justify-center gap-2 rounded-lg bg-amber-800 px-4 py-3 font-semibold text-white transition hover:bg-amber-900 disabled:cursor-not-allowed disabled:opacity-60"
              >
                {loading ? (
                  <>
                    <Loader2 size={19} className="animate-spin" />
                    Signing in...
                  </>
                ) : (
                  'Sign In'
                )}
              </button>

            </form>

            <p className="mt-8 text-center text-xs text-slate-400">
              Secure access powered by BrewOps AI
            </p>

          </div>
        </div>
      </div>
    </div>
  )
}

export default Login
