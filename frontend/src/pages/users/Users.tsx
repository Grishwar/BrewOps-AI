
import { useCallback, useEffect, useState, type FormEvent } from 'react'
import {
  Users,
  Plus,
  ShieldCheck,
  RefreshCw,
  UserX,
  UserCheck,
  KeyRound,
  X,
  Search,
  LockKeyhole,
  Eye,
  EyeOff,
} from 'lucide-react'

interface UserRecord {
  id: number
  name: string
  email: string
  role: string
  active: boolean
}

interface CreateUserForm {
  name: string
  email: string
  password: string
  role: string
}

const API_URL = 'http://localhost:8081/api/users'

const emptyForm: CreateUserForm = {
  name: '',
  email: '',
  password: '',
  role: 'BRANCH_MANAGER',
}

function UsersPage() {
  const [users, setUsers] = useState<UserRecord[]>([])
  const [loading, setLoading] = useState(true)
  const [submitting, setSubmitting] = useState(false)
  const [showForm, setShowForm] = useState(false)
  const [search, setSearch] = useState('')
  const [form, setForm] = useState<CreateUserForm>(emptyForm)
  const [message, setMessage] = useState('')
  const [error, setError] = useState('')

  const [resetUser, setResetUser] = useState<UserRecord | null>(null)
  const [newPassword, setNewPassword] = useState('')
  const [confirmPassword, setConfirmPassword] = useState('')
  const [showPassword, setShowPassword] = useState(false)
  const [resetting, setResetting] = useState(false)

  const token = localStorage.getItem('brewops_token')

  const getHeaders = (): HeadersInit => ({
    'Content-Type': 'application/json',
    ...(token ? { Authorization: `Bearer ${token}` } : {}),
  })

  const fetchUsers = useCallback(async () => {
    setLoading(true)
    setError('')

    try {
      const response = await fetch(API_URL, {
        method: 'GET',
        headers: getHeaders(),
      })

      if (!response.ok) {
        throw new Error(
          response.status === 401 || response.status === 403
            ? 'Access denied. Please log in as SUPER_ADMIN.'
            : 'Unable to fetch users.'
        )
      }

      const data: UserRecord[] = await response.json()
      setUsers(data)
    } catch (err) {
      setError(err instanceof Error ? err.message : 'Something went wrong.')
    } finally {
      setLoading(false)
    }
  }, [])

  useEffect(() => {
    fetchUsers()
  }, [fetchUsers])

  const handleCreateUser = async (e: FormEvent<HTMLFormElement>) => {
    e.preventDefault()
    setSubmitting(true)
    setError('')
    setMessage('')

    try {
      const response = await fetch(API_URL, {
        method: 'POST',
        headers: getHeaders(),
        body: JSON.stringify(form),
      })

      const data = await response.json().catch(() => null)

      if (!response.ok) {
        throw new Error(
          data?.message || data?.detail || 'Unable to create user.'
        )
      }

      setMessage(`User ${data.name} created successfully.`)
      setForm(emptyForm)
      setShowForm(false)
      await fetchUsers()
    } catch (err) {
      setError(err instanceof Error ? err.message : 'Something went wrong.')
    } finally {
      setSubmitting(false)
    }
  }

  const handleUserAction = async (
    userId: number,
    action: 'deactivate' | 'reactivate' | 'revoke-tokens'
  ) => {
    const confirmation = window.confirm(
      action === 'deactivate'
        ? 'Are you sure you want to deactivate this user?'
        : action === 'reactivate'
          ? 'Reactivate this user account?'
          : 'Revoke all existing tokens for this user?'
    )

    if (!confirmation) return

    setError('')
    setMessage('')

    try {
      const response = await fetch(`${API_URL}/${userId}/${action}`, {
        method: 'PUT',
        headers: getHeaders(),
      })

      const data = await response.json().catch(() => null)

      if (!response.ok) {
        throw new Error(data?.message || `Unable to ${action}.`)
      }

      setMessage(data?.message || 'Action completed successfully.')
      await fetchUsers()
    } catch (err) {
      setError(err instanceof Error ? err.message : 'Something went wrong.')
    }
  }

  const openResetDialog = (user: UserRecord) => {
    setResetUser(user)
    setNewPassword('')
    setConfirmPassword('')
    setShowPassword(false)
    setError('')
    setMessage('')
  }

  const closeResetDialog = () => {
    if (resetting) return

    setResetUser(null)
    setNewPassword('')
    setConfirmPassword('')
    setShowPassword(false)
  }

  const handleResetPassword = async (e: FormEvent<HTMLFormElement>) => {
    e.preventDefault()

    if (!resetUser) return

    setError('')
    setMessage('')

    if (newPassword.length < 8 || newPassword.length > 72) {
      setError('Password must contain between 8 and 72 characters.')
      return
    }

    if (newPassword !== confirmPassword) {
      setError('Passwords do not match.')
      return
    }

    if (!window.confirm(
      `Reset the password for ${resetUser.email}? Their existing login sessions will be revoked.`
    )) {
      return
    }

    setResetting(true)

    try {
      const response = await fetch(
        `${API_URL}/${resetUser.id}/reset-password`,
        {
          method: 'PUT',
          headers: getHeaders(),
          body: JSON.stringify({
            newPassword,
          }),
        }
      )

      const data = await response.json().catch(() => null)

      if (!response.ok) {
        throw new Error(
          data?.message ||
          data?.detail ||
          'Unable to reset user password.'
        )
      }

      setMessage(
        `Password reset successfully for ${resetUser.email}. Existing sessions have been revoked.`
      )

      setResetUser(null)
      setNewPassword('')
      setConfirmPassword('')
      await fetchUsers()
    } catch (err) {
      setError(err instanceof Error ? err.message : 'Something went wrong.')
    } finally {
      setResetting(false)
    }
  }

  const filteredUsers = users.filter((user) => {
    const query = search.toLowerCase()

    return (
      user.name.toLowerCase().includes(query) ||
      user.email.toLowerCase().includes(query) ||
      user.role.toLowerCase().includes(query)
    )
  })

  const activeCount = users.filter((user) => user.active).length
  const inactiveCount = users.length - activeCount

  return (
    <div className="space-y-6">

      {/* Header */}
      <div className="flex flex-wrap items-center justify-between gap-4">
        <div>
          <h1 className="text-2xl font-bold text-slate-900">
            User Management
          </h1>
          <p className="mt-1 text-sm text-slate-500">
            Manage platform users, roles and account permissions.
          </p>
        </div>

        <div className="flex gap-2">
          <button
            onClick={fetchUsers}
            disabled={loading}
            className="flex items-center gap-2 rounded-lg border px-4 py-2.5 text-sm hover:bg-slate-50"
          >
            <RefreshCw size={17} />
            Refresh
          </button>

          <button
            onClick={() => {
              setError('')
              setShowForm(true)
            }}
            className="flex items-center gap-2 rounded-lg bg-amber-800 px-4 py-2.5 text-sm text-white hover:bg-amber-900"
          >
            <Plus size={18} />
            Add User
          </button>
        </div>
      </div>

      {/* Feedback */}
      {message && (
        <div className="rounded-lg border border-emerald-200 bg-emerald-50 p-3 text-sm text-emerald-700">
          {message}
        </div>
      )}

      {error && !resetUser && (
        <div className="rounded-lg border border-red-200 bg-red-50 p-3 text-sm text-red-700">
          {error}
        </div>
      )}

      {/* Statistics */}
      <div className="grid gap-4 sm:grid-cols-3">
        <div className="rounded-xl border bg-white p-5">
          <div className="flex items-center gap-3">
            <Users className="text-amber-700" />
            <div>
              <p className="text-sm text-slate-500">Total Users</p>
              <h2 className="text-2xl font-bold">{users.length}</h2>
            </div>
          </div>
        </div>

        <div className="rounded-xl border bg-white p-5">
          <div className="flex items-center gap-3">
            <UserCheck className="text-emerald-600" />
            <div>
              <p className="text-sm text-slate-500">Active Users</p>
              <h2 className="text-2xl font-bold text-emerald-700">
                {activeCount}
              </h2>
            </div>
          </div>
        </div>

        <div className="rounded-xl border bg-white p-5">
          <div className="flex items-center gap-3">
            <UserX className="text-red-600" />
            <div>
              <p className="text-sm text-slate-500">Inactive Users</p>
              <h2 className="text-2xl font-bold text-red-600">
                {inactiveCount}
              </h2>
            </div>
          </div>
        </div>
      </div>

      {/* Create User Form */}
      {showForm && (
        <div className="rounded-xl border bg-white p-6 shadow-sm">
          <div className="mb-5 flex items-center justify-between">
            <h2 className="text-lg font-semibold text-slate-900">
              Create New User
            </h2>

            <button
              onClick={() => setShowForm(false)}
              className="rounded-lg p-2 hover:bg-slate-100"
            >
              <X size={20} />
            </button>
          </div>

          <form onSubmit={handleCreateUser} className="space-y-4">
            <div className="grid gap-4 md:grid-cols-2">
              <div>
                <label className="mb-1 block text-sm font-medium">
                  Full Name
                </label>
                <input
                  required
                  maxLength={100}
                  value={form.name}
                  onChange={(e) =>
                    setForm({ ...form, name: e.target.value })
                  }
                  placeholder="Enter full name"
                  className="w-full rounded-lg border px-3 py-2.5 outline-none focus:border-amber-700"
                />
              </div>

              <div>
                <label className="mb-1 block text-sm font-medium">
                  Email Address
                </label>
                <input
                  required
                  type="email"
                  maxLength={150}
                  value={form.email}
                  onChange={(e) =>
                    setForm({ ...form, email: e.target.value })
                  }
                  placeholder="user@example.com"
                  className="w-full rounded-lg border px-3 py-2.5 outline-none focus:border-amber-700"
                />
              </div>

              <div>
                <label className="mb-1 block text-sm font-medium">
                  Password
                </label>
                <input
                  required
                  type="password"
                  minLength={8}
                  maxLength={72}
                  value={form.password}
                  onChange={(e) =>
                    setForm({ ...form, password: e.target.value })
                  }
                  placeholder="Minimum 8 characters"
                  className="w-full rounded-lg border px-3 py-2.5 outline-none focus:border-amber-700"
                />
              </div>

              <div>
                <label className="mb-1 block text-sm font-medium">
                  User Role
                </label>
                <select
                  value={form.role}
                  onChange={(e) =>
                    setForm({ ...form, role: e.target.value })
                  }
                  className="w-full rounded-lg border px-3 py-2.5 outline-none focus:border-amber-700"
                >
                  <option value="BRANCH_MANAGER">Branch Manager</option>
                  <option value="STAFF">Staff / Barista</option>
                  <option value="BUSINESS_ANALYST">Business Analyst</option>
                  <option value="SUPER_ADMIN">Super Admin</option>
                </select>
              </div>
            </div>

            <div className="flex flex-wrap gap-3">
              <button
                type="submit"
                disabled={submitting}
                className="rounded-lg bg-amber-800 px-5 py-2.5 text-sm text-white hover:bg-amber-900 disabled:opacity-50"
              >
                {submitting ? 'Creating...' : 'Create User'}
              </button>

              <button
                type="button"
                onClick={() => setShowForm(false)}
                className="rounded-lg border px-5 py-2.5 text-sm hover:bg-slate-50"
              >
                Cancel
              </button>
            </div>
          </form>
        </div>
      )}

      {/* Search */}
      <div className="flex items-center gap-3 rounded-lg border bg-white px-4 py-3">
        <Search size={18} className="text-slate-400" />
        <input
          value={search}
          onChange={(e) => setSearch(e.target.value)}
          placeholder="Search by name, email or role..."
          className="w-full outline-none text-sm"
        />
      </div>

      {/* Users Table */}
      <div className="overflow-x-auto rounded-xl border bg-white">
        <table className="w-full text-left text-sm">
          <thead className="bg-slate-50 text-slate-500">
            <tr>
              <th className="p-4">User</th>
              <th className="p-4">Email</th>
              <th className="p-4">Role</th>
              <th className="p-4">Status</th>
              <th className="p-4">Actions</th>
            </tr>
          </thead>

          <tbody>
            {loading ? (
              <tr>
                <td colSpan={5} className="p-8 text-center text-slate-500">
                  Loading users...
                </td>
              </tr>
            ) : filteredUsers.length === 0 ? (
              <tr>
                <td colSpan={5} className="p-8 text-center text-slate-500">
                  No users found.
                </td>
              </tr>
            ) : (
              filteredUsers.map((user) => (
                <tr key={user.id} className="border-t border-slate-100">
                  <td className="p-4 font-medium text-slate-900">
                    {user.name}
                    <p className="mt-1 text-xs text-slate-400">
                      ID: {user.id}
                    </p>
                  </td>

                  <td className="p-4 text-slate-600">
                    {user.email}
                  </td>

                  <td className="p-4">
                    <span className="flex items-center gap-2">
                      <ShieldCheck size={16} className="text-amber-700" />
                      {user.role.replaceAll('_', ' ')}
                    </span>
                  </td>

                  <td className="p-4">
                    <span
                      className={`rounded-full px-3 py-1 text-xs ${
                        user.active
                          ? 'bg-emerald-50 text-emerald-700'
                          : 'bg-slate-100 text-slate-500'
                      }`}
                    >
                      {user.active ? 'Active' : 'Inactive'}
                    </span>
                  </td>

                  <td className="p-4">
                    <div className="flex flex-wrap gap-2">
                      {user.active ? (
                        <button
                          onClick={() =>
                            handleUserAction(user.id, 'deactivate')
                          }
                          title="Deactivate user"
                          className="rounded-lg border border-red-200 p-2 text-red-600 hover:bg-red-50"
                        >
                          <UserX size={16} />
                        </button>
                      ) : (
                        <button
                          onClick={() =>
                            handleUserAction(user.id, 'reactivate')
                          }
                          title="Reactivate user"
                          className="rounded-lg border border-emerald-200 p-2 text-emerald-600 hover:bg-emerald-50"
                        >
                          <UserCheck size={16} />
                        </button>
                      )}

                      <button
                        onClick={() =>
                          handleUserAction(user.id, 'revoke-tokens')
                        }
                        title="Revoke tokens"
                        className="rounded-lg border border-amber-200 p-2 text-amber-700 hover:bg-amber-50"
                      >
                        <KeyRound size={16} />
                      </button>

                      <button
                        onClick={() => openResetDialog(user)}
                        title="Reset password"
                        className="rounded-lg border border-blue-200 p-2 text-blue-700 hover:bg-blue-50"
                      >
                        <LockKeyhole size={16} />
                      </button>
                    </div>
                  </td>
                </tr>
              ))
            )}
          </tbody>
        </table>
      </div>

      <p className="text-xs text-slate-400">
        Showing {filteredUsers.length} of {users.length} users
      </p>

      {/* Reset Password Dialog */}
      {resetUser && (
        <div className="fixed inset-0 z-50 flex items-center justify-center bg-black/50 p-4">
          <div className="w-full max-w-md rounded-xl bg-white p-6 shadow-xl">
            <div className="mb-5 flex items-center justify-between">
              <div>
                <h2 className="text-xl font-bold text-slate-900">
                  Reset Password
                </h2>
                <p className="mt-1 text-sm text-slate-500">
                  {resetUser.name} · {resetUser.email}
                </p>
              </div>

              <button
                type="button"
                onClick={closeResetDialog}
                disabled={resetting}
                className="rounded-lg p-2 hover:bg-slate-100"
              >
                <X size={20} />
              </button>
            </div>

            <form onSubmit={handleResetPassword} className="space-y-4">
              <div>
                <label className="mb-1 block text-sm font-medium text-slate-700">
                  New Password
                </label>

                <div className="relative">
                  <input
                    required
                    type={showPassword ? 'text' : 'password'}
                    minLength={8}
                    maxLength={72}
                    autoComplete="new-password"
                    value={newPassword}
                    onChange={(e) => setNewPassword(e.target.value)}
                    placeholder="Enter new password"
                    className="w-full rounded-lg border px-3 py-2.5 pr-11 outline-none focus:border-amber-700"
                  />

                  <button
                    type="button"
                    onClick={() => setShowPassword(!showPassword)}
                    className="absolute right-3 top-1/2 -translate-y-1/2 text-slate-500"
                    title={showPassword ? 'Hide password' : 'Show password'}
                  >
                    {showPassword ? <EyeOff size={18} /> : <Eye size={18} />}
                  </button>
                </div>
              </div>

              <div>
                <label className="mb-1 block text-sm font-medium text-slate-700">
                  Confirm New Password
                </label>

                <input
                  required
                  type={showPassword ? 'text' : 'password'}
                  minLength={8}
                  maxLength={72}
                  autoComplete="new-password"
                  value={confirmPassword}
                  onChange={(e) => setConfirmPassword(e.target.value)}
                  placeholder="Re-enter new password"
                  className="w-full rounded-lg border px-3 py-2.5 outline-none focus:border-amber-700"
                />
              </div>

              <p className="text-xs text-slate-500">
                Password must contain 8–72 characters. Resetting it will
                revoke the user's existing login sessions.
              </p>

              {error && (
                <div className="rounded-lg border border-red-200 bg-red-50 p-3 text-sm text-red-700">
                  {error}
                </div>
              )}

              <div className="flex justify-end gap-3 pt-2">
                <button
                  type="button"
                  onClick={closeResetDialog}
                  disabled={resetting}
                  className="rounded-lg border px-4 py-2.5 text-sm hover:bg-slate-50 disabled:opacity-50"
                >
                  Cancel
                </button>

                <button
                  type="submit"
                  disabled={
                    resetting ||
                    !newPassword ||
                    !confirmPassword ||
                    newPassword !== confirmPassword
                  }
                  className="flex items-center gap-2 rounded-lg bg-amber-800 px-4 py-2.5 text-sm text-white hover:bg-amber-900 disabled:cursor-not-allowed disabled:opacity-50"
                >
                  <LockKeyhole size={16} />
                  {resetting ? 'Resetting...' : 'Reset Password'}
                </button>
              </div>
            </form>
          </div>
        </div>
      )}
    </div>
  )
}

export default UsersPage
