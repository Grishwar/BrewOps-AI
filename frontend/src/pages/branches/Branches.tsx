
import { useCallback, useEffect, useState } from 'react'
import axios from 'axios'
import { Building2, MapPin, RefreshCw } from 'lucide-react'
import { useAuth } from '../../context/AuthContext'

const API_URL = (
  import.meta.env.VITE_API_BASE_URL || 'http://localhost:8081'
).replace(/\/+$/, '')

interface Branch {
  id: number
  branchName: string
  branchCode: string
  address: string
  city: string
  state: string
  postalCode: string
  phoneNumber: string
  email: string
  active: boolean
  createdAt: string
}

function Branches() {
  const { token } = useAuth()

  const [branches, setBranches] = useState<Branch[]>([])
  const [loading, setLoading] = useState(true)
  const [error, setError] = useState('')

  const fetchBranches = useCallback(async () => {
    if (!token) {
      setError('Please log in again.')
      setLoading(false)
      return
    }

    try {
      setLoading(true)
      setError('')

      const response = await axios.get<Branch[]>(
        `${API_URL}/api/branches`,
        {
          headers: {
            Authorization: `Bearer ${token}`,
          },
        }
      )

      setBranches(Array.isArray(response.data) ? response.data : [])
    } catch (err) {
      console.error('Unable to load branches:', err)

      if (axios.isAxiosError(err)) {
        setError(
          err.response?.status === 403
            ? 'You do not have permission to view branches.'
            : err.response?.data?.message ||
                'Unable to load branches. Check the backend connection.'
        )
      } else {
        setError('Unable to load branches.')
      }
    } finally {
      setLoading(false)
    }
  }, [token])

  useEffect(() => {
    fetchBranches()
  }, [fetchBranches])

  return (
    <div className="space-y-6">
      <div className="flex items-center justify-between">
        <div>
          <h1 className="text-2xl font-bold text-slate-900">
            Branch Management
          </h1>
          <p className="mt-1 text-sm text-slate-500">
            Manage all your coffeehouse branches.
          </p>
        </div>

        <button
          type="button"
          onClick={fetchBranches}
          disabled={loading}
          className="flex items-center gap-2 rounded-lg border border-slate-300 bg-white px-4 py-2.5 text-sm font-medium text-slate-700 hover:bg-slate-50 disabled:opacity-60"
        >
          <RefreshCw size={17} className={loading ? 'animate-spin' : ''} />
          Refresh
        </button>
      </div>

      {error && (
        <div className="rounded-lg border border-red-200 bg-red-50 px-4 py-3 text-sm text-red-700">
          {error}
        </div>
      )}

      {loading ? (
        <div className="rounded-xl border border-slate-200 bg-white p-10 text-center text-sm text-slate-500">
          Loading branches...
        </div>
      ) : !error && branches.length === 0 ? (
        <div className="rounded-xl border border-slate-200 bg-white p-10 text-center">
          <Building2 size={35} className="mx-auto text-slate-400" />
          <p className="mt-3 font-medium text-slate-700">
            No branches found
          </p>
          <p className="mt-1 text-sm text-slate-500">
            No branch records are currently available.
          </p>
        </div>
      ) : (
        <div className="grid gap-5 md:grid-cols-2 xl:grid-cols-3">
          {branches.map((branch) => (
            <div
              key={branch.id}
              className="rounded-xl border border-slate-200 bg-white p-6 shadow-sm"
            >
              <div className="flex items-center justify-between">
                <Building2 size={25} className="text-amber-700" />

                <span
                  className={`rounded-full px-3 py-1 text-xs ${
                    branch.active
                      ? 'bg-emerald-50 text-emerald-700'
                      : 'bg-red-50 text-red-700'
                  }`}
                >
                  {branch.active ? 'Active' : 'Inactive'}
                </span>
              </div>

              <h2 className="mt-5 font-semibold text-slate-900">
                {branch.branchName}
              </h2>

              <p className="mt-2 text-xs font-medium text-slate-500">
                Branch Code: {branch.branchCode}
              </p>

              <p className="mt-3 flex items-start gap-2 text-sm text-slate-500">
                <MapPin size={16} className="mt-0.5 shrink-0" />
                <span>
                  {branch.address}
                  <br />
                  {branch.city}
                  {branch.state ? `, ${branch.state}` : ''}
                  {branch.postalCode ? ` - ${branch.postalCode}` : ''}
                </span>
              </p>

              {branch.phoneNumber && (
                <p className="mt-3 text-sm text-slate-600">
                  Phone: {branch.phoneNumber}
                </p>
              )}

              {branch.email && (
                <p className="mt-1 break-all text-sm text-slate-600">
                  Email: {branch.email}
                </p>
              )}

              <p className="mt-4 border-t border-slate-100 pt-3 text-xs text-slate-400">
                Branch ID: {branch.id}
              </p>
            </div>
          ))}
        </div>
      )}
    </div>
  )
}

export default Branches
