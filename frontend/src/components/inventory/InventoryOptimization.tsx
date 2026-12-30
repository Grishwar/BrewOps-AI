import { useCallback, useEffect, useState } from 'react'
import axios from 'axios'

const API_URL =
  import.meta.env.VITE_API_BASE_URL || 'http://localhost:8081'

// Decimal values arrive as strings, e.g. "2000.0"
type Decimal = string | number | null

interface OptimizationRow {
  branch_id: number
  branch_name: string
  ingredient_id: number
  ingredient_name: string
  unit: string
  available_quantity: Decimal
  consumption_days: number
  average_consumption_per_recorded_day: Decimal
  predicted_consumption: Decimal
  estimated_days_until_stockout: Decimal
  stock_status: string
  recommended_reorder_quantity: Decimal
  data_quality: string
}

interface OptimizationResponse {
  history_days: number
  forecast_days: number
  daily_coverage_complete: boolean
  results: OptimizationRow[]
  message: string
}

const format = (value: Decimal, unit = '') =>
  value === null
    ? 'Withheld'
    : `${Number(value).toLocaleString('en-IN', {
        maximumFractionDigits: 2,
      })} ${unit}`.trim()

const label = (value: string) => value.replaceAll('_', ' ')

function InventoryOptimization() {
  const [data, setData] = useState<OptimizationResponse | null>(null)
  const [loading, setLoading] = useState(true)
  const [error, setError] = useState('')
  const [showAll, setShowAll] = useState(false)

  const load = useCallback(async () => {
    try {
      setLoading(true)
      setError('')

      const response = await axios.get<OptimizationResponse>(
        `${API_URL}/api/dashboard/inventory-optimization`,
        {
          params: { historyDays: 30, forecastDays: 7 },
          headers: {
            Authorization: `Bearer ${localStorage.getItem('brewops_token')}`,
          },
        }
      )

      setData(response.data)
    } catch (err) {
      console.error('Unable to load inventory optimization:', err)
      setData(null)

      const status = axios.isAxiosError(err) ? err.response?.status : undefined

      setError(
        status === 401
          ? 'Your session has expired. Please log in again.'
          : status === 403
            ? 'You do not have permission to view this analysis.'
            : 'Unable to load inventory optimization.'
      )
    } finally {
      setLoading(false)
    }
  }, [])

  useEffect(() => {
    load()
  }, [load])

  const results = data?.results ?? []
  const withHistory = results.filter((row) => row.consumption_days > 0)
  const rows = showAll ? results : withHistory

  return (
    <div className="rounded-xl border bg-white p-5">
      <div className="mb-4 flex flex-wrap items-center justify-between gap-3">
        <div>
          <h2 className="font-semibold text-slate-900">
            AI Inventory Optimization
          </h2>
          <p className="mt-1 text-sm text-slate-500">
            Last 30 days of consumption, 7-day forecast, all branches.
          </p>
        </div>

        <button
          onClick={load}
          disabled={loading}
          className="rounded-lg border border-slate-200 px-4 py-2 text-sm text-slate-700 hover:bg-slate-50 disabled:opacity-50"
        >
          {loading ? 'Analysing...' : 'Re-run analysis'}
        </button>
      </div>

      {error && <p className="text-sm text-red-700">{error}</p>}

      {data && (
        <>
          <p className="mb-4 rounded-lg border border-amber-200 bg-amber-50 p-3 text-sm text-amber-800">
            {data.message}
          </p>

          <div className="mb-3 flex flex-wrap items-center justify-between gap-3 text-sm text-slate-600">
            <span>
              {withHistory.length} of {results.length} records have consumption
              history
            </span>

            <label className="flex items-center gap-2">
              <input
                type="checkbox"
                checked={showAll}
                onChange={(e) => setShowAll(e.target.checked)}
              />
              Show all records
            </label>
          </div>

          {rows.length === 0 ? (
            <p className="py-8 text-center text-sm text-slate-500">
              No consumption history to show.
            </p>
          ) : (
            <div className="overflow-x-auto">
              <table className="w-full text-left text-sm">
                <thead className="bg-slate-50 text-slate-500">
                  <tr>
                    <th className="p-3">Ingredient</th>
                    <th className="p-3">Branch</th>
                    <th className="p-3">Available</th>
                    <th className="p-3">Recorded-day average</th>
                    <th className="p-3">Forecast demand</th>
                    <th className="p-3">Days to stockout</th>
                    <th className="p-3">Reorder</th>
                    <th className="p-3">Status</th>
                  </tr>
                </thead>

                <tbody>
                  {rows.map((row) => (
                    <tr
                      key={`${row.branch_id}-${row.ingredient_id}`}
                      className="border-t border-slate-100"
                    >
                      <td className="p-3 font-medium text-slate-900">
                        {row.ingredient_name}
                      </td>
                      <td className="p-3">{row.branch_name}</td>
                      <td className="p-3">
                        {format(row.available_quantity, row.unit)}
                      </td>
                      <td className="p-3">
                        {row.consumption_days === 0
                          ? 'No data'
                          : `${format(
                              row.average_consumption_per_recorded_day,
                              row.unit
                            )} (${row.consumption_days} d)`}
                      </td>
                      <td className="p-3">
                        {format(row.predicted_consumption, row.unit)}
                      </td>
                      <td className="p-3">
                        {format(row.estimated_days_until_stockout)}
                      </td>
                      <td className="p-3">
                        {format(row.recommended_reorder_quantity, row.unit)}
                      </td>
                      <td className="p-3">
                        <span className="text-xs font-medium text-slate-700">
                          {label(row.stock_status)}
                        </span>
                        <span className="block text-xs text-slate-400">
                          {label(row.data_quality)}
                        </span>
                      </td>
                    </tr>
                  ))}
                </tbody>
              </table>
            </div>
          )}
        </>
      )}
    </div>
  )
}

export default InventoryOptimization