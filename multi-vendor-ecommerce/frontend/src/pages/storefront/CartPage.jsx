import { useEffect, useState } from 'react';
import { Link, useNavigate } from 'react-router-dom';
import { Trash2 } from 'lucide-react';
import { cartApi } from '../../api/cartApi';

export default function CartPage() {
  const navigate = useNavigate();
  const [cart, setCart] = useState(null);
  const [wishlist, setWishlist] = useState([]);
  const [error, setError] = useState('');
  const [loading, setLoading] = useState(true);

  const loadData = async () => {
    setLoading(true);
    setError('');
    try {
      const [c, w] = await Promise.all([cartApi.getCart(), cartApi.getWishlist()]);
      setCart(c);
      setWishlist(w);
    } catch (err) {
      setError(err.message);
    } finally {
      setLoading(false);
    }
  };

  useEffect(() => {
    loadData();
  }, []);

  const updateQty = async (itemId, qty) => {
    if (qty < 1) return;
    try {
      const updated = await cartApi.updateQuantity(itemId, qty);
      setCart(updated);
    } catch (err) {
      setError(err.message);
    }
  };

  const removeItem = async (itemId) => {
    try {
      const updated = await cartApi.removeItem(itemId);
      setCart(updated);
    } catch (err) {
      setError(err.message);
    }
  };

  const moveWishlistToCart = async (productId) => {
    try {
      await cartApi.addItem(productId, 1);
      await cartApi.removeFromWishlist(productId);
      await loadData();
    } catch (err) {
      setError(err.message);
    }
  };

  if (loading) return <div className="py-12 text-center text-sm text-slate-500">Loading cart...</div>;

  return (
    <div className="grid gap-8 lg:grid-cols-3">
      <div className="space-y-4 lg:col-span-2">
        <h1 className="text-2xl font-bold text-slate-900">Your Shopping Cart</h1>
        {error && <div className="rounded-lg bg-red-50 p-3 text-sm text-red-700">{error}</div>}

        {!cart?.items?.length ? (
          <div className="rounded-2xl border border-dashed border-slate-300 bg-white p-10 text-center text-sm text-slate-500">
            Your cart is empty.{' '}
            <Link to="/" className="font-semibold text-indigo-600 hover:underline">
              Browse products
            </Link>
          </div>
        ) : (
          <div className="divide-y divide-slate-200 rounded-2xl border border-slate-200 bg-white">
            {cart.items.map((item) => (
              <div key={item.itemId} className="flex flex-wrap items-center justify-between gap-4 p-4">
                <div>
                  <Link to={`/products/${item.productId}`} className="font-semibold text-slate-900 hover:text-indigo-600">
                    {item.productName}
                  </Link>
                  <p className="text-xs text-slate-500">
                    SKU: {item.sku} • ₹{Number(item.unitPrice).toFixed(2)} each
                  </p>
                </div>

                <div className="flex items-center gap-3">
                  <div className="flex items-center rounded-lg border border-slate-300">
                    <button
                      onClick={() => updateQty(item.itemId, item.quantity - 1)}
                      className="px-2.5 py-1 text-sm hover:bg-slate-100"
                    >
                      -
                    </button>
                    <span className="px-3 text-sm font-medium">{item.quantity}</span>
                    <button
                      onClick={() => updateQty(item.itemId, item.quantity + 1)}
                      className="px-2.5 py-1 text-sm hover:bg-slate-100"
                    >
                      +
                    </button>
                  </div>

                  <span className="w-24 text-right font-semibold text-slate-900">
                    ₹{Number(item.lineTotal).toFixed(2)}
                  </span>

                  <button
                    onClick={() => removeItem(item.itemId)}
                    className="rounded-lg p-2 text-slate-400 hover:bg-red-50 hover:text-red-600"
                  >
                    <Trash2 className="h-4 w-4" />
                  </button>
                </div>
              </div>
            ))}
          </div>
        )}

        {/* Saved Wishlist */}
        {wishlist.length > 0 && (
          <div className="mt-8 space-y-3">
            <h2 className="text-lg font-semibold text-slate-900">Saved Wishlist ({wishlist.length})</h2>
            <div className="divide-y divide-slate-200 rounded-2xl border border-slate-200 bg-white">
              {wishlist.map((w) => (
                <div key={w.id} className="flex items-center justify-between p-4">
                  <div>
                    <Link to={`/products/${w.productId}`} className="font-medium text-slate-900 hover:underline">
                      {w.productName}
                    </Link>
                    <p className="text-xs text-slate-500">₹{Number(w.price).toFixed(2)}</p>
                  </div>
                  <button
                    onClick={() => moveWishlistToCart(w.productId)}
                    className="rounded-lg border border-indigo-600 px-3 py-1.5 text-xs font-semibold text-indigo-600 hover:bg-indigo-50"
                  >
                    Move to Cart
                  </button>
                </div>
              ))}
            </div>
          </div>
        )}
      </div>

      {/* Summary Card */}
      <div className="h-fit rounded-2xl border border-slate-200 bg-white p-6 shadow-sm">
        <h2 className="text-lg font-semibold text-slate-900">Order Summary</h2>
        <div className="mt-4 space-y-2 text-sm text-slate-600">
          <div className="flex justify-between">
            <span>Total Items</span>
            <span>{cart?.totalQuantity ?? 0}</span>
          </div>
          <div className="flex justify-between border-t border-slate-200 pt-3 text-base font-bold text-slate-900">
            <span>Subtotal</span>
            <span>₹{Number(cart?.cartTotal ?? 0).toFixed(2)}</span>
          </div>
        </div>

        <button
          disabled={!cart?.items?.length}
          onClick={() => navigate('/checkout')}
          className="mt-6 w-full rounded-lg bg-indigo-600 py-2.5 text-sm font-semibold text-white hover:bg-indigo-700 disabled:opacity-40"
        >
          Proceed to Checkout
        </button>
      </div>
    </div>
  );
}