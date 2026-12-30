
import { useEffect, useMemo, useState } from 'react'
import {
  Coffee,
  Search,
  RefreshCw,
  ShoppingCart,
  Check,
} from 'lucide-react'
import { useAuth } from '../../context/AuthContext'
import { useCart, type CartProduct } from '../../context/CartContext'

const API_URL = (
  import.meta.env.VITE_API_BASE_URL || 'http://localhost:8081'
).replace(/\/+$/, '')

function CustomerMenu() {
  const { token } = useAuth()
  const { addToCart, items } = useCart()

  const [products, setProducts] = useState<CartProduct[]>([])
  const [loading, setLoading] = useState(true)
  const [error, setError] = useState('')
  const [search, setSearch] = useState('')
  const [selectedCategory, setSelectedCategory] = useState('All')
  const [addedProduct, setAddedProduct] = useState<number | null>(null)

  const fetchProducts = async () => {
    try {
      setLoading(true)
      setError('')

      const response = await fetch(
        `${API_URL}/api/products/available`,
        {
          headers: {
            Authorization: `Bearer ${token}`,
          },
        }
      )

      if (!response.ok) {
        throw new Error(
          response.status === 401 || response.status === 403
            ? 'You are not authorized to view the menu.'
            : 'Unable to load products.'
        )
      }

      const data = await response.json()
      setProducts(Array.isArray(data) ? data : [])
    } catch (err) {
      setError(
        err instanceof Error ? err.message : 'Something went wrong.'
      )
    } finally {
      setLoading(false)
    }
  }

  useEffect(() => {
    if (token) {
      fetchProducts()
    } else {
      setError('Please log in to view the menu.')
      setLoading(false)
    }
  }, [token])

  const categories = useMemo(() => {
    const unique = Array.from(
      new Set(products.map((product) => product.category).filter(Boolean))
    )
    return ['All', ...unique]
  }, [products])

  const filteredProducts = useMemo(() => {
    const term = search.toLowerCase().trim()

    return products.filter((product) => {
      const matchesCategory =
        selectedCategory === 'All' ||
        product.category === selectedCategory

      const matchesSearch =
        product.productName.toLowerCase().includes(term) ||
        (product.description || '').toLowerCase().includes(term) ||
        product.productCode.toLowerCase().includes(term)

      return matchesCategory && matchesSearch
    })
  }, [products, search, selectedCategory])

  const handleAddToCart = (product: CartProduct) => {
    addToCart(product)
    setAddedProduct(product.id)

    window.setTimeout(() => {
      setAddedProduct((current) =>
        current === product.id ? null : current
      )
    }, 1200)
  }

  return (
    <section className="space-y-8">
      <div>
        <div className="flex items-center gap-2 text-amber-800">
          <Coffee size={22} />
          <span className="text-sm font-semibold uppercase tracking-wider">
            BrewOps Coffee Collection
          </span>
        </div>

        <h1 className="mt-3 text-3xl font-bold text-slate-900">
          Explore Our Menu
        </h1>

        <p className="mt-2 text-slate-500">
          Discover your favourite coffee, beverages and delicious treats.
        </p>
      </div>

      <div className="flex flex-col gap-4 sm:flex-row">
        <div className="relative flex-1">
          <Search
            size={19}
            className="absolute left-4 top-1/2 -translate-y-1/2 text-slate-400"
          />

          <input
            value={search}
            onChange={(event) => setSearch(event.target.value)}
            placeholder="Search coffee and beverages..."
            className="w-full rounded-xl border border-slate-200 bg-white py-3 pl-11 pr-4 text-sm outline-none focus:border-amber-700"
          />
        </div>

        <button
          onClick={fetchProducts}
          disabled={loading}
          className="flex items-center justify-center gap-2 rounded-xl border border-slate-200 bg-white px-5 py-3 text-sm font-medium hover:bg-slate-50 disabled:opacity-50"
        >
          <RefreshCw size={17} className={loading ? 'animate-spin' : ''} />
          Refresh
        </button>
      </div>

      {!loading && !error && products.length > 0 && (
        <div className="flex flex-wrap gap-2">
          {categories.map((category) => (
            <button
              key={category}
              onClick={() => setSelectedCategory(category)}
              className={`rounded-full px-5 py-2 text-sm font-medium ${
                selectedCategory === category
                  ? 'bg-amber-800 text-white'
                  : 'border border-slate-200 bg-white text-slate-600 hover:text-amber-800'
              }`}
            >
              {category}
            </button>
          ))}
        </div>
      )}

      {loading && (
        <div className="flex min-h-64 items-center justify-center rounded-2xl bg-white">
          <RefreshCw className="animate-spin text-amber-800" size={30} />
          <span className="ml-3 text-slate-500">Loading menu...</span>
        </div>
      )}

      {!loading && error && (
        <div className="rounded-xl border border-red-200 bg-red-50 p-6 text-center text-red-700">
          <p>{error}</p>
          <button
            onClick={fetchProducts}
            className="mt-4 rounded-lg bg-red-700 px-5 py-2 text-white"
          >
            Try Again
          </button>
        </div>
      )}

      {!loading && !error && products.length === 0 && (
        <div className="rounded-2xl border border-dashed border-slate-300 bg-white p-12 text-center">
          <Coffee size={40} className="mx-auto text-amber-800" />
          <h2 className="mt-4 font-semibold">Menu Coming Soon</h2>
          <p className="mt-2 text-sm text-slate-500">
            No available products at the moment.
          </p>
        </div>
      )}

      {!loading && !error && filteredProducts.length > 0 && (
        <>
          <div className="flex justify-between">
            <h2 className="text-lg font-semibold text-slate-800">
              Our Products
            </h2>
            <span className="text-sm text-slate-500">
              {filteredProducts.length} products
            </span>
          </div>

          <div className="grid grid-cols-1 gap-6 sm:grid-cols-2 lg:grid-cols-3">
            {filteredProducts.map((product) => {
              const quantityInCart =
                items.find((item) => item.product.id === product.id)?.quantity || 0

              return (
                <article
                  key={product.id}
                  className="overflow-hidden rounded-2xl border border-slate-200 bg-white shadow-sm transition hover:-translate-y-1 hover:shadow-lg"
                >
                  <div className="relative flex h-48 items-center justify-center overflow-hidden bg-amber-50">
                    {product.imageUrl ? (
                      <img
                        src={product.imageUrl}
                        alt={product.productName}
                        className="h-full w-full object-cover"
                        onError={(event) => {
                          event.currentTarget.style.display = 'none'
                        }}
                      />
                    ) : (
                      <Coffee size={55} className="text-amber-800" />
                    )}

                    <span className="absolute right-3 top-3 rounded-full bg-white/90 px-3 py-1 text-xs font-semibold text-amber-900">
                      {product.category}
                    </span>
                  </div>

                  <div className="p-5">
                    <div className="flex items-start justify-between gap-3">
                      <h3 className="text-lg font-bold text-slate-900">
                        {product.productName}
                      </h3>
                      <span className="shrink-0 font-bold text-amber-800">
                        ₹{Number(product.price).toFixed(2)}
                      </span>
                    </div>

                    <p className="mt-2 min-h-10 text-sm text-slate-500">
                      {product.description || 'Freshly prepared for you.'}
                    </p>

                    <div className="mt-4 flex items-center justify-between">
                      <span className="text-xs text-green-700">
                        ● Available
                      </span>

                      {quantityInCart > 0 && (
                        <span className="text-xs font-medium text-amber-800">
                          {quantityInCart} in cart
                        </span>
                      )}
                    </div>

                    <button
                      onClick={() => handleAddToCart(product)}
                      className="mt-4 flex w-full items-center justify-center gap-2 rounded-lg bg-amber-800 px-4 py-3 text-sm font-semibold text-white transition hover:bg-amber-900"
                    >
                      {addedProduct === product.id ? (
                        <>
                          <Check size={18} />
                          Added to Cart
                        </>
                      ) : (
                        <>
                          <ShoppingCart size={18} />
                          Add to Cart
                        </>
                      )}
                    </button>
                  </div>
                </article>
              )
            })}
          </div>
        </>
      )}

      {!loading &&
        !error &&
        products.length > 0 &&
        filteredProducts.length === 0 && (
          <div className="rounded-xl bg-white p-12 text-center">
            <h2 className="font-semibold">No products found</h2>
            <p className="mt-2 text-sm text-slate-500">
              Try another search or category.
            </p>
          </div>
        )}
    </section>
  )
}

export default CustomerMenu
