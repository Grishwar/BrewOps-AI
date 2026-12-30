
import { useAuth } from '../../context/AuthContext'

function CustomerProfile() {
  const { user } = useAuth()

  return (
    <section>
      <h1 className="text-3xl font-bold text-slate-900">
        My Profile
      </h1>

      <div className="mt-8 max-w-xl rounded-2xl border border-slate-200 bg-white p-6">
        <div className="space-y-5">
          <div>
            <p className="text-sm text-slate-500">Full Name</p>
            <p className="mt-1 font-semibold text-slate-900">
              {user?.name}
            </p>
          </div>

          <div>
            <p className="text-sm text-slate-500">Email Address</p>
            <p className="mt-1 font-semibold text-slate-900">
              {user?.email}
            </p>
          </div>

          <div>
            <p className="text-sm text-slate-500">Account Role</p>
            <p className="mt-1 font-semibold text-slate-900">
              {user?.role}
            </p>
          </div>
        </div>
      </div>
    </section>
  )
}

export default CustomerProfile
