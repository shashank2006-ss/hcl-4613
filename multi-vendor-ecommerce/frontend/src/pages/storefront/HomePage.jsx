import { useEffect, useState } from 'react';
import { Link } from 'react-router-dom';
import { BadgeCheck, Search, ShieldCheck, Smartphone, Store, Truck, X } from 'lucide-react';
import { catalogApi } from '../../api/catalogApi';
import { useAuth } from '../../context/AuthContext';
import ProductCard from '../../components/ProductCard';

export default function HomePage() {
  const { isAuthenticated, hasRole } = useAuth();
  const [categories, setCategories] = useState([]);
  const [productsPage, setProductsPage] = useState({ content: [], totalPages: 0, number: 0 });
  const [filters, setFilters] = useState({
    q: '',
    categoryId: '',
    minPrice: '',
    maxPrice: '',
    sort: 'createdAt,desc',
    page: 0,
  });
  const [searchInput, setSearchInput] = useState('');
  const [loading, setLoading] = useState(true);
  const [error, setError] = useState('');

  useEffect(() => {
    catalogApi.getCategories().then(setCategories).catch(() => {});
  }, []);

  useEffect(() => {
    let active = true;
    setLoading(true);
    setError('');

    catalogApi
      .searchProducts(filters)
      .then((data) => {
        if (active) setProductsPage(data);
      })
      .catch((err) => {
        if (active) setError(err.message);
      })
      .finally(() => {
        if (active) setLoading(false);
      });

    return () => {
      active = false;
    };
  }, [filters]);

  const handleSearch = (e) => {
    e.preventDefault();
    setFilters((prev) => ({ ...prev, q: searchInput.trim(), page: 0 }));
  };

  const clearFilters = () => {
    setSearchInput('');
    setFilters({ q: '', categoryId: '', minPrice: '', maxPrice: '', sort: 'createdAt,desc', page: 0 });
  };

  const hasActiveFilters = Boolean(filters.q || filters.categoryId || filters.minPrice || filters.maxPrice);

  return (
    <div className="space-y-8">
      {/* Consumer Hero Banner */}
      <section className="overflow-hidden rounded-3xl bg-gradient-to-br from-indigo-600 via-indigo-700 to-slate-900 p-6 text-white shadow-md sm:p-10">
        <div className="grid items-center gap-6 lg:grid-cols-3">
          <div className="space-y-4 lg:col-span-2">
            <span className="inline-flex items-center gap-1.5 rounded-full bg-white/15 px-3 py-1 text-xs font-semibold tracking-wide text-indigo-100 backdrop-blur">
              <BadgeCheck className="h-3.5 w-3.5" /> Trusted Multi-Vendor Marketplace
            </span>
            <h1 className="text-3xl font-extrabold tracking-tight sm:text-4xl">
              Shop top brands or sell directly to customers across India.
            </h1>
            <p className="max-w-2xl text-sm leading-relaxed text-indigo-100/90 sm:text-base">
              Instant mobile OTP sign-in, verified sellers, transparent pricing, and fast checkout.
            </p>
            <div className="flex flex-wrap gap-3 pt-1">
              <a
                href="#catalog"
                className="rounded-xl bg-white px-5 py-2.5 text-sm font-bold text-indigo-700 shadow-xs transition hover:bg-indigo-50"
              >
                Explore Products
              </a>
              {!hasRole('ROLE_VENDOR') && !hasRole('ROLE_ADMIN') && (
                <Link
                  to={isAuthenticated ? '/vendor/apply' : '/register'}
                  className="inline-flex items-center gap-2 rounded-xl border border-white/30 bg-white/10 px-5 py-2.5 text-sm font-semibold text-white backdrop-blur transition hover:bg-white/20"
                >
                  <Store className="h-4 w-4" /> Start Selling
                </Link>
              )}
            </div>
          </div>

          <div className="grid gap-3 rounded-2xl bg-white/10 p-4 text-xs backdrop-blur sm:grid-cols-3 lg:grid-cols-1">
            <div className="flex items-center gap-3">
              <Smartphone className="h-5 w-5 shrink-0 text-amber-300" />
              <div>
                <p className="font-semibold">Quick Mobile Login</p>
                <p className="text-indigo-100/80">One-tap 6-digit Phone OTP</p>
              </div>
            </div>
            <div className="flex items-center gap-3">
              <ShieldCheck className="h-5 w-5 shrink-0 text-emerald-300" />
              <div>
                <p className="font-semibold">Verified Sellers</p>
                <p className="text-indigo-100/80">Every store reviewed by admins</p>
              </div>
            </div>
            <div className="flex items-center gap-3">
              <Truck className="h-5 w-5 shrink-0 text-sky-300" />
              <div>
                <p className="font-semibold">End-to-End Tracking</p>
                <p className="text-indigo-100/80">Live order &amp; delivery updates</p>
              </div>
            </div>
          </div>
        </div>
      </section>

      {/* Search + Sort + Category Filter Bar */}
      <div id="catalog" className="rounded-2xl border border-slate-200 bg-white p-4 shadow-xs sm:p-5">
        <form onSubmit={handleSearch} className="flex flex-wrap items-center gap-3">
          <div className="relative min-w-[220px] flex-1">
            <Search className="absolute left-3 top-3 h-4 w-4 text-slate-400" />
            <input
              value={searchInput}
              onChange={(e) => setSearchInput(e.target.value)}
              placeholder="Search Nike shoes, headphones, clothing..."
              className="w-full rounded-xl border border-slate-300 py-2.5 pl-9 pr-3 text-sm focus:border-indigo-500 focus:outline-none"
            />
          </div>

          <input
            type="number"
            min="0"
            placeholder="Min ₹"
            value={filters.minPrice}
            onChange={(e) => setFilters((p) => ({ ...p, minPrice: e.target.value, page: 0 }))}
            className="w-24 rounded-xl border border-slate-300 px-3 py-2.5 text-sm focus:border-indigo-500 focus:outline-none"
          />
          <input
            type="number"
            min="0"
            placeholder="Max ₹"
            value={filters.maxPrice}
            onChange={(e) => setFilters((p) => ({ ...p, maxPrice: e.target.value, page: 0 }))}
            className="w-24 rounded-xl border border-slate-300 px-3 py-2.5 text-sm focus:border-indigo-500 focus:outline-none"
          />
          <select
            value={filters.sort}
            onChange={(e) => setFilters((p) => ({ ...p, sort: e.target.value, page: 0 }))}
            className="rounded-xl border border-slate-300 bg-white px-3 py-2.5 text-sm text-slate-700 focus:border-indigo-500 focus:outline-none"
          >
            <option value="createdAt,desc">Newest First</option>
            <option value="price,asc">Price: Low to High</option>
            <option value="price,desc">Price: High to Low</option>
          </select>

          <button className="rounded-xl bg-indigo-600 px-5 py-2.5 text-sm font-semibold text-white transition hover:bg-indigo-700">
            Search
          </button>

          {hasActiveFilters && (
            <button
              type="button"
              onClick={clearFilters}
              className="inline-flex items-center gap-1 rounded-xl border border-slate-300 px-3 py-2.5 text-xs font-semibold text-slate-600 hover:bg-slate-100"
            >
              <X className="h-3.5 w-3.5" /> Clear
            </button>
          )}
        </form>

        {/* Category Pills */}
        <div className="mt-4 flex flex-wrap gap-2">
          <button
            onClick={() => setFilters((p) => ({ ...p, categoryId: '', page: 0 }))}
            className={`rounded-full px-3.5 py-1.5 text-xs font-semibold transition ${
              !filters.categoryId
                ? 'bg-indigo-600 text-white shadow-xs'
                : 'bg-slate-100 text-slate-700 hover:bg-slate-200'
            }`}
          >
            All Categories
          </button>
          {categories.map((cat) => (
            <button
              key={cat.id}
              onClick={() => setFilters((p) => ({ ...p, categoryId: String(cat.id), page: 0 }))}
              className={`rounded-full px-3.5 py-1.5 text-xs font-semibold transition ${
                filters.categoryId === String(cat.id)
                  ? 'bg-indigo-600 text-white shadow-xs'
                  : 'bg-slate-100 text-slate-700 hover:bg-slate-200'
              }`}
            >
              {cat.name}
            </button>
          ))}
        </div>
      </div>

      {error && (
        <div className="rounded-xl border border-red-200 bg-red-50 p-4 text-sm text-red-700">{error}</div>
      )}

      {loading ? (
        <div className="grid grid-cols-1 gap-6 sm:grid-cols-2 lg:grid-cols-3 xl:grid-cols-4">
          {[1, 2, 3, 4].map((n) => (
            <div key={n} className="h-80 animate-pulse rounded-2xl border border-slate-200 bg-white p-4">
              <div className="h-44 rounded-xl bg-slate-200/70" />
              <div className="mt-4 h-4 w-2/3 rounded bg-slate-200/70" />
              <div className="mt-2 h-3 w-full rounded bg-slate-100" />
            </div>
          ))}
        </div>
      ) : productsPage.content.length === 0 ? (
        <div className="rounded-2xl border border-dashed border-slate-300 bg-white py-16 text-center text-sm text-slate-500">
          No active products match your filters.
        </div>
      ) : (
        <>
          <div className="grid grid-cols-1 gap-6 sm:grid-cols-2 lg:grid-cols-3 xl:grid-cols-4">
            {productsPage.content.map((product) => (
              <ProductCard key={product.id} product={product} />
            ))}
          </div>

          {productsPage.totalPages > 1 && (
            <div className="flex items-center justify-center gap-3 pt-4">
              <button
                disabled={filters.page <= 0}
                onClick={() => setFilters((p) => ({ ...p, page: p.page - 1 }))}
                className="rounded-xl border border-slate-300 bg-white px-4 py-2 text-sm font-medium disabled:opacity-40"
              >
                Previous
              </button>
              <span className="text-sm font-medium text-slate-600">
                Page {productsPage.number + 1} of {productsPage.totalPages}
              </span>
              <button
                disabled={productsPage.number + 1 >= productsPage.totalPages}
                onClick={() => setFilters((p) => ({ ...p, page: p.page + 1 }))}
                className="rounded-xl border border-slate-300 bg-white px-4 py-2 text-sm font-medium disabled:opacity-40"
              >
                Next
              </button>
            </div>
          )}
        </>
      )}
    </div>
  );
}
