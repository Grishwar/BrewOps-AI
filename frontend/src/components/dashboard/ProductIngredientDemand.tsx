
import { useEffect, useMemo, useState } from 'react'
import axios from 'axios'
import {
  AlertCircle,
  AlertTriangle,
  CheckCircle2,
  Info,
  Loader2,
  Package,
  RefreshCw,
  ShieldAlert,
} from 'lucide-react'
import { useAuth } from '../../context/AuthContext'

const API_BASE_URL =
  import.meta.env.VITE_API_BASE_URL || 'http://localhost:8081'

interface BranchAssignment {
  branchId: number
  branchName: string
}

interface IngredientRequirement {
  branch_id: number
  branch_name: string
  ingredient_id: number
  ingredient_name: string
  ingredient_code: string
  unit: string
  required_quantity: number
  available_quantity: number
  minimum_stock_level: number
  projected_remaining_quantity: number
  shortage_quantity: number
  inventory_record_exists: boolean
  status:
    | 'SHORTAGE'
    | 'LOW_STOCK'
    | 'SUFFICIENT_STOCK'
    | 'INVENTORY_RECORD_MISSING'
}

interface MissingRecipe {
  branch_id: number
  branch_name: string
  product_id: number
  product_name: string
  status: string
}

interface IngredientDemandResponse {
  model_name: string
  history_days: number
  forecast_days: number
  total_products: number
  forecasted_products: number
  products_without_recipes: number
  insufficient_data: boolean
  ingredient_requirements: IngredientRequirement[]
  missing_recipes: MissingRecipe[]
  total_ingredients: number
  shortage_count: number
  low_stock_count: number
  status: string
  message: string
}

const formatQuantity = (value: number) =>
  Number(value ?? 0).toLocaleString('en-IN', {
    maximumFractionDigits: 3,
  })

function ProductIngredientDemand() {
  const { user, token } = useAuth()

  const [data, setData] =
    useState<IngredientDemandResponse | null>(null)

  const [branchName, setBranchName] = useState('')
  const [branchAssignments, setBranchAssignments] =
    useState<BranchAssignment[]>([])
  const [selectedBranchId, setSelectedBranchId] = useState('')
  const [loading, setLoading] = useState(true)
  const [refreshing, setRefreshing] = useState(false)
  const [error, setError] = useState('')
  const [refreshKey, setRefreshKey] = useState(0)

  const isGlobalUser =
    user?.role === 'SUPER_ADMIN' ||
    user?.role === 'BUSINESS_ANALYST'

  const isBranchUser =
    user?.role === 'BRANCH_MANAGER' ||
    user?.role === 'STAFF'

  // Load all active branch assignments for branch users.
  useEffect(() => {
    if (!isBranchUser) {
      setBranchAssignments([])
      setSelectedBranchId('')
      return
    }

    let cancelled = false

    const loadBranchAssignments = async () => {
      try {
        if (!token || !user) {
          throw new Error(
            'Authentication required. Please log in again.'
          )
        }

        const api = axios.create({
          baseURL: API_BASE_URL,
          headers: {
            Authorization: `Bearer ${token}`,
            'Content-Type': 'application/json',
          },
        })

        const response = await api.get(
          '/api/branch-staff/my-assignments'
        )

        const assignments: BranchAssignment[] =
          Array.isArray(response.data)
            ? response.data
                .map((item: BranchAssignment) => ({
                  branchId: Number(item.branchId),
                  branchName: item.branchName,
                }))
                .filter(
                  (item: BranchAssignment) =>
                    Number.isInteger(item.branchId) &&
                    item.branchId > 0 &&
                    Boolean(item.branchName)
                )
            : []

        if (assignments.length === 0) {
          throw new Error('No active branch assignment found.')
        }

        if (!cancelled) {
          setBranchAssignments((currentAssignments) => {
            const unchanged =
              currentAssignments.length === assignments.length &&
              currentAssignments.every(
                (current, index) =>
                  current.branchId === assignments[index].branchId &&
                  current.branchName === assignments[index].branchName
              )

            return unchanged ? currentAssignments : assignments
          })
          setSelectedBranchId((currentId) => {
            const currentAssignment = assignments.find(
              (item) => String(item.branchId) === currentId
            )

            return currentAssignment
              ? currentId
              : String(assignments[0].branchId)
          })
          setError('')
        }
      } catch (err) {
        console.error('Branch assignment loading error:', err)

        if (!cancelled) {
          setBranchAssignments([])
          setSelectedBranchId('')
          setData(null)

          if (
            axios.isAxiosError(err) &&
            err.response?.status === 401
          ) {
            setError(
              'Your session has expired. Please log in again.'
            )
          } else if (
            axios.isAxiosError(err) &&
            err.response?.status === 403
          ) {
            setError(
              'You do not have permission to access this information.'
            )
          } else if (err instanceof Error) {
            setError(err.message)
          } else {
            setError('Unable to load branch assignments.')
          }

          setLoading(false)
          setRefreshing(false)
        }
      }
    }

    loadBranchAssignments()

    return () => {
      cancelled = true
    }
  }, [token, user, isBranchUser, refreshKey])

  // Load ingredient demand for the global scope or selected branch.
  useEffect(() => {
    if (isBranchUser && !selectedBranchId) {
      return
    }

    let cancelled = false

    const loadIngredientDemand = async () => {
      try {
        setLoading(true)
        setRefreshing(true)
        setError('')
        setData(null)

        if (!token || !user) {
          throw new Error(
            'Authentication required. Please log in again.'
          )
        }

        const api = axios.create({
          baseURL: API_BASE_URL,
          headers: {
            Authorization: `Bearer ${token}`,
            'Content-Type': 'application/json',
          },
        })

        let endpoint = ''

        if (isGlobalUser) {
          endpoint = '/api/ai/product-demand/ingredients/global'
          setBranchName('All branches')
        } else if (isBranchUser) {
          const assignment = branchAssignments.find(
            (item) => String(item.branchId) === selectedBranchId
          )

          if (!assignment) {
            throw new Error('Selected branch assignment is invalid.')
          }

          setBranchName(assignment.branchName)
          endpoint =
            `/api/ai/product-demand/ingredients/branch/${assignment.branchId}`
        } else {
          throw new Error(
            'You do not have permission to view product ingredient demand.'
          )
        }

        const response = await api.get(endpoint, {
          params: {
            historyDays: 90,
            forecastDays: 7,
          },
        })

        if (!cancelled) {
          setData(response.data)
        }
      } catch (err) {
        console.error(
          'Product ingredient demand loading error:',
          err
        )

        if (!cancelled) {
          if (
            axios.isAxiosError(err) &&
            err.response?.status === 401
          ) {
            setError(
              'Your session has expired. Please log in again.'
            )
          } else if (
            axios.isAxiosError(err) &&
            err.response?.status === 403
          ) {
            setError(
              'You do not have permission to access this information.'
            )
          } else if (err instanceof Error) {
            setError(err.message)
          } else {
            setError(
              'Unable to load product ingredient demand.'
            )
          }
        }
      } finally {
        if (!cancelled) {
          setLoading(false)
          setRefreshing(false)
        }
      }
    }

    loadIngredientDemand()

    return () => {
      cancelled = true
    }
  }, [
    token,
    user,
    isGlobalUser,
    isBranchUser,
    branchAssignments,
    selectedBranchId,
    refreshKey,
  ])

  const requirements = data?.ingredient_requirements ?? []

  const statusCounts = useMemo(() => {
    return {
      shortages: requirements.filter(
        (item) => item.status === 'SHORTAGE'
      ).length,

      lowStock: requirements.filter(
        (item) => item.status === 'LOW_STOCK'
      ).length,

      sufficient: requirements.filter(
        (item) => item.status === 'SUFFICIENT_STOCK'
      ).length,

      missingInventory: requirements.filter(
        (item) =>
          item.status === 'INVENTORY_RECORD_MISSING'
      ).length,
    }
  }, [requirements])

  const getStatusStyle = (status: string) => {
    switch (status) {
      case 'SHORTAGE':
        return 'bg-red-100 text-red-700'

      case 'LOW_STOCK':
        return 'bg-amber-100 text-amber-700'

      case 'SUFFICIENT_STOCK':
        return 'bg-emerald-100 text-emerald-700'

      case 'INVENTORY_RECORD_MISSING':
        return 'bg-slate-200 text-slate-700'

      default:
        return 'bg-slate-100 text-slate-600'
    }
  }

  if (loading) {
    return (
      <div className="flex min-h-48 items-center justify-center gap-3 rounded-xl border bg-white text-slate-500">
        <Loader2 size={22} className="animate-spin" />
        Calculating product and ingredient demand...
      </div>
    )
  }

  if (error) {
    return (
      <section className="rounded-xl border border-red-200 bg-red-50 p-5">
        <div className="flex items-center gap-2 font-semibold text-red-700">
          <AlertCircle size={20} />
          AI Product and Ingredient Demand
        </div>

        <p className="mt-2 text-sm text-red-600">
          {error}
        </p>

        <button
          onClick={() =>
            setRefreshKey((value) => value + 1)
          }
          className="mt-4 inline-flex items-center gap-2 rounded-lg bg-red-700 px-4 py-2 text-sm font-semibold text-white hover:bg-red-800"
        >
          <RefreshCw size={15} />
          Retry
        </button>
      </section>
    )
  }

  if (!data) return null

  return (
    <section className="space-y-5 rounded-xl border bg-white p-6">
      {/* Header */}
      <div className="flex flex-col justify-between gap-3 sm:flex-row sm:items-center">
        <div className="flex items-center gap-3">
          <div className="rounded-lg bg-indigo-100 p-3 text-indigo-700">
            <Package size={23} />
          </div>

          <div>
            <h2 className="font-semibold text-slate-900">
              AI Product Demand & Ingredient Planning
            </h2>

            <p className="text-sm text-slate-500">
              Forecast product demand and estimate required ingredients.
            </p>

            {branchName && (
              <p className="mt-1 text-xs font-medium text-indigo-700">
                Scope: {branchName}
              </p>
            )}
            {isBranchUser && branchAssignments.length > 1 && (
              <div className="mt-3 flex flex-wrap items-center gap-2">
                <label
                  htmlFor="ingredient-demand-branch"
                  className="text-xs font-medium text-slate-600"
                >
                  Select branch
                </label>
                <select
                  id="ingredient-demand-branch"
                  value={selectedBranchId}
                  onChange={(event) =>
                    setSelectedBranchId(event.target.value)
                  }
                  disabled={refreshing}
                  className="rounded-lg border border-slate-300 bg-white px-3 py-2 text-sm text-slate-700 outline-none focus:border-indigo-500 disabled:opacity-60"
                >
                  {branchAssignments.map((assignment) => (
                    <option
                      key={assignment.branchId}
                      value={String(assignment.branchId)}
                    >
                      {assignment.branchName}
                    </option>
                  ))}
                </select>
              </div>
            )}
          </div>
        </div>

        <div className="flex flex-wrap items-center gap-2">
          <span className="w-fit rounded-full bg-indigo-50 px-3 py-1 text-xs font-semibold text-indigo-700">
            AI Forecast
          </span>

          <button
            onClick={() =>
              setRefreshKey((value) => value + 1)
            }
            disabled={refreshing}
            className="inline-flex items-center gap-2 rounded-lg border border-slate-300 px-3 py-2 text-xs font-semibold text-slate-700 hover:bg-slate-50 disabled:opacity-50"
          >
            <RefreshCw
              size={14}
              className={refreshing ? 'animate-spin' : ''}
            />
            Refresh
          </button>
        </div>
      </div>

      {/* Summary Cards */}
      <div className="grid gap-4 sm:grid-cols-2 xl:grid-cols-4">
        <div className="rounded-lg border bg-slate-50 p-4">
          <p className="text-sm text-slate-500">
            Products Analyzed
          </p>

          <p className="mt-2 text-2xl font-bold text-slate-900">
            {data.total_products}
          </p>
        </div>

        <div className="rounded-lg border bg-slate-50 p-4">
          <p className="text-sm text-slate-500">
            Products Forecasted
          </p>

          <p className="mt-2 text-2xl font-bold text-indigo-700">
            {data.forecasted_products}
          </p>
        </div>

        <div className="rounded-lg border bg-slate-50 p-4">
          <p className="text-sm text-slate-500">
            Ingredient Requirements
          </p>

          <p className="mt-2 text-2xl font-bold text-slate-900">
            {data.total_ingredients}
          </p>
        </div>

        <div className="rounded-lg border bg-slate-50 p-4">
          <p className="text-sm text-slate-500">
            Analysis Period
          </p>

          <p className="mt-2 text-2xl font-bold text-slate-900">
            {data.history_days} days
          </p>
        </div>
      </div>

      {/* Forecast Parameters */}
      <div className="flex flex-wrap gap-4 rounded-lg bg-slate-50 p-4 text-sm text-slate-600">
        <span>
          <strong>Model:</strong> {data.model_name}
        </span>

        <span>
          <strong>Forecast horizon:</strong> {data.forecast_days} days
        </span>

        <span>
          <strong>Missing recipes:</strong>{' '}
          {data.products_without_recipes}
        </span>
      </div>

      {/* Insufficient Data */}
      {data.insufficient_data ? (
        <div className="rounded-lg border border-amber-200 bg-amber-50 p-5">
          <div className="flex items-center gap-2 font-semibold text-amber-800">
            <Info size={20} />
            More product demand history required
          </div>

          <p className="mt-2 text-sm text-amber-700">
            {data.message}
          </p>

          <p className="mt-2 text-xs text-amber-700">
            Forecasts require at least 14 recorded demand
            dates per product. The system will not invent
            demand predictions or ingredient requirements.
          </p>
        </div>
      ) : (
        <>
          {/* Inventory Status Summary */}
          <div className="grid gap-4 sm:grid-cols-2 xl:grid-cols-4">
            <div className="rounded-lg border border-red-200 bg-red-50 p-4">
              <div className="flex items-center gap-2 text-red-700">
                <AlertTriangle size={18} />
                <p className="text-sm font-medium">
                  Stock Shortages
                </p>
              </div>

              <p className="mt-2 text-2xl font-bold text-red-800">
                {statusCounts.shortages}
              </p>
            </div>

            <div className="rounded-lg border border-amber-200 bg-amber-50 p-4">
              <div className="flex items-center gap-2 text-amber-700">
                <ShieldAlert size={18} />
                <p className="text-sm font-medium">
                  Low Stock
                </p>
              </div>

              <p className="mt-2 text-2xl font-bold text-amber-800">
                {statusCounts.lowStock}
              </p>
            </div>

            <div className="rounded-lg border border-emerald-200 bg-emerald-50 p-4">
              <div className="flex items-center gap-2 text-emerald-700">
                <CheckCircle2 size={18} />
                <p className="text-sm font-medium">
                  Sufficient Stock
                </p>
              </div>

              <p className="mt-2 text-2xl font-bold text-emerald-800">
                {statusCounts.sufficient}
              </p>
            </div>

            <div className="rounded-lg border border-slate-200 bg-slate-50 p-4">
              <div className="flex items-center gap-2 text-slate-700">
                <AlertCircle size={18} />
                <p className="text-sm font-medium">
                  Missing Inventory
                </p>
              </div>

              <p className="mt-2 text-2xl font-bold text-slate-800">
                {statusCounts.missingInventory}
              </p>
            </div>
          </div>

          {/* Ingredient Requirements */}
          <div>
            <h3 className="mb-3 font-semibold text-slate-900">
              Forecast Ingredient Requirements
            </h3>

            {requirements.length > 0 ? (
              <div className="overflow-x-auto rounded-lg border">
                <table className="w-full text-left text-sm">
                  <thead>
                    <tr className="border-b bg-slate-50 text-slate-600">
                      {isGlobalUser && (
                        <th className="px-4 py-3 font-semibold">
                          Branch
                        </th>
                      )}

                      <th className="px-4 py-3 font-semibold">
                        Ingredient
                      </th>

                      <th className="px-4 py-3 text-right font-semibold">
                        Required
                      </th>

                      <th className="px-4 py-3 text-right font-semibold">
                        Available
                      </th>

                      <th className="px-4 py-3 text-right font-semibold">
                        Projected Remaining
                      </th>

                      <th className="px-4 py-3 text-center font-semibold">
                        Status
                      </th>
                    </tr>
                  </thead>

                  <tbody>
                    {requirements.map((item) => (
                      <tr
                        key={`${item.branch_id}-${item.ingredient_id}`}
                        className="border-b last:border-0 hover:bg-slate-50"
                      >
                        {isGlobalUser && (
                          <td className="px-4 py-3 text-slate-600">
                            {item.branch_name}
                          </td>
                        )}

                        <td className="px-4 py-3">
                          <p className="font-semibold text-slate-800">
                            {item.ingredient_name}
                          </p>

                          <p className="text-xs text-slate-400">
                            {item.ingredient_code}
                          </p>
                        </td>

                        <td className="px-4 py-3 text-right font-medium">
                          {formatQuantity(item.required_quantity)}{' '}
                          {item.unit}
                        </td>

                        <td className="px-4 py-3 text-right text-slate-600">
                          {formatQuantity(item.available_quantity)}{' '}
                          {item.unit}
                        </td>

                        <td className="px-4 py-3 text-right text-slate-600">
                          {formatQuantity(
                            item.projected_remaining_quantity
                          )}{' '}
                          {item.unit}
                        </td>

                        <td className="px-4 py-3 text-center">
                          <span
                            className={`inline-flex rounded-full px-2 py-1 text-xs font-semibold ${getStatusStyle(item.status)}`}
                          >
                            {item.status.replaceAll('_', ' ')}
                          </span>
                        </td>
                      </tr>
                    ))}
                  </tbody>
                </table>
              </div>
            ) : (
              <div className="rounded-lg border border-dashed border-slate-300 bg-slate-50 p-8 text-center">
                <Package
                  size={30}
                  className="mx-auto mb-2 text-slate-400"
                />

                <p className="text-sm text-slate-500">
                  No ingredient requirements are currently available.
                </p>
              </div>
            )}
          </div>

          {/* Missing Recipes */}
          {data.missing_recipes.length > 0 && (
            <div className="rounded-lg border border-amber-200 bg-amber-50 p-4">
              <h3 className="mb-3 font-semibold text-amber-800">
                Products Missing Recipes
              </h3>

              <div className="space-y-2">
                {data.missing_recipes.map((item) => (
                  <div
                    key={`${item.branch_id}-${item.product_id}`}
                    className="flex flex-wrap justify-between gap-2 text-sm text-amber-800"
                  >
                    <span>{item.product_name}</span>

                    {isGlobalUser && (
                      <span className="text-xs">
                        {item.branch_name}
                      </span>
                    )}
                  </div>
                ))}
              </div>
            </div>
          )}
        </>
      )}

      <p className="text-xs text-slate-400">
        Ingredient requirements are calculated from predicted
        product quantities multiplied by active recipe quantities.
        Inventory comparisons use branch-specific stock records.
        No stock is automatically deducted by this analysis.
      </p>
    </section>
  )
}

export default ProductIngredientDemand
