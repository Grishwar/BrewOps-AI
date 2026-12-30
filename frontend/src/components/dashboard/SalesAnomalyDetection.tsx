
import { useEffect, useState } from 'react'
import axios from 'axios'
import {
  AlertCircle,
  AlertTriangle,
  CheckCircle2,
  Info,
  Loader2,
  ShieldAlert,
  TrendingDown,
  TrendingUp,
} from 'lucide-react'

const API_BASE_URL =
  import.meta.env.VITE_API_BASE_URL || 'http://localhost:8081'

interface AnomalyResult {
  date: string
  revenue: number
  anomaly_score: number
  is_anomaly: boolean
  anomaly_type: 'HIGH_REVENUE' | 'LOW_REVENUE' | 'NORMAL'
}

interface AnomalyResponse {
  model_name: string
  history_days: number
  total_observations: number
  total_anomalies: number
  data_quality: 'SUFFICIENT' | 'INSUFFICIENT_DATA'
  results: AnomalyResult[]
  message: string
}

interface BranchAssignment {
  branchId: number
  branchName: string
  active: boolean
}

const formatCurrency = (value: number) =>
  new Intl.NumberFormat('en-IN', {
    style: 'currency',
    currency: 'INR',
    maximumFractionDigits: 2,
  }).format(value)

function SalesAnomalyDetection() {
  const [data, setData] = useState<AnomalyResponse | null>(null)
  const [loading, setLoading] = useState(true)
  const [error, setError] = useState('')

  useEffect(() => {
    let cancelled = false

    const loadAnomalies = async () => {
      try {
        setLoading(true)
        setError('')

        const token = localStorage.getItem('brewops_token')
        const storedUser = localStorage.getItem('brewops_user')

        if (!token) {
          throw new Error('Authentication required. Please log in again.')
        }

        let userRole = ''

        try {
          userRole = storedUser
            ? JSON.parse(storedUser).role ?? ''
            : ''
        } catch {
          userRole = ''
        }

        const api = axios.create({
          baseURL: API_BASE_URL,
          headers: {
            Authorization: `Bearer ${token}`,
            'Content-Type': 'application/json',
          },
        })

        let endpoint = ''

        if (
          userRole === 'SUPER_ADMIN' ||
          userRole === 'BUSINESS_ANALYST'
        ) {
          endpoint = '/api/ai/anomalies/sales/global'
        } else if (
          userRole === 'BRANCH_MANAGER' ||
          userRole === 'STAFF'
        ) {
          const assignmentResponse = await api.get(
            '/api/branch-staff/my-assignments'
          )

          const assignments: BranchAssignment[] = assignmentResponse.data

          if (!Array.isArray(assignments)) {
            throw new Error('Unable to retrieve branch assignments.')
          }

          const assignment = assignments.find(
            (item) => item.active === true
          )

          if (!assignment) {
            throw new Error('No active branch assignment found.')
          }

          const branchId = Number(assignment.branchId)

          if (!Number.isInteger(branchId) || branchId <= 0) {
            throw new Error('Invalid branch assignment.')
          }

          endpoint = `/api/ai/anomalies/sales/branch/${branchId}`
        } else {
          throw new Error(
            'You do not have permission to view sales anomaly detection.'
          )
        }

        const response = await api.get(endpoint, {
          params: {
            historyDays: 90,
          },
        })

        if (!cancelled) {
          setData(response.data)
        }
      } catch (err) {
        console.error('Sales anomaly detection error:', err)

        if (!cancelled) {
          if (axios.isAxiosError(err) && err.response?.status === 401) {
            setError('Your session has expired. Please log in again.')
          } else if (
            axios.isAxiosError(err) &&
            err.response?.status === 403
          ) {
            setError('You do not have permission to access this information.')
          } else if (err instanceof Error) {
            setError(err.message)
          } else {
            setError('Unable to load sales anomaly detection results.')
          }
        }
      } finally {
        if (!cancelled) {
          setLoading(false)
        }
      }
    }

    loadAnomalies()

    return () => {
      cancelled = true
    }
  }, [])

  if (loading) {
    return (
      <div className="flex min-h-48 items-center justify-center gap-3 rounded-xl border bg-white text-slate-500">
        <Loader2 size={22} className="animate-spin" />
        Analyzing sales patterns...
      </div>
    )
  }

  if (error) {
    return (
      <div className="rounded-xl border border-red-200 bg-red-50 p-5">
        <div className="flex items-center gap-2 font-semibold text-red-700">
          <AlertCircle size={20} />
          Sales Anomaly Detection
        </div>
        <p className="mt-2 text-sm text-red-600">{error}</p>
      </div>
    )
  }

  if (!data) return null

  return (
    <section className="space-y-5 rounded-xl border bg-white p-6">
      <div className="flex flex-col justify-between gap-3 sm:flex-row sm:items-center">
        <div className="flex items-center gap-3">
          <div className="rounded-lg bg-purple-100 p-3 text-purple-700">
            <ShieldAlert size={23} />
          </div>

          <div>
            <h2 className="font-semibold text-slate-900">
              AI Sales Anomaly Detection
            </h2>
            <p className="text-sm text-slate-500">
              Identify unusual revenue patterns using machine learning.
            </p>
          </div>
        </div>

        <span className="w-fit rounded-full bg-purple-50 px-3 py-1 text-xs font-semibold text-purple-700">
          {data.model_name}
        </span>
      </div>

      <div className="grid gap-4 sm:grid-cols-3">
        <div className="rounded-lg border bg-slate-50 p-4">
          <p className="text-sm text-slate-500">Observations</p>
          <p className="mt-2 text-2xl font-bold text-slate-900">
            {data.total_observations}
          </p>
        </div>

        <div className="rounded-lg border bg-slate-50 p-4">
          <p className="text-sm text-slate-500">Detected Anomalies</p>
          <p className="mt-2 text-2xl font-bold text-slate-900">
            {data.total_anomalies}
          </p>
        </div>

        <div className="rounded-lg border bg-slate-50 p-4">
          <p className="text-sm text-slate-500">Analysis Period</p>
          <p className="mt-2 text-2xl font-bold text-slate-900">
            {data.history_days} days
          </p>
        </div>
      </div>

      {data.data_quality === 'INSUFFICIENT_DATA' ? (
        <div className="rounded-lg border border-amber-200 bg-amber-50 p-5">
          <div className="flex items-center gap-2 font-semibold text-amber-800">
            <Info size={20} />
            More sales data required
          </div>

          <p className="mt-2 text-sm text-amber-700">
            {data.message}
          </p>

          <p className="mt-2 text-xs text-amber-700">
            The system will not generate anomaly predictions until sufficient
            recorded observations are available.
          </p>
        </div>
      ) : (
        <>
          <div
            className={`rounded-lg border p-4 ${
              data.total_anomalies > 0
                ? 'border-red-200 bg-red-50'
                : 'border-emerald-200 bg-emerald-50'
            }`}
          >
            <div className="flex items-center gap-2 font-semibold">
              {data.total_anomalies > 0 ? (
                <AlertTriangle size={20} className="text-red-600" />
              ) : (
                <CheckCircle2 size={20} className="text-emerald-600" />
              )}

              <span
                className={
                  data.total_anomalies > 0
                    ? 'text-red-800'
                    : 'text-emerald-800'
                }
              >
                {data.total_anomalies > 0
                  ? 'Unusual sales patterns detected'
                  : 'No unusual sales patterns detected'}
              </span>
            </div>

            <p className="mt-2 text-sm text-slate-600">
              {data.message}
            </p>
          </div>

          {data.results.filter((item) => item.is_anomaly).length > 0 && (
            <div className="overflow-x-auto">
              <h3 className="mb-3 font-semibold text-slate-800">
                Detected Anomaly Details
              </h3>

              <table className="w-full text-left text-sm">
                <thead>
                  <tr className="border-b bg-slate-50 text-slate-600">
                    <th className="px-4 py-3">Date</th>
                    <th className="px-4 py-3">Revenue</th>
                    <th className="px-4 py-3">Anomaly Type</th>
                    <th className="px-4 py-3">Score</th>
                  </tr>
                </thead>

                <tbody>
                  {data.results
                    .filter((item) => item.is_anomaly)
                    .map((item) => (
                      <tr key={item.date} className="border-b last:border-0">
                        <td className="px-4 py-3">{item.date}</td>

                        <td className="px-4 py-3 font-semibold">
                          {formatCurrency(Number(item.revenue))}
                        </td>

                        <td className="px-4 py-3">
                          <span
                            className={`inline-flex items-center gap-1 rounded-full px-2 py-1 text-xs font-semibold ${
                              item.anomaly_type === 'HIGH_REVENUE'
                                ? 'bg-emerald-100 text-emerald-700'
                                : 'bg-red-100 text-red-700'
                            }`}
                          >
                            {item.anomaly_type === 'HIGH_REVENUE' ? (
                              <TrendingUp size={13} />
                            ) : (
                              <TrendingDown size={13} />
                            )}
                            {item.anomaly_type.replace('_', ' ')}
                          </span>
                        </td>

                        <td className="px-4 py-3">
                          {Number(item.anomaly_score).toFixed(4)}
                        </td>
                      </tr>
                    ))}
                </tbody>
              </table>
            </div>
          )}
        </>
      )}

      <p className="text-xs text-slate-400">
        Analysis uses recorded daily revenue observations from PostgreSQL.
        Model: Isolation Forest. Minimum required observations: 14.
      </p>
    </section>
  )
}

export default SalesAnomalyDetection
