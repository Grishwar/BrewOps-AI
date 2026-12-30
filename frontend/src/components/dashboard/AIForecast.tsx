
import { useEffect, useState } from 'react'
import axios from 'axios'
import {
  AlertCircle,
  Brain,
  RefreshCw,
  TrendingUp,
} from 'lucide-react'
import {
  CartesianGrid,
  Line,
  LineChart,
  ResponsiveContainer,
  Tooltip,
  XAxis,
  YAxis,
} from 'recharts'
import { useAuth } from '../../context/AuthContext'

interface BranchAssignment {
  branchId: number
  branchName: string
  active: boolean
}

interface GlobalForecastResponse {
  historical_days: number
  recorded_sales_days: number
  unrecorded_days: number
  forecast_days: number
  predicted_sales: number[]
  predicted_total: number
  model: string
  data_source: string
  data_quality: 'LIMITED' | 'MODERATE' | 'GOOD' | string
  forecast_note: string
  evaluation: {
    validation_recorded_days: number
    mae: number
    rmse: number
  } | null
}

interface BranchPrediction {
  date: string
  predicted_sales: number
}

interface BranchForecastResponse {
  branch_id: number
  branch_name: string
  model: string
  data_source: string
  historical_days: number
  forecast_days: number
  predictions: BranchPrediction[]
  predicted_total: number
}

type ForecastResponse =
  | GlobalForecastResponse
  | BranchForecastResponse

interface ForecastPoint {
  day: string
  sales: number
}

const API_URL = (
  import.meta.env.VITE_API_BASE_URL || 'http://localhost:8081'
).replace(/\/+$/, '')

function isBranchForecast(
  forecast: ForecastResponse
): forecast is BranchForecastResponse {
  return 'predictions' in forecast
}

function AIForecast() {
  const { token, user } = useAuth()

  const [forecast, setForecast] = useState<ForecastResponse | null>(null)
  const [branchName, setBranchName] = useState('')
  const [loading, setLoading] = useState(false)
  const [error, setError] = useState('')

  const role = user?.role

  const fetchForecast = async () => {
    if (!token || !user) {
      setError('Please log in to view AI forecasts.')
      return
    }

    setLoading(true)
    setError('')

    const config = {
      headers: {
        Authorization: `Bearer ${token}`,
      },
      params: {
        historyDays: 30,
        forecastDays: 7,
      },
    }

    try {
      let response: { data: ForecastResponse }

      if (role === 'SUPER_ADMIN' || role === 'BUSINESS_ANALYST') {
        response = await axios.get<GlobalForecastResponse>(
          `${API_URL}/api/ai/forecast/global`,
          config
        )

        setBranchName('All branches')
      } else if (role === 'BRANCH_MANAGER' || role === 'STAFF') {
        const assignmentResponse = await axios.get<BranchAssignment[]>(
          `${API_URL}/api/branch-staff/my-assignments`,
          {
            headers: config.headers,
          }
        )

        const assignment = (assignmentResponse.data ?? []).find(
          (item) => item.active
        )

        if (!assignment) {
          throw new Error('No active branch assignment was found.')
        }

        response = await axios.get<BranchForecastResponse>(
          `${API_URL}/api/ai/forecast/branch/${assignment.branchId}`,
          config
        )

        setBranchName(assignment.branchName)
      } else {
        throw new Error('Your role does not have access to AI forecasts.')
      }

      setForecast(response.data)
    } catch (err) {
      console.error('AI forecast error:', err)

      if (axios.isAxiosError(err)) {
        setError(
          err.response?.data?.message ||
          err.response?.data?.error ||
          `Unable to load AI forecast. HTTP ${err.response?.status ?? 'error'}.`
        )
      } else if (err instanceof Error) {
        setError(err.message)
      } else {
        setError('Something went wrong while generating the forecast.')
      }

      setForecast(null)
    } finally {
      setLoading(false)
    }
  }

  useEffect(() => {
    fetchForecast()
  }, [token, user])

  const formatCurrency = (amount: number) =>
    new Intl.NumberFormat('en-IN', {
      style: 'currency',
      currency: 'INR',
      maximumFractionDigits: 2,
    }).format(amount)

  const branchForecast =
    forecast && isBranchForecast(forecast) ? forecast : null

  const globalForecast =
    forecast && !isBranchForecast(forecast) ? forecast : null

  const chartData: ForecastPoint[] = branchForecast
    ? branchForecast.predictions.map((item) => ({
        day: new Date(`${item.date}T00:00:00`).toLocaleDateString(
          'en-IN',
          {
            day: '2-digit',
            month: 'short',
          }
        ),
        sales: Number(item.predicted_sales),
      }))
    : (globalForecast?.predicted_sales ?? []).map((sales, index) => ({
        day: `Day ${index + 1}`,
        sales: Number(sales),
      }))

  const totalForecast = branchForecast
    ? Number(branchForecast.predicted_total)
    : Number(globalForecast?.predicted_total ?? 0)

  const modelName = branchForecast
    ? branchForecast.model
    : globalForecast?.model || 'Global forecast baseline'

  const isSynthetic =
    branchForecast?.data_source === 'SYNTHETIC'

  const isLimited =
    globalForecast?.data_quality === 'LIMITED'

  return (
    <section className="rounded-xl border border-slate-200 bg-white p-6 shadow-sm">
      <div className="flex flex-wrap items-center justify-between gap-4">
        <div className="flex items-center gap-3">
          <div className="rounded-lg bg-violet-50 p-3">
            <Brain className="text-violet-700" size={24} />
          </div>

          <div>
            <h2 className="font-semibold text-slate-900">
              AI Sales Forecast
            </h2>

            <p className="mt-1 text-sm text-slate-500">
              Sales intelligence · {branchName || 'Sales intelligence'}
            </p>
          </div>
        </div>

        <button
          type="button"
          onClick={fetchForecast}
          disabled={loading}
          className="inline-flex items-center gap-2 rounded-lg border border-slate-200 px-4 py-2 text-sm font-medium text-slate-700 transition hover:bg-slate-50 disabled:cursor-not-allowed disabled:opacity-50"
        >
          <RefreshCw
            size={16}
            className={loading ? 'animate-spin' : ''}
          />
          Refresh forecast
        </button>
      </div>

      {error && (
        <div className="mt-5 flex items-start gap-2 rounded-lg border border-red-200 bg-red-50 p-4 text-sm text-red-700">
          <AlertCircle size={18} className="mt-0.5 shrink-0" />
          <p>{error}</p>
        </div>
      )}

      {loading ? (
        <div className="flex h-64 items-center justify-center text-sm text-slate-500">
          Generating AI sales forecast...
        </div>
      ) : forecast ? (
        <>
          <div className="mt-6 grid grid-cols-1 gap-4 sm:grid-cols-3">
            <div className="rounded-lg bg-slate-50 p-4">
              <p className="text-sm text-slate-500">
                Historical period
              </p>

              <p className="mt-2 text-2xl font-bold text-slate-900">
                {forecast.historical_days} days
              </p>
            </div>

            <div className="rounded-lg bg-slate-50 p-4">
              <p className="text-sm text-slate-500">
                Forecast period
              </p>

              <p className="mt-2 text-2xl font-bold text-slate-900">
                {forecast.forecast_days} days
              </p>
            </div>

            <div className="rounded-lg bg-violet-50 p-4">
              <p className="text-sm text-violet-700">
                Predicted total sales
              </p>

              <p className="mt-2 text-2xl font-bold text-violet-800">
                {formatCurrency(totalForecast)}
              </p>
            </div>
          </div>

          <div className="mt-5 flex flex-wrap items-center gap-2">
            <span className="rounded-full bg-slate-100 px-3 py-1 text-xs font-medium text-slate-700">
              Model: {modelName}
            </span>

            {isSynthetic ? (
              <span className="rounded-full bg-amber-50 px-3 py-1 text-xs font-medium text-amber-800">
                Synthetic training data
              </span>
            ) : globalForecast ? (
              <span className="rounded-full bg-emerald-50 px-3 py-1 text-xs font-medium text-emerald-700">
                Real PostgreSQL sales
              </span>
            ) : (
              <span className="rounded-full bg-emerald-50 px-3 py-1 text-xs font-medium text-emerald-700">
                Historical order data
              </span>
            )}

            {globalForecast && (
              <span
                className={`rounded-full px-3 py-1 text-xs font-medium ${
                  isLimited
                    ? 'bg-amber-50 text-amber-800'
                    : 'bg-blue-50 text-blue-700'
                }`}
              >
                Data quality: {globalForecast.data_quality}
              </span>
            )}
          </div>

          {globalForecast && (
            <div className="mt-5 grid grid-cols-1 gap-3 sm:grid-cols-2">
              <div className="rounded-lg border border-slate-200 bg-slate-50 p-4">
                <p className="text-sm text-slate-500">
                  Recorded sales days
                </p>
                <p className="mt-2 text-xl font-bold text-slate-900">
                  {globalForecast.recorded_sales_days}
                </p>
              </div>

              <div className="rounded-lg border border-slate-200 bg-slate-50 p-4">
                <p className="text-sm text-slate-500">
                  Unrecorded days
                </p>
                <p className="mt-2 text-xl font-bold text-slate-900">
                  {globalForecast.unrecorded_days}
                </p>
              </div>
            </div>
          )}

          {isLimited && globalForecast && (
            <div className="mt-4 rounded-lg border border-amber-200 bg-amber-50 p-4">
              <div className="flex items-start gap-2">
                <AlertCircle
                  size={18}
                  className="mt-0.5 shrink-0 text-amber-700"
                />

                <div>
                  <p className="text-sm font-semibold text-amber-900">
                    Limited historical data
                  </p>

                  <p className="mt-1 text-xs leading-5 text-amber-800">
                    {globalForecast.forecast_note}
                  </p>

                  <p className="mt-2 text-xs leading-5 text-amber-800">
                    Unrecorded dates are not confirmed zero-demand days.
                    Treat these predictions as experimental estimates,
                    not validated business revenue projections.
                  </p>
                </div>
              </div>
            </div>
          )}

          {isSynthetic && (
            <p className="mt-3 rounded-lg border border-amber-200 bg-amber-50 p-3 text-xs text-amber-800">
              Branch predictions use models trained on synthetic sales
              data. These values are illustrative estimates, not actual
              business revenue projections.
            </p>
          )}

          <div className="mt-8">
            <div className="mb-4 flex items-center gap-2">
              <TrendingUp size={19} className="text-emerald-600" />

              <h3 className="font-semibold text-slate-800">
                Next {forecast.forecast_days} Days Sales Prediction
              </h3>
            </div>

            <div className="h-72 w-full">
              <ResponsiveContainer width="100%" height="100%">
                <LineChart
                  data={chartData}
                  margin={{ top: 10, right: 20, left: 15, bottom: 5 }}
                >
                  <CartesianGrid strokeDasharray="3 3" />

                  <XAxis dataKey="day" />

                  <YAxis
                    tickFormatter={(value) => `₹${value}`}
                  />

                  <Tooltip
                    formatter={(value) => formatCurrency(Number(value))}
                  />

                  <Line
                    type="monotone"
                    dataKey="sales"
                    name="Predicted sales"
                    stroke="#7c3aed"
                    strokeWidth={3}
                    dot={{ r: 5 }}
                    activeDot={{ r: 7 }}
                  />
                </LineChart>
              </ResponsiveContainer>
            </div>
          </div>

          {globalForecast?.evaluation && (
            <div className="mt-5 grid grid-cols-1 gap-3 sm:grid-cols-3">
              <div className="rounded-lg bg-slate-50 p-3">
                <p className="text-xs text-slate-500">
                  Validation recorded days
                </p>

                <p className="mt-1 font-semibold text-slate-800">
                  {globalForecast.evaluation.validation_recorded_days}
                </p>
              </div>

              <div className="rounded-lg bg-slate-50 p-3">
                <p className="text-xs text-slate-500">
                  MAE
                </p>

                <p className="mt-1 font-semibold text-slate-800">
                  {formatCurrency(globalForecast.evaluation.mae)}
                </p>
              </div>

              <div className="rounded-lg bg-slate-50 p-3">
                <p className="text-xs text-slate-500">
                  RMSE
                </p>

                <p className="mt-1 font-semibold text-slate-800">
                  {formatCurrency(globalForecast.evaluation.rmse)}
                </p>
              </div>
            </div>
          )}

          <p className="mt-4 text-xs text-slate-400">
            Forecasts are estimates based on the available model and
            historical data. Actual sales may differ.
          </p>
        </>
      ) : !error ? (
        <div className="flex h-48 items-center justify-center text-sm text-slate-500">
          No forecast data available.
        </div>
      ) : null}
    </section>
  )
}

export default AIForecast
