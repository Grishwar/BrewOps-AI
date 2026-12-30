
import { useCallback, useEffect, useState } from 'react'
import axios from 'axios'
import {
  AlertCircle,
  BarChart3,
  CheckCircle2,
  Clock3,
  Info,
  RefreshCw,
  TrendingUp,
} from 'lucide-react'
import { useAuth } from '../../context/AuthContext'

interface BranchAssignment {
  branchId: number
  branchName: string
  active: boolean
}

interface DemandHistory {
  branchId: number
  branchName: string
  productId: number
  productName: string
  date: string
  quantitySold: number
}

interface DemandCoverage {
  branchId: number
  branchName: string
  productId: number
  productName: string
  recordedDays: number
  totalQuantitySold: number
  firstRecordedDate: string
  latestRecordedDate: string
  minimumRequiredDays: number
  forecastEligible: boolean
}

interface ForecastProduct {
  branch_id: number
  branch_name: string
  product_id: number
  product_name: string
  predicted_total_demand?: number | null
  [key: string]: unknown
}

interface ForecastResponse {
  model_name?: string
  history_days?: number
  forecast_days?: number
  total_products?: number
  results?: ForecastProduct[]
  insufficient_data?: boolean
  message?: string
}

const API_URL = (
  import.meta.env.VITE_API_BASE_URL || 'http://localhost:8081'
).replace(/\/+$/, '')

const MINIMUM_RECORDED_DAYS = 14

function ProductDemandForecast() {
  const { token, user } = useAuth()

  const [coverage, setCoverage] = useState<DemandCoverage[]>([])
  const [history, setHistory] = useState<DemandHistory[]>([])
  const [forecast, setForecast] = useState<ForecastResponse | null>(null)
  const [branchName, setBranchName] = useState('')
  const [loading, setLoading] = useState(true)
  const [refreshing, setRefreshing] = useState(false)
  const [error, setError] = useState('')

  const role = user?.role

  const isGlobalUser =
    role === 'SUPER_ADMIN' || role === 'BUSINESS_ANALYST'

  const isBranchUser =
    role === 'BRANCH_MANAGER' || role === 'STAFF'

  const loadDemandData = useCallback(async () => {
    if (!token || !user) {
      setError('Please log in to view product demand forecasting.')
      setLoading(false)
      return
    }

    setLoading(true)
    setRefreshing(true)
    setError('')

    const config = {
      headers: {
        Authorization: `Bearer ${token}`,
      },
      params: {
        historyDays: 90,
      },
    }

    try {
      let scope = ''
      let selectedBranchName = 'All branches'

      if (isGlobalUser) {
        scope = 'global'
      } else if (isBranchUser) {
        const assignmentResponse =
          await axios.get<BranchAssignment[]>(
            `${API_URL}/api/branch-staff/my-assignments`,
            { headers: config.headers }
          )

        const assignment = (assignmentResponse.data ?? []).find(
          (item) => item.active
        )

        if (!assignment) {
          throw new Error('No active branch assignment was found.')
        }

        scope = `branch/${assignment.branchId}`
        selectedBranchName = assignment.branchName
      } else {
        throw new Error(
          'Your role does not have access to product demand forecasting.'
        )
      }

      const [coverageResponse, historyResponse, forecastResponse] =
        await Promise.all([
          axios.get<DemandCoverage[]>(
            `${API_URL}/api/ai/product-demand/coverage/${scope}`,
            config
          ),
          axios.get<DemandHistory[]>(
            `${API_URL}/api/ai/product-demand/${scope}`,
            config
          ),
          axios.get<ForecastResponse>(
            `${API_URL}/api/ai/product-demand/forecast/${scope}`,
            {
              ...config,
              params: {
                historyDays: 90,
                forecastDays: 7,
              },
            }
          ),
        ])

      setCoverage(coverageResponse.data ?? [])
      setHistory(historyResponse.data ?? [])
      setForecast(forecastResponse.data ?? null)
      setBranchName(selectedBranchName)
    } catch (err) {
      console.error('Product demand forecast error:', err)

      if (axios.isAxiosError(err)) {
        setError(
          err.response?.data?.message ||
            err.response?.data?.error ||
            `Unable to load product demand data. HTTP ${
              err.response?.status ?? 'error'
            }.`
        )
      } else if (err instanceof Error) {
        setError(err.message)
      } else {
        setError('Unable to load product demand data.')
      }

      setCoverage([])
      setHistory([])
      setForecast(null)
    } finally {
      setLoading(false)
      setRefreshing(false)
    }
  }, [token, user, isGlobalUser, isBranchUser])

  useEffect(() => {
    loadDemandData()
  }, [loadDemandData])

  const totalRecordedDays = coverage.reduce(
    (sum, item) => sum + item.recordedDays,
    0
  )

  const eligibleProducts = coverage.filter(
    (item) => item.forecastEligible
  ).length

  const insufficientProducts = coverage.filter(
    (item) => !item.forecastEligible
  ).length

  const forecastResults = forecast?.results ?? []

  const formatDate = (value: string) => {
    if (!value) return '—'

    return new Date(`${value}T00:00:00`).toLocaleDateString(
      'en-IN',
      {
        day: '2-digit',
        month: 'short',
        year: 'numeric',
      }
    )
  }

  const formatQuantity = (value: number) =>
    Number(value ?? 0).toLocaleString('en-IN', {
      maximumFractionDigits: 2,
    })

  if (loading) {
    return (
      <section className="rounded-xl border bg-white p-6">
        <div className="flex items-center gap-3 text-slate-600">
          <RefreshCw size={18} className="animate-spin" />
          Loading product demand data...
        </div>
      </section>
    )
  }

  return (
    <section className="space-y-5 rounded-xl border bg-white p-5 shadow-sm sm:p-6">
      <div className="flex flex-wrap items-start justify-between gap-4">
        <div>
          <div className="flex items-center gap-2">
            <BarChart3 className="text-indigo-600" size={22} />
            <h2 className="text-lg font-bold text-slate-900">
              Product Demand Forecast
            </h2>
          </div>

          <p className="mt-1 text-sm text-slate-500">
            Recorded product sales history and forecast eligibility
          </p>

          <p className="mt-2 text-xs font-medium text-slate-500">
            Scope: {branchName}
          </p>
        </div>

        <button
          type="button"
          onClick={loadDemandData}
          disabled={refreshing}
          className="inline-flex items-center gap-2 rounded-lg border px-3 py-2 text-sm font-medium text-slate-700 hover:bg-slate-50 disabled:opacity-50"
        >
          <RefreshCw
            size={15}
            className={refreshing ? 'animate-spin' : ''}
          />
          Refresh
        </button>
      </div>

      {error && (
        <div className="flex items-start gap-3 rounded-lg border border-red-200 bg-red-50 p-4 text-sm text-red-700">
          <AlertCircle size={18} className="mt-0.5 shrink-0" />
          <p>{error}</p>
        </div>
      )}

      {!error && (
        <>
          <div className="grid gap-4 sm:grid-cols-2 xl:grid-cols-4">
            <div className="rounded-lg border bg-slate-50 p-4">
              <p className="text-sm text-slate-500">
                Products Analyzed
              </p>
              <p className="mt-2 text-2xl font-bold text-slate-900">
                {coverage.length}
              </p>
            </div>

            <div className="rounded-lg border bg-slate-50 p-4">
              <p className="text-sm text-slate-500">
                Forecast Eligible
              </p>
              <p className="mt-2 text-2xl font-bold text-emerald-700">
                {eligibleProducts}
              </p>
            </div>

            <div className="rounded-lg border bg-slate-50 p-4">
              <p className="text-sm text-slate-500">
                More History Required
              </p>
              <p className="mt-2 text-2xl font-bold text-amber-700">
                {insufficientProducts}
              </p>
            </div>

            <div className="rounded-lg border bg-slate-50 p-4">
              <p className="text-sm text-slate-500">
                Recorded Product-Days
              </p>
              <p className="mt-2 text-2xl font-bold text-slate-900">
                {totalRecordedDays}
              </p>
            </div>
          </div>

          <div className="rounded-lg border border-blue-200 bg-blue-50 p-4">
            <div className="flex items-center gap-2 font-semibold text-blue-900">
              <Info size={18} />
              Forecast eligibility
            </div>

            <p className="mt-2 text-sm text-blue-800">
              A product needs at least {MINIMUM_RECORDED_DAYS} distinct
              recorded sales dates before it becomes eligible for
              forecasting. Missing dates are not treated as zero demand.
            </p>
          </div>

          <div>
            <h3 className="mb-3 font-semibold text-slate-900">
              Product Historical Coverage
            </h3>

            {coverage.length === 0 ? (
              <p className="rounded-lg border p-4 text-sm text-slate-500">
                No product demand coverage records were returned.
              </p>
            ) : (
              <div className="overflow-x-auto rounded-lg border">
                <table className="w-full min-w-[760px] text-left text-sm">
                  <thead className="bg-slate-50 text-slate-600">
                    <tr>
                      {isGlobalUser && (
                        <th className="px-4 py-3">Branch</th>
                      )}
                      <th className="px-4 py-3">Product</th>
                      <th className="px-4 py-3">Recorded Days</th>
                      <th className="px-4 py-3">Quantity Sold</th>
                      <th className="px-4 py-3">First Recorded</th>
                      <th className="px-4 py-3">Latest Recorded</th>
                      <th className="px-4 py-3">Eligibility</th>
                    </tr>
                  </thead>

                  <tbody>
                    {coverage.map((item) => (
                      <tr
                        key={`${item.branchId}-${item.productId}`}
                        className="border-t"
                      >
                        {isGlobalUser && (
                          <td className="px-4 py-3">
                            {item.branchName}
                          </td>
                        )}

                        <td className="px-4 py-3 font-medium text-slate-900">
                          {item.productName}
                        </td>

                        <td className="px-4 py-3">
                          {item.recordedDays} / {item.minimumRequiredDays}
                        </td>

                        <td className="px-4 py-3">
                          {formatQuantity(item.totalQuantitySold)}
                        </td>

                        <td className="px-4 py-3">
                          {formatDate(item.firstRecordedDate)}
                        </td>

                        <td className="px-4 py-3">
                          {formatDate(item.latestRecordedDate)}
                        </td>

                        <td className="px-4 py-3">
                          {item.forecastEligible ? (
                            <span className="inline-flex items-center gap-1 rounded-full bg-emerald-100 px-2 py-1 text-xs font-semibold text-emerald-700">
                              <CheckCircle2 size={13} />
                              Eligible
                            </span>
                          ) : (
                            <span className="inline-flex items-center gap-1 rounded-full bg-amber-100 px-2 py-1 text-xs font-semibold text-amber-700">
                              <Clock3 size={13} />
                              More history
                            </span>
                          )}
                        </td>
                      </tr>
                    ))}
                  </tbody>
                </table>
              </div>
            )}
          </div>

          <div>
            <h3 className="mb-3 font-semibold text-slate-900">
              Product Demand Forecast Results
            </h3>

            {forecastResults.length === 0 ? (
              <div className="rounded-lg border border-amber-200 bg-amber-50 p-4">
                <div className="flex items-center gap-2 font-semibold text-amber-800">
                  <Info size={18} />
                  Forecasts are not currently available
                </div>

                <p className="mt-2 text-sm text-amber-700">
                  {forecast?.message ||
                    'The available product history does not yet support forecast results.'}
                </p>

                <p className="mt-2 text-xs text-amber-700">
                  No predictions are displayed when the model does not
                  return eligible product forecasts.
                </p>
              </div>
            ) : (
              <div className="overflow-x-auto rounded-lg border">
                <table className="w-full min-w-[520px] text-left text-sm">
                  <thead className="bg-slate-50 text-slate-600">
                    <tr>
                      {isGlobalUser && (
                        <th className="px-4 py-3">Branch</th>
                      )}
                      <th className="px-4 py-3">Product</th>
                      <th className="px-4 py-3">
                        Predicted Total Demand
                      </th>
                    </tr>
                  </thead>

                  <tbody>
                    {forecastResults.map((item) => (
                      <tr
                        key={`${item.branch_id}-${item.product_id}`}
                        className="border-t"
                      >
                        {isGlobalUser && (
                          <td className="px-4 py-3">
                            {item.branch_name}
                          </td>
                        )}

                        <td className="px-4 py-3 font-medium">
                          {item.product_name}
                        </td>

                        <td className="px-4 py-3 font-semibold text-indigo-700">
                          {item.predicted_total_demand == null
                            ? 'Unavailable'
                            : formatQuantity(
                                item.predicted_total_demand
                              )}
                        </td>
                      </tr>
                    ))}
                  </tbody>
                </table>
              </div>
            )}
          </div>

          <div className="flex flex-wrap items-center gap-2 text-xs text-slate-500">
            <TrendingUp size={14} />
            <span>
              Model: {forecast?.model_name || 'Product demand baseline'}
            </span>
            <span>•</span>
            <span>History: {forecast?.history_days ?? 90} days</span>
            <span>•</span>
            <span>Forecast horizon: {forecast?.forecast_days ?? 7} days</span>
          </div>

          <div className="text-xs text-slate-500">
            Historical demand is based on completed orders. The order
            creation date is used as the demand date because the current
            Order model does not have a completion timestamp.
          </div>

          <div className="text-xs text-slate-500">
            Recorded product-days across products: {totalRecordedDays}.
            This is a sum of product-level recorded dates, not unique
            calendar days across the entire branch.
          </div>

          <div className="text-xs text-slate-500">
            Historical rows loaded: {history.length}
          </div>
        </>
      )}
    </section>
  )
}

export default ProductDemandForecast
