
import { useCallback, useEffect, useMemo, useState } from 'react'
import {
  ChefHat,
  Plus,
  Search,
  RefreshCw,
  Edit,
  Trash2,
  X,
  Save,
  AlertCircle,
  CheckCircle2,
  BookOpen,
  Package,
} from 'lucide-react'
import axios from 'axios'

import recipeService from '../../services/recipeService'

import type {
  Recipe,
  Product,
  Ingredient,
  RecipeIngredientRequest,
} from '../../types/recipe'

interface IngredientRow {
  ingredientId: string
  quantity: string
}

function RecipeManagement() {
  const [recipes, setRecipes] = useState<Recipe[]>([])
  const [products, setProducts] = useState<Product[]>([])
  const [ingredients, setIngredients] = useState<Ingredient[]>([])

  const [loading, setLoading] = useState(true)
  const [saving, setSaving] = useState(false)
  const [error, setError] = useState('')
  const [success, setSuccess] = useState('')

  const [search, setSearch] = useState('')
  const [statusFilter, setStatusFilter] = useState('ALL')

  const [showModal, setShowModal] = useState(false)
  const [editingRecipe, setEditingRecipe] = useState<Recipe | null>(null)

  const [selectedProduct, setSelectedProduct] = useState('')
  const [instructions, setInstructions] = useState('')
  const [ingredientRows, setIngredientRows] = useState<IngredientRow[]>([
    { ingredientId: '', quantity: '' },
  ])

  const fetchData = useCallback(async () => {
    try {
      setLoading(true)
      setError('')

      const [recipeData, productData, ingredientData] =
        await Promise.all([
          recipeService.getAllRecipes(),
          recipeService.getProducts(),
          recipeService.getIngredients(),
        ])

      setRecipes(recipeData ?? [])
      setProducts(productData ?? [])
      setIngredients(
        (ingredientData ?? []).filter((item) => item.active)
      )
    } catch (err) {
      console.error('Recipe data loading failed:', err)

      if (axios.isAxiosError(err)) {
        setError(
          err.response?.data?.message ||
            'Unable to load recipes. Check your login and backend connection.'
        )
      } else {
        setError('Unable to load recipe data.')
      }
    } finally {
      setLoading(false)
    }
  }, [])

  useEffect(() => {
    void fetchData()
  }, [fetchData])

  const recipeProductIds = useMemo(
    () => new Set(recipes.map((recipe) => recipe.productId)),
    [recipes]
  )

  const availableProducts = useMemo(
    () => products.filter((product) => product.available),
    [products]
  )

  const missingRecipes = availableProducts.filter(
    (product) => !recipeProductIds.has(product.id)
  )

  const filteredProducts = useMemo(() => {
    return availableProducts.filter((product) => {
      const matchesSearch =
        product.productName.toLowerCase().includes(search.toLowerCase()) ||
        product.productCode.toLowerCase().includes(search.toLowerCase())

      const hasRecipe = recipeProductIds.has(product.id)

      const matchesStatus =
        statusFilter === 'ALL' ||
        (statusFilter === 'CONFIGURED' && hasRecipe) ||
        (statusFilter === 'MISSING' && !hasRecipe)

      return matchesSearch && matchesStatus
    })
  }, [availableProducts, search, statusFilter, recipeProductIds])

  const getErrorMessage = (err: unknown) => {
    if (axios.isAxiosError(err)) {
      return (
        err.response?.data?.message ||
        err.response?.data?.error ||
        'Request failed. Please try again.'
      )
    }

    return 'Something went wrong. Please try again.'
  }

  const resetForm = () => {
    setEditingRecipe(null)
    setSelectedProduct('')
    setInstructions('')
    setIngredientRows([{ ingredientId: '', quantity: '' }])
    setError('')
    setSuccess('')
  }

  const openCreateModal = () => {
    resetForm()
    setShowModal(true)
  }

  const openEditModal = (recipe: Recipe) => {
    setEditingRecipe(recipe)
    setSelectedProduct(String(recipe.productId))
    setInstructions(recipe.instructions || '')
    setIngredientRows(
      recipe.ingredients.map((ingredient) => ({
        ingredientId: String(ingredient.ingredientId),
        quantity: String(ingredient.quantity),
      }))
    )
    setError('')
    setSuccess('')
    setShowModal(true)
  }

  const closeModal = () => {
    if (saving) return
    setShowModal(false)
    resetForm()
  }

  const addIngredientRow = () => {
    setIngredientRows((current) => [
      ...current,
      { ingredientId: '', quantity: '' },
    ])
  }

  const removeIngredientRow = (index: number) => {
    setIngredientRows((current) =>
      current.filter((_, rowIndex) => rowIndex !== index)
    )
  }

  const updateIngredientRow = (
    index: number,
    field: keyof IngredientRow,
    value: string
  ) => {
    setIngredientRows((current) =>
      current.map((row, rowIndex) =>
        rowIndex === index ? { ...row, [field]: value } : row
      )
    )
  }

  const handleSave = async (event: React.FormEvent<HTMLFormElement>) => {
    event.preventDefault()
    setError('')
    setSuccess('')

    if (!selectedProduct) {
      setError('Please select a product.')
      return
    }

    if (ingredientRows.length === 0) {
      setError('Add at least one ingredient.')
      return
    }

    const invalidRow = ingredientRows.some(
      (row) =>
        !row.ingredientId ||
        !row.quantity ||
        !Number.isFinite(Number(row.quantity)) ||
        Number(row.quantity) <= 0
    )

    if (invalidRow) {
      setError('Select an ingredient and enter a valid positive quantity for every row.')
      return
    }

    const ingredientIds = ingredientRows.map((row) => row.ingredientId)

    if (new Set(ingredientIds).size !== ingredientIds.length) {
      setError('An ingredient can only be added once. Update its quantity instead.')
      return
    }

    const payload = {
      productId: Number(selectedProduct),
      instructions: instructions.trim(),
      ingredients: ingredientRows.map(
        (row): RecipeIngredientRequest => ({
          ingredientId: Number(row.ingredientId),
          quantity: Number(row.quantity),
        })
      ),
    }

    try {
      setSaving(true)

      if (editingRecipe) {
        await recipeService.updateRecipe(editingRecipe.id, payload)
        setSuccess('Recipe updated successfully.')
      } else {
        await recipeService.createRecipe(payload)
        setSuccess('Recipe created successfully.')
      }

      setShowModal(false)
      resetForm()
      await fetchData()
    } catch (err) {
      console.error('Recipe save failed:', err)
      setError(getErrorMessage(err))
    } finally {
      setSaving(false)
    }
  }

  const handleDelete = async (recipe: Recipe) => {
    const confirmed = window.confirm(
      `Are you sure you want to delete the recipe for ${recipe.productName}?`
    )

    if (!confirmed) return

    try {
      setError('')
      setSuccess('')

      await recipeService.deleteRecipe(recipe.id)

      setSuccess(`Recipe for ${recipe.productName} deleted successfully.`)
      await fetchData()
    } catch (err) {
      console.error('Recipe deletion failed:', err)
      setError(getErrorMessage(err))
    }
  }

  const getRecipeForProduct = (productId: number) =>
    recipes.find((recipe) => recipe.productId === productId)

  if (loading) {
    return (
      <div className="flex min-h-[60vh] items-center justify-center">
        <div className="flex items-center gap-3 text-slate-500">
          <RefreshCw className="animate-spin" size={22} />
          Loading recipe management...
        </div>
      </div>
    )
  }

  return (
    <div className="space-y-6 p-4 md:p-6">

      {/* Header */}
      <div className="flex flex-col justify-between gap-4 sm:flex-row sm:items-center">
        <div>
          <div className="flex items-center gap-3">
            <div className="rounded-xl bg-amber-100 p-3 text-amber-800">
              <ChefHat size={26} />
            </div>

            <div>
              <h1 className="text-2xl font-bold text-slate-900">
                Recipe Management
              </h1>
              <p className="mt-1 text-sm text-slate-500">
                Manage product recipes and ingredient quantities.
              </p>
            </div>
          </div>
        </div>

        <div className="flex gap-2">
          <button
            onClick={() => void fetchData()}
            className="flex items-center gap-2 rounded-lg border border-slate-300 px-4 py-2.5 text-sm font-medium text-slate-700 hover:bg-slate-50"
          >
            <RefreshCw size={17} />
            Refresh
          </button>

          <button
            onClick={openCreateModal}
            className="flex items-center gap-2 rounded-lg bg-amber-700 px-4 py-2.5 text-sm font-semibold text-white hover:bg-amber-800"
          >
            <Plus size={18} />
            Add Recipe
          </button>
        </div>
      </div>

      {/* Messages */}
      {error && !showModal && (
        <div className="flex items-start gap-3 rounded-lg border border-red-200 bg-red-50 p-4 text-sm text-red-700">
          <AlertCircle size={19} className="mt-0.5 shrink-0" />
          {error}
        </div>
      )}

      {success && (
        <div className="flex items-start gap-3 rounded-lg border border-green-200 bg-green-50 p-4 text-sm text-green-700">
          <CheckCircle2 size={19} className="mt-0.5 shrink-0" />
          {success}
        </div>
      )}

      {/* Summary Cards */}
      <div className="grid grid-cols-1 gap-4 sm:grid-cols-3">
        <div className="rounded-xl border border-slate-200 bg-white p-5 shadow-sm">
          <div className="flex items-center justify-between">
            <p className="text-sm text-slate-500">Available Products</p>
            <Package className="text-blue-600" size={21} />
          </div>
          <p className="mt-3 text-3xl font-bold text-slate-900">
            {availableProducts.length}
          </p>
        </div>

        <div className="rounded-xl border border-slate-200 bg-white p-5 shadow-sm">
          <div className="flex items-center justify-between">
            <p className="text-sm text-slate-500">Configured Recipes</p>
            <BookOpen className="text-green-600" size={21} />
          </div>
          <p className="mt-3 text-3xl font-bold text-slate-900">
            {recipes.filter((recipe) =>
              availableProducts.some((product) => product.id === recipe.productId)
            ).length}
          </p>
        </div>

        <div className="rounded-xl border border-slate-200 bg-white p-5 shadow-sm">
          <div className="flex items-center justify-between">
            <p className="text-sm text-slate-500">Missing Recipes</p>
            <AlertCircle className="text-red-600" size={21} />
          </div>
          <p className="mt-3 text-3xl font-bold text-slate-900">
            {missingRecipes.length}
          </p>
        </div>
      </div>

      {/* Search and Filter */}
      <div className="flex flex-col gap-3 rounded-xl border border-slate-200 bg-white p-4 shadow-sm sm:flex-row">
        <div className="relative flex-1">
          <Search
            size={18}
            className="absolute left-3 top-1/2 -translate-y-1/2 text-slate-400"
          />
          <input
            value={search}
            onChange={(event) => setSearch(event.target.value)}
            placeholder="Search products by name or code..."
            className="w-full rounded-lg border border-slate-300 py-2.5 pl-10 pr-4 text-sm outline-none focus:border-amber-600 focus:ring-2 focus:ring-amber-100"
          />
        </div>

        <select
          value={statusFilter}
          onChange={(event) => setStatusFilter(event.target.value)}
          className="rounded-lg border border-slate-300 px-4 py-2.5 text-sm outline-none focus:border-amber-600"
        >
          <option value="ALL">All Products</option>
          <option value="CONFIGURED">Recipe Configured</option>
          <option value="MISSING">Recipe Missing</option>
        </select>
      </div>

      {/* Product Recipe Table */}
      <div className="overflow-hidden rounded-xl border border-slate-200 bg-white shadow-sm">
        <div className="border-b border-slate-200 px-5 py-4">
          <h2 className="font-semibold text-slate-900">
            Product Recipe Status
          </h2>
          <p className="mt-1 text-xs text-slate-500">
            {filteredProducts.length} products displayed
          </p>
        </div>

        <div className="overflow-x-auto">
          <table className="w-full min-w-[760px] text-left text-sm">
            <thead className="bg-slate-50 text-xs uppercase text-slate-500">
              <tr>
                <th className="px-5 py-4">Product</th>
                <th className="px-5 py-4">Product Code</th>
                <th className="px-5 py-4">Recipe Status</th>
                <th className="px-5 py-4">Ingredients</th>
                <th className="px-5 py-4 text-right">Actions</th>
              </tr>
            </thead>

            <tbody className="divide-y divide-slate-100">
              {filteredProducts.map((product) => {
                const recipe = getRecipeForProduct(product.id)

                return (
                  <tr key={product.id} className="hover:bg-slate-50">
                    <td className="px-5 py-4">
                      <div className="font-semibold text-slate-900">
                        {product.productName}
                      </div>
                      <div className="mt-1 text-xs text-slate-500">
                        {product.category}
                      </div>
                    </td>

                    <td className="px-5 py-4 text-slate-600">
                      {product.productCode}
                    </td>

                    <td className="px-5 py-4">
                      {recipe ? (
                        <span className="inline-flex items-center gap-1.5 rounded-full bg-green-50 px-3 py-1 text-xs font-semibold text-green-700">
                          <CheckCircle2 size={14} />
                          Configured
                        </span>
                      ) : (
                        <span className="inline-flex items-center gap-1.5 rounded-full bg-red-50 px-3 py-1 text-xs font-semibold text-red-700">
                          <AlertCircle size={14} />
                          Missing
                        </span>
                      )}
                    </td>

                    <td className="px-5 py-4 text-slate-600">
                      {recipe
                        ? `${recipe.ingredients.length} ingredients`
                        : 'Not configured'}
                    </td>

                    <td className="px-5 py-4">
                      <div className="flex justify-end gap-2">
                        {recipe ? (
                          <>
                            <button
                              onClick={() => openEditModal(recipe)}
                              title="Edit recipe"
                              className="rounded-lg border border-slate-200 p-2 text-blue-600 hover:bg-blue-50"
                            >
                              <Edit size={16} />
                            </button>

                            <button
                              onClick={() => void handleDelete(recipe)}
                              title="Delete recipe"
                              className="rounded-lg border border-slate-200 p-2 text-red-600 hover:bg-red-50"
                            >
                              <Trash2 size={16} />
                            </button>
                          </>
                        ) : (
                          <button
                            onClick={() => {
                              resetForm()
                              setSelectedProduct(String(product.id))
                              setShowModal(true)
                            }}
                            className="rounded-lg bg-amber-700 px-3 py-2 text-xs font-semibold text-white hover:bg-amber-800"
                          >
                            Create Recipe
                          </button>
                        )}
                      </div>
                    </td>
                  </tr>
                )
              })}

              {filteredProducts.length === 0 && (
                <tr>
                  <td
                    colSpan={5}
                    className="px-5 py-12 text-center text-slate-500"
                  >
                    No products found.
                  </td>
                </tr>
              )}
            </tbody>
          </table>
        </div>
      </div>

      {/* Recipe Form Modal */}
      {showModal && (
        <div className="fixed inset-0 z-50 flex items-center justify-center overflow-y-auto bg-black/50 p-4">
          <div className="my-auto w-full max-w-3xl rounded-2xl bg-white shadow-2xl">

            <div className="flex items-center justify-between border-b border-slate-200 px-6 py-5">
              <div>
                <h2 className="text-xl font-bold text-slate-900">
                  {editingRecipe ? 'Edit Recipe' : 'Create Recipe'}
                </h2>
                <p className="mt-1 text-sm text-slate-500">
                  Configure the ingredients required for one product.
                </p>
              </div>

              <button
                onClick={closeModal}
                disabled={saving}
                className="rounded-lg p-2 text-slate-500 hover:bg-slate-100"
              >
                <X size={21} />
              </button>
            </div>

            <form onSubmit={handleSave} className="space-y-6 p-6">

              {error && (
                <div className="rounded-lg border border-red-200 bg-red-50 p-3 text-sm text-red-700">
                  {error}
                </div>
              )}

              {/* Product */}
              <div>
                <label className="mb-2 block text-sm font-semibold text-slate-700">
                  Select Product *
                </label>

                <select
                  value={selectedProduct}
                  onChange={(event) => setSelectedProduct(event.target.value)}
                  disabled={Boolean(editingRecipe) || saving}
                  required
                  className="w-full rounded-lg border border-slate-300 px-4 py-3 text-sm outline-none focus:border-amber-600 focus:ring-2 focus:ring-amber-100 disabled:bg-slate-100"
                >
                  <option value="">Choose a product</option>

                  {availableProducts
                    .filter((product) => {
                      if (editingRecipe) {
                        return product.id === editingRecipe.productId
                      }

                      return !recipeProductIds.has(product.id)
                    })
                    .map((product) => (
                      <option key={product.id} value={product.id}>
                        {product.productName} ({product.productCode})
                      </option>
                    ))}
                </select>
              </div>

              {/* Ingredients */}
              <div>
                <div className="mb-3 flex items-center justify-between">
                  <label className="text-sm font-semibold text-slate-700">
                    Ingredients *
                  </label>

                  <button
                    type="button"
                    onClick={addIngredientRow}
                    className="flex items-center gap-1 rounded-lg bg-amber-50 px-3 py-2 text-xs font-semibold text-amber-800 hover:bg-amber-100"
                  >
                    <Plus size={15} />
                    Add Ingredient
                  </button>
                </div>

                <div className="space-y-3">
                  {ingredientRows.map((row, index) => {
                    const selectedIngredient = ingredients.find(
                      (item) => item.id === Number(row.ingredientId)
                    )

                    return (
                      <div
                        key={index}
                        className="grid grid-cols-1 items-end gap-3 rounded-lg border border-slate-200 p-3 sm:grid-cols-[1fr_140px_40px]"
                      >
                        <div>
                          <label className="mb-1 block text-xs text-slate-500">
                            Ingredient
                          </label>

                          <select
                            value={row.ingredientId}
                            onChange={(event) =>
                              updateIngredientRow(
                                index,
                                'ingredientId',
                                event.target.value
                              )
                            }
                            required
                            disabled={saving}
                            className="w-full rounded-lg border border-slate-300 px-3 py-2.5 text-sm outline-none focus:border-amber-600"
                          >
                            <option value="">Select ingredient</option>

                            {ingredients.map((ingredient) => (
                              <option
                                key={ingredient.id}
                                value={ingredient.id}
                                disabled={ingredientRows.some(
                                  (other, otherIndex) =>
                                    otherIndex !== index &&
                                    other.ingredientId === String(ingredient.id)
                                )}
                              >
                                {ingredient.ingredientName}
                              </option>
                            ))}
                          </select>

                          {selectedIngredient && (
                            <p className="mt-1 text-xs text-slate-500">
                              Unit: {selectedIngredient.unit}
                            </p>
                          )}
                        </div>

                        <div>
                          <label className="mb-1 block text-xs text-slate-500">
                            Quantity
                          </label>

                          <input
                            type="number"
                            min="0.001"
                            step="any"
                            value={row.quantity}
                            onChange={(event) =>
                              updateIngredientRow(
                                index,
                                'quantity',
                                event.target.value
                              )
                            }
                            required
                            disabled={saving}
                            placeholder="e.g. 20"
                            className="w-full rounded-lg border border-slate-300 px-3 py-2.5 text-sm outline-none focus:border-amber-600"
                          />
                        </div>

                        <button
                          type="button"
                          onClick={() => removeIngredientRow(index)}
                          disabled={ingredientRows.length === 1 || saving}
                          title="Remove ingredient"
                          className="mb-0.5 rounded-lg p-2.5 text-red-500 hover:bg-red-50 disabled:cursor-not-allowed disabled:opacity-30"
                        >
                          <Trash2 size={17} />
                        </button>
                      </div>
                    )
                  })}
                </div>
              </div>

              {/* Instructions */}
              <div>
                <label className="mb-2 block text-sm font-semibold text-slate-700">
                  Preparation Instructions
                </label>

                <textarea
                  value={instructions}
                  onChange={(event) => setInstructions(event.target.value)}
                  disabled={saving}
                  rows={4}
                  maxLength={2000}
                  placeholder="Describe how to prepare this product..."
                  className="w-full resize-y rounded-lg border border-slate-300 px-4 py-3 text-sm outline-none focus:border-amber-600 focus:ring-2 focus:ring-amber-100"
                />

                <p className="mt-1 text-right text-xs text-slate-400">
                  {instructions.length}/2000 characters
                </p>
              </div>

              {/* Footer */}
              <div className="flex flex-col-reverse justify-end gap-3 border-t border-slate-200 pt-5 sm:flex-row">
                <button
                  type="button"
                  onClick={closeModal}
                  disabled={saving}
                  className="rounded-lg border border-slate-300 px-5 py-2.5 text-sm font-semibold text-slate-700 hover:bg-slate-50 disabled:opacity-50"
                >
                  Cancel
                </button>

                <button
                  type="submit"
                  disabled={saving}
                  className="flex items-center justify-center gap-2 rounded-lg bg-amber-700 px-5 py-2.5 text-sm font-semibold text-white hover:bg-amber-800 disabled:cursor-not-allowed disabled:opacity-60"
                >
                  {saving ? (
                    <RefreshCw size={17} className="animate-spin" />
                  ) : (
                    <Save size={17} />
                  )}

                  {saving
                    ? 'Saving...'
                    : editingRecipe
                      ? 'Update Recipe'
                      : 'Save Recipe'}
                </button>
              </div>
            </form>
          </div>
        </div>
      )}
    </div>
  )
}

export default RecipeManagement
