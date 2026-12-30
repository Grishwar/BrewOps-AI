
import { useEffect, useMemo, useState } from 'react'
import { Plus, Search, X, RefreshCw, Pencil, Trash2 } from 'lucide-react'
import { useAuth } from '../../context/AuthContext'

const API_URL = (
  import.meta.env.VITE_API_BASE_URL || 'http://localhost:8081'
).replace(/\/+$/, '')

interface Product {
  id: number
  productName: string
  productCode: string
  description: string
  category: string
  price: number
  imageUrl: string | null
  available: boolean
}

interface ProductForm {
  productName: string
  productCode: string
  description: string
  category: string
  price: string
  imageUrl: string
}

const emptyForm: ProductForm = {
  productName: '',
  productCode: '',
  description: '',
  category: 'Coffee',
  price: '',
  imageUrl: '',
}

function Products() {
  const { token } = useAuth()

  const [products, setProducts] = useState<Product[]>([])
  const [loading, setLoading] = useState(true)
  const [saving, setSaving] = useState(false)
  const [search, setSearch] = useState('')
  const [showForm, setShowForm] = useState(false)
  const [editingProduct, setEditingProduct] = useState<number | null>(null)
  const [form, setForm] = useState<ProductForm>(emptyForm)
  const [error, setError] = useState('')
  const [success, setSuccess] = useState('')

  const fetchProducts = async () => {
    if (!token) return

    try {
      setLoading(true)
      setError('')

      const response = await fetch(`${API_URL}/api/products`, {
        headers: {
          Authorization: `Bearer ${token}`,
        },
      })

      if (!response.ok) {
        throw new Error('Unable to load products.')
      }

      const data = await response.json()
      setProducts(Array.isArray(data) ? data : [])
    } catch (err) {
      setError(err instanceof Error ? err.message : 'Something went wrong.')
    } finally {
      setLoading(false)
    }
  }

  useEffect(() => {
    void fetchProducts()
  }, [token])

  const filteredProducts = useMemo(() => {
    const term = search.toLowerCase().trim()

    return products.filter((product) =>
      `${product.productName} ${product.productCode} ${product.category}`
        .toLowerCase()
        .includes(term)
    )
  }, [products, search])

  const openAddForm = () => {
    setEditingProduct(null)
    setForm(emptyForm)
    setError('')
    setSuccess('')
    setShowForm(true)
  }

  const openEditForm = (product: Product) => {
    setEditingProduct(product.id)
    setForm({
      productName: product.productName,
      productCode: product.productCode,
      description: product.description || '',
      category: product.category,
      price: String(product.price),
      imageUrl: product.imageUrl || '',
    })
    setError('')
    setSuccess('')
    setShowForm(true)
  }

  const handleSubmit = async (event: React.FormEvent<HTMLFormElement>) => {
    event.preventDefault()

    if (!token) return

    try {
      setSaving(true)
      setError('')
      setSuccess('')

      const payload = {
        productName: form.productName.trim(),
        productCode: form.productCode.trim().toUpperCase(),
        description: form.description.trim(),
        category: form.category.trim(),
        price: Number(form.price),
        imageUrl: form.imageUrl.trim() || null,
      }

      const response = await fetch(
        editingProduct
          ? `${API_URL}/api/products/${editingProduct}`
          : `${API_URL}/api/products`,
        {
          method: editingProduct ? 'PUT' : 'POST',
          headers: {
            'Content-Type': 'application/json',
            Authorization: `Bearer ${token}`,
          },
          body: JSON.stringify(payload),
        }
      )

      if (!response.ok) {
        const message = await response.text()
        throw new Error(message || 'Unable to save product.')
      }

      setShowForm(false)
      setForm(emptyForm)
      setSuccess(
        editingProduct
          ? 'Product updated successfully.'
          : 'Product added successfully.'
      )

      await fetchProducts()
    } catch (err) {
      setError(err instanceof Error ? err.message : 'Unable to save product.')
    } finally {
      setSaving(false)
    }
  }

  const handleDeactivate = async (product: Product) => {
    if (!token) return

    if (!window.confirm(`Deactivate ${product.productName}?`)) return

    try {
      setError('')
      setSuccess('')

      const response = await fetch(
        `${API_URL}/api/products/${product.id}`,
        {
          method: 'DELETE',
          headers: {
            Authorization: `Bearer ${token}`,
          },
        }
      )

      if (!response.ok) {
        const message = await response.text()
        throw new Error(message || 'Unable to deactivate product.')
      }

      setSuccess(`${product.productName} deactivated successfully.`)
      await fetchProducts()
    } catch (err) {
      setError(err instanceof Error ? err.message : 'Unable to deactivate product.')
    }
  }

  return (
    <div className="space-y-6">

      <div className="flex flex-wrap items-center justify-between gap-4">
        <div>
          <h1 className="text-2xl font-bold text-slate-900">
            Product Management
          </h1>
          <p className="mt-1 text-sm text-slate-500">
            Manage coffeehouse products and pricing.
          </p>
        </div>

        <button
          onClick={openAddForm}
          className="flex items-center gap-2 rounded-lg bg-amber-800 px-4 py-2.5 text-sm text-white hover:bg-amber-900"
        >
          <Plus size={18} />
          Add Product
        </button>
      </div>

      {error && (
        <div className="rounded-lg border border-red-200 bg-red-50 p-3 text-sm text-red-700">
          {error}
        </div>
      )}

      {success && (
        <div className="rounded-lg border border-green-200 bg-green-50 p-3 text-sm text-green-700">
          {success}
        </div>
      )}

      <div className="flex flex-wrap items-center gap-3">
        <div className="flex max-w-sm flex-1 items-center gap-3 rounded-lg border border-slate-200 bg-white px-4 py-3">
          <Search size={18} className="text-slate-400" />
          <input
            value={search}
            onChange={(event) => setSearch(event.target.value)}
            placeholder="Search products..."
            className="w-full text-sm outline-none"
          />
        </div>

        <button
          onClick={() => void fetchProducts()}
          disabled={loading}
          className="flex items-center gap-2 rounded-lg border border-slate-200 bg-white px-4 py-3 text-sm hover:bg-slate-50"
        >
          <RefreshCw size={16} className={loading ? 'animate-spin' : ''} />
          Refresh
        </button>
      </div>

      <div className="overflow-hidden rounded-xl border border-slate-200 bg-white">
        {loading ? (
          <div className="flex justify-center gap-3 p-12 text-slate-500">
            <RefreshCw className="animate-spin" size={20} />
            Loading products...
          </div>
        ) : filteredProducts.length === 0 ? (
          <div className="p-12 text-center text-sm text-slate-500">
            No products found.
          </div>
        ) : (
          <div className="overflow-x-auto">
            <table className="w-full text-left text-sm">
              <thead className="bg-slate-50 text-slate-500">
                <tr>
                  <th className="p-4">Product</th>
                  <th className="p-4">Code</th>
                  <th className="p-4">Category</th>
                  <th className="p-4">Price</th>
                  <th className="p-4">Status</th>
                  <th className="p-4">Actions</th>
                </tr>
              </thead>

              <tbody>
                {filteredProducts.map((product) => (
                  <tr key={product.id} className="border-t border-slate-100">
                    <td className="p-4 font-medium text-slate-800">
                      {product.productName}
                    </td>

                    <td className="p-4 text-slate-500">
                      {product.productCode}
                    </td>

                    <td className="p-4 text-slate-600">
                      {product.category}
                    </td>

                    <td className="p-4 font-semibold text-slate-800">
                      ₹{Number(product.price).toFixed(2)}
                    </td>

                    <td className="p-4">
                      <span
                        className={`rounded-full px-3 py-1 text-xs ${
                          product.available
                            ? 'bg-emerald-50 text-emerald-700'
                            : 'bg-red-50 text-red-700'
                        }`}
                      >
                        {product.available ? 'Available' : 'Unavailable'}
                      </span>
                    </td>

                    <td className="p-4">
                      <div className="flex items-center gap-2">
                        <button
                          onClick={() => openEditForm(product)}
                          className="rounded-lg p-2 text-amber-800 hover:bg-amber-50"
                          title="Edit product"
                        >
                          <Pencil size={16} />
                        </button>

                        {product.available && (
                          <button
                            onClick={() => void handleDeactivate(product)}
                            className="rounded-lg p-2 text-red-600 hover:bg-red-50"
                            title="Deactivate product"
                          >
                            <Trash2 size={16} />
                          </button>
                        )}
                      </div>
                    </td>
                  </tr>
                ))}
              </tbody>
            </table>
          </div>
        )}
      </div>

      {showForm && (
        <div className="fixed inset-0 z-50 flex items-center justify-center overflow-y-auto bg-black/40 p-4">
          <div className="my-8 w-full max-w-xl rounded-2xl bg-white p-6 shadow-xl">

            <div className="mb-6 flex items-center justify-between">
              <h2 className="text-xl font-bold text-slate-900">
                {editingProduct ? 'Edit Product' : 'Add New Product'}
              </h2>

              <button
                onClick={() => setShowForm(false)}
                className="rounded-lg p-2 text-slate-500 hover:bg-slate-100"
              >
                <X size={20} />
              </button>
            </div>

            <form onSubmit={handleSubmit} className="space-y-4">

              <div>
                <label className="mb-1 block text-sm font-medium text-slate-700">
                  Product Name
                </label>
                <input
                  required
                  maxLength={100}
                  value={form.productName}
                  onChange={(event) =>
                    setForm({ ...form, productName: event.target.value })
                  }
                  className="w-full rounded-lg border border-slate-200 px-3 py-2.5 outline-none focus:border-amber-700"
                  placeholder="e.g. Cafe Latte"
                />
              </div>

              <div>
                <label className="mb-1 block text-sm font-medium text-slate-700">
                  Product Code
                </label>
                <input
                  required
                  maxLength={30}
                  value={form.productCode}
                  onChange={(event) =>
                    setForm({ ...form, productCode: event.target.value })
                  }
                  className="w-full rounded-lg border border-slate-200 px-3 py-2.5 outline-none focus:border-amber-700"
                  placeholder="e.g. COF002"
                />
              </div>

              <div className="grid grid-cols-1 gap-4 sm:grid-cols-2">
                <div>
                  <label className="mb-1 block text-sm font-medium text-slate-700">
                    Category
                  </label>
                  <select
                    value={form.category}
                    onChange={(event) =>
                      setForm({ ...form, category: event.target.value })
                    }
                    className="w-full rounded-lg border border-slate-200 bg-white px-3 py-2.5"
                  >
                    <option>Coffee</option>
                    <option>Beverages</option>
                    <option>Desserts</option>
                    <option>Food</option>
                    <option>Snacks</option>
                  </select>
                </div>

                <div>
                  <label className="mb-1 block text-sm font-medium text-slate-700">
                    Price (₹)
                  </label>
                  <input
                    required
                    type="number"
                    min="0.01"
                    step="0.01"
                    value={form.price}
                    onChange={(event) =>
                      setForm({ ...form, price: event.target.value })
                    }
                    className="w-full rounded-lg border border-slate-200 px-3 py-2.5"
                    placeholder="200"
                  />
                </div>
              </div>

              <div>
                <label className="mb-1 block text-sm font-medium text-slate-700">
                  Description
                </label>
                <textarea
                  rows={3}
                  value={form.description}
                  onChange={(event) =>
                    setForm({ ...form, description: event.target.value })
                  }
                  className="w-full rounded-lg border border-slate-200 px-3 py-2.5"
                  placeholder="Describe the product..."
                />
              </div>

              <div>
                <label className="mb-1 block text-sm font-medium text-slate-700">
                  Image URL
                </label>
                <input
                  type="url"
                  maxLength={500}
                  value={form.imageUrl}
                  onChange={(event) =>
                    setForm({ ...form, imageUrl: event.target.value })
                  }
                  className="w-full rounded-lg border border-slate-200 px-3 py-2.5"
                  placeholder="https://..."
                />
              </div>

              {error && (
                <p className="text-sm text-red-600">{error}</p>
              )}

              <div className="flex justify-end gap-3 pt-3">
                <button
                  type="button"
                  onClick={() => setShowForm(false)}
                  className="rounded-lg border border-slate-200 px-4 py-2.5 text-sm"
                >
                  Cancel
                </button>

                <button
                  type="submit"
                  disabled={saving}
                  className="rounded-lg bg-amber-800 px-5 py-2.5 text-sm font-semibold text-white hover:bg-amber-900 disabled:opacity-50"
                >
                  {saving ? 'Saving...' : editingProduct ? 'Update Product' : 'Save Product'}
                </button>
              </div>

            </form>
          </div>
        </div>
      )}

    </div>
  )
}

export default Products
