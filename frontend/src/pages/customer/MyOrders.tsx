
import { useCallback, useEffect, useState } from "react";
import { Link } from "react-router-dom";
import {
  RefreshCw,
  Package,
  Clock,
  CheckCircle,
  XCircle,
  ShoppingBag,
} from "lucide-react";
import { useAuth } from "../../context/AuthContext";

interface OrderItem {
  productId: number;
  productName: string;
  quantity: number;
  unitPrice: number;
  subtotal: number;
}

interface Order {
  id: number;
  branchId: number;
  branchName: string;
  totalAmount: number;
  status: string;
  items: OrderItem[];
  createdAt: string;
}

const API_URL = "http://localhost:8081";

function MyOrders() {
  const { token } = useAuth();

  const [orders, setOrders] = useState<Order[]>([]);
  const [loading, setLoading] = useState(true);
  const [error, setError] = useState("");

  const fetchOrders = useCallback(async () => {
    if (!token) {
      setError("Please log in again.");
      setLoading(false);
      return;
    }

    try {
      setLoading(true);
      setError("");

      const response = await fetch(`${API_URL}/api/orders/my`, {
        headers: {
          Authorization: `Bearer ${token}`,
          "Content-Type": "application/json",
        },
      });

      if (!response.ok) {
        throw new Error("Unable to fetch your orders.");
      }

      const data = await response.json();
      setOrders(Array.isArray(data) ? data : []);
    } catch (err) {
      setError(
        err instanceof Error ? err.message : "Something went wrong."
      );
    } finally {
      setLoading(false);
    }
  }, [token]);

  useEffect(() => {
    fetchOrders();
  }, [fetchOrders]);

  const activeOrders = orders.filter(
    (order) =>
      order.status === "PENDING" || order.status === "READY"
  );

  const getStatusStyle = (status: string) => {
    switch (status) {
      case "PENDING":
        return "bg-amber-100 text-amber-700";
      case "READY":
        return "bg-blue-100 text-blue-700";
      case "COMPLETED":
        return "bg-green-100 text-green-700";
      case "CANCELLED":
        return "bg-red-100 text-red-700";
      default:
        return "bg-slate-100 text-slate-700";
    }
  };

  const getProgress = (status: string) => {
    if (status === "PENDING") return 1;
    if (status === "READY") return 2;
    if (status === "COMPLETED") return 3;
    return 0;
  };

  const formatDate = (date: string) => {
    return new Date(date).toLocaleString("en-IN", {
      dateStyle: "medium",
      timeStyle: "short",
    });
  };

  const formatPrice = (amount: number) =>
    `₹${Number(amount).toFixed(2)}`;

  return (
    <section className="mx-auto max-w-5xl space-y-6">
      <div className="flex flex-wrap items-center justify-between gap-4">
        <div>
          <h1 className="text-3xl font-bold text-slate-900">
            My Orders
          </h1>
          <p className="mt-2 text-slate-500">
            Track your coffee orders and their status.
          </p>
        </div>

        <button
          onClick={fetchOrders}
          disabled={loading}
          className="flex items-center gap-2 rounded-lg border border-slate-300 bg-white px-4 py-2 text-sm font-medium hover:bg-slate-50 disabled:opacity-50"
        >
          <RefreshCw size={16} />
          Refresh Orders
        </button>
      </div>

      <div className="grid gap-4 sm:grid-cols-3">
        <div className="rounded-xl border bg-white p-5">
          <p className="text-sm text-slate-500">Active Orders</p>
          <p className="mt-2 text-2xl font-bold text-amber-600">
            {activeOrders.length}
          </p>
        </div>

        <div className="rounded-xl border bg-white p-5">
          <p className="text-sm text-slate-500">Completed Orders</p>
          <p className="mt-2 text-2xl font-bold text-green-600">
            {orders.filter((o) => o.status === "COMPLETED").length}
          </p>
        </div>

        <div className="rounded-xl border bg-white p-5">
          <p className="text-sm text-slate-500">Cancelled Orders</p>
          <p className="mt-2 text-2xl font-bold text-red-600">
            {orders.filter((o) => o.status === "CANCELLED").length}
          </p>
        </div>
      </div>

      {loading && (
        <div className="rounded-xl border bg-white p-10 text-center text-slate-500">
          Loading your orders...
        </div>
      )}

      {!loading && error && (
        <div className="rounded-xl border border-red-200 bg-red-50 p-5 text-red-700">
          {error}
          <button
            onClick={fetchOrders}
            className="ml-3 font-semibold underline"
          >
            Try again
          </button>
        </div>
      )}

      {!loading && !error && orders.length === 0 && (
        <div className="rounded-xl border border-dashed bg-white p-12 text-center">
          <ShoppingBag className="mx-auto mb-4 text-amber-700" size={40} />
          <h2 className="text-xl font-semibold">No Orders Yet</h2>
          <p className="mt-2 text-slate-500">
            Explore our menu and place your first order.
          </p>
          <Link
            to="/customer/menu"
            className="mt-5 inline-block rounded-lg bg-amber-800 px-6 py-3 font-medium text-white hover:bg-amber-900"
          >
            Explore Menu
          </Link>
        </div>
      )}

      {!loading && !error && orders.map((order) => {
        const progress = getProgress(order.status);

        return (
          <article
            key={order.id}
            className="overflow-hidden rounded-xl border bg-white shadow-sm"
          >
            <div className="flex flex-wrap items-start justify-between gap-4 border-b p-5">
              <div>
                <p className="text-xs uppercase text-slate-400">
                  Order ID
                </p>
                <h2 className="mt-1 text-lg font-bold">
                  #{order.id}
                </h2>
                <p className="mt-1 text-sm text-slate-500">
                  {order.branchName}
                </p>
                <p className="mt-1 text-xs text-slate-400">
                  {formatDate(order.createdAt)}
                </p>
              </div>

              <div className="text-right">
                <span
                  className={`rounded-full px-3 py-1 text-xs font-bold ${getStatusStyle(order.status)}`}
                >
                  {order.status}
                </span>
                <p className="mt-3 font-bold text-amber-800">
                  {formatPrice(order.totalAmount)}
                </p>
              </div>
            </div>

            {order.status !== "CANCELLED" && (
              <div className="px-5 py-6">
                <div className="flex items-center justify-between">
                  {[
                    { label: "Placed", icon: Package },
                    { label: "Ready", icon: Clock },
                    { label: "Completed", icon: CheckCircle },
                  ].map((step, index) => {
                    const StepIcon = step.icon;
                    const completed = progress >= index + 1;

                    return (
                      <div
                        key={step.label}
                        className="flex flex-1 flex-col items-center text-center"
                      >
                        <div
                          className={`flex h-10 w-10 items-center justify-center rounded-full ${
                            completed
                              ? "bg-green-100 text-green-700"
                              : "bg-slate-100 text-slate-400"
                          }`}
                        >
                          <StepIcon size={19} />
                        </div>
                        <span
                          className={`mt-2 text-xs ${
                            completed
                              ? "font-semibold text-green-700"
                              : "text-slate-400"
                          }`}
                        >
                          {step.label}
                        </span>
                      </div>
                    );
                  })}
                </div>

                <div className="mt-4 h-2 overflow-hidden rounded-full bg-slate-100">
                  <div
                    className="h-full rounded-full bg-green-500 transition-all"
                    style={{
                      width: `${(progress / 3) * 100}%`,
                    }}
                  />
                </div>
              </div>
            )}

            {order.status === "CANCELLED" && (
              <div className="flex items-center gap-2 bg-red-50 p-4 text-sm text-red-700">
                <XCircle size={18} />
                This order was cancelled.
              </div>
            )}

            <div className="border-t px-5 py-4">
              <h3 className="mb-3 font-semibold text-slate-800">
                Order Items
              </h3>

              <div className="space-y-3">
                {order.items?.map((item, index) => (
                  <div
                    key={`${item.productId}-${index}`}
                    className="flex items-center justify-between gap-3 text-sm"
                  >
                    <div>
                      <p className="font-medium text-slate-800">
                        {item.productName}
                      </p>
                      <p className="text-slate-500">
                        Quantity: {item.quantity}
                      </p>
                    </div>

                    <p className="font-semibold">
                      {formatPrice(item.subtotal)}
                    </p>
                  </div>
                ))}
              </div>
            </div>
          </article>
        );
      })}
    </section>
  );
}

export default MyOrders;
