
import { Bell, Shield, User } from 'lucide-react'
import { useAuth } from '../../context/AuthContext'

function Settings() {
  const { user } = useAuth()

  const formattedRole = user?.role
    ? user.role
        .toLowerCase()
        .split('_')
        .map((word) => word.charAt(0).toUpperCase() + word.slice(1))
        .join(' ')
    : 'Unknown Role'

  return (
    <div className="max-w-4xl space-y-6">
      <div>
        <h1 className="text-2xl font-bold text-slate-900">
          Settings
        </h1>
        <p className="mt-1 text-sm text-slate-500">
          Manage your account and application preferences.
        </p>
      </div>

      <div className="space-y-5 rounded-xl border border-slate-200 bg-white p-6">
        <div className="flex items-center gap-3 border-b border-slate-200 pb-4">
          <User className="text-amber-700" />
          <h2 className="font-semibold text-slate-900">
            Profile Information
          </h2>
        </div>

        <div className="grid gap-5 md:grid-cols-2">
          <div>
            <label className="mb-2 block text-sm text-slate-600">
              Full Name
            </label>
            <input
              type="text"
              value={user?.name ?? ''}
              readOnly
              className="w-full rounded-lg border border-slate-200 bg-slate-50 px-4 py-3 text-sm text-slate-700 outline-none"
            />
          </div>

          <div>
            <label className="mb-2 block text-sm text-slate-600">
              Email Address
            </label>
            <input
              type="email"
              value={user?.email ?? ''}
              readOnly
              className="w-full rounded-lg border border-slate-200 bg-slate-50 px-4 py-3 text-sm text-slate-700 outline-none"
            />
          </div>

          <div>
            <label className="mb-2 block text-sm text-slate-600">
              Account Role
            </label>
            <input
              type="text"
              value={formattedRole}
              readOnly
              className="w-full rounded-lg border border-slate-200 bg-slate-50 px-4 py-3 text-sm text-slate-700 outline-none"
            />
          </div>

          <div>
            <label className="mb-2 block text-sm text-slate-600">
              User ID
            </label>
            <input
              type="text"
              value={user?.userId ?? ''}
              readOnly
              className="w-full rounded-lg border border-slate-200 bg-slate-50 px-4 py-3 text-sm text-slate-700 outline-none"
            />
          </div>
        </div>

        <div className="flex items-center gap-3 border-b border-slate-200 pb-4 pt-4">
          <Bell className="text-amber-700" />
          <h2 className="font-semibold text-slate-900">
            Notifications
          </h2>
        </div>

        <label className="flex items-center justify-between text-sm text-slate-600">
          Receive order notifications
          <input
            type="checkbox"
            defaultChecked
            className="h-4 w-4 accent-amber-800"
          />
        </label>

        <label className="flex items-center justify-between text-sm text-slate-600">
          Receive inventory alerts
          <input
            type="checkbox"
            defaultChecked
            className="h-4 w-4 accent-amber-800"
          />
        </label>

        <div className="flex items-center gap-3 border-b border-slate-200 pb-4 pt-4">
          <Shield className="text-amber-700" />
          <h2 className="font-semibold text-slate-900">
            Security
          </h2>
        </div>

        <p className="text-sm text-slate-500">
          Account security and access settings will be managed here.
        </p>
      </div>
    </div>
  )
}

export default Settings
