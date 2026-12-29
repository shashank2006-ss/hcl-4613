import { useEffect, useState } from 'react';
import { Link, useNavigate } from 'react-router-dom';
import { Bell, LogOut, Package, Shield, ShoppingCart, Store, User } from 'lucide-react';
import { cartApi } from '../api/cartApi';
import { useAuth } from '../context/AuthContext';

export default function Navbar() {
  const { isAuthenticated, user, hasRole, logout } = useAuth();
  const navigate = useNavigate();
  const [cartCount, setCartCount] = useState(0);

  useEffect(() => {
    const syncCartCount = () => {
      if (!isAuthenticated || !localStorage.getItem('ecommerce_auth')) {
        setCartCount(0);
        return;
      }
      cartApi
        .getCart()
        .then((c) => setCartCount(c?.totalQuantity ?? 0))
        .catch(() => setCartCount(0));
    };

    syncCartCount();
    window.addEventListener('cart:updated', syncCartCount);
    return () => window.removeEventListener('cart:updated', syncCartCount);
  }, [isAuthenticated]);

  const handleLogout = async () => {
    navigate('/login', { replace: true, state: null });
    await logout();
  };

  return (
    <header className="sticky top-0 z-30 border-b border-slate-200/80 bg-white/95 backdrop-blur">
      <div className="mx-auto flex h-16 max-w-7xl items-center justify-between px-4 sm:px-6">
        <Link to="/" className="flex items-center gap-2.5 text-lg font-extrabold tracking-tight text-slate-900">
          <span className="flex h-9 w-9 items-center justify-center rounded-xl bg-indigo-600 text-white shadow-xs">
            <Store className="h-5 w-5" />
          </span>
          <span>
            Market<span className="text-indigo-600">Hub</span>
          </span>
        </Link>

        <nav className="flex flex-wrap items-center gap-1.5 sm:gap-2.5 text-sm font-medium text-slate-700">
          <Link to="/" className="rounded-xl px-3 py-1.5 transition hover:bg-slate-100">
            Shop
          </Link>

          {isAuthenticated ? (
            <>
              <Link to="/cart" className="relative flex items-center gap-1.5 rounded-xl px-3 py-1.5 transition hover:bg-slate-100">
                <ShoppingCart className="h-4 w-4 text-slate-600" />
                <span>Cart</span>
                {cartCount > 0 && (
                  <span className="inline-flex h-5 min-w-5 items-center justify-center rounded-full bg-indigo-600 px-1.5 text-[11px] font-bold text-white">
                    {cartCount}
                  </span>
                )}
              </Link>
              <Link to="/orders" className="flex items-center gap-1.5 rounded-xl px-3 py-1.5 transition hover:bg-slate-100">
                <Package className="h-4 w-4 text-slate-600" />
                <span>Orders</span>
              </Link>

              {hasRole('ROLE_VENDOR') ? (
                <Link to="/vendor" className="flex items-center gap-1.5 rounded-xl bg-indigo-50 px-3 py-1.5 font-semibold text-indigo-700 transition hover:bg-indigo-100">
                  <Store className="h-4 w-4" />
                  <span>Vendor Hub</span>
                </Link>
              ) : (
                !hasRole('ROLE_ADMIN') && (
                  <Link to="/vendor/apply" className="rounded-xl border border-indigo-200 px-3 py-1.5 font-semibold text-indigo-600 transition hover:bg-indigo-50">
                    Become a Seller
                  </Link>
                )
              )}

              {hasRole('ROLE_ADMIN') && (
                <Link to="/admin" className="flex items-center gap-1.5 rounded-xl bg-amber-50 px-3 py-1.5 font-semibold text-amber-800 transition hover:bg-amber-100">
                  <Shield className="h-4 w-4" />
                  <span>Admin</span>
                </Link>
              )}

              <Link
                to="/account"
                className="flex items-center gap-1.5 rounded-xl border border-slate-200 bg-slate-50 px-3 py-1.5 text-xs font-semibold text-slate-700 transition hover:bg-slate-100"
                title={user?.displayContact}
              >
                <Bell className="h-3.5 w-3.5 text-slate-500" />
                <User className="h-3.5 w-3.5 text-indigo-600" />
                <span className="hidden md:inline max-w-[130px] truncate">{user?.displayContact || 'Account'}</span>
              </Link>

              <button
                onClick={handleLogout}
                className="flex items-center gap-1 rounded-xl border border-slate-200 px-3 py-1.5 text-slate-600 transition hover:bg-red-50 hover:border-red-200 hover:text-red-700"
              >
                <LogOut className="h-4 w-4" />
                <span className="hidden sm:inline">Logout</span>
              </button>
            </>
          ) : (
            <>
              <Link to="/login" className="rounded-xl px-3.5 py-1.5 font-semibold text-slate-700 transition hover:bg-slate-100">
                Login
              </Link>
              <Link to="/register" className="rounded-xl bg-indigo-600 px-4 py-1.5 font-semibold text-white shadow-xs transition hover:bg-indigo-700">
                Sign Up
              </Link>
            </>
          )}
        </nav>
      </div>
    </header>
  );
}
