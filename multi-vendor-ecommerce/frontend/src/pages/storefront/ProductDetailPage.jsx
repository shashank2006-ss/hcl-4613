import { useEffect, useState } from 'react';
import { Link, useNavigate, useParams } from 'react-router-dom';
import { ArrowLeft, Heart, Package, ShoppingCart, Star } from 'lucide-react';
import { catalogApi } from '../../api/catalogApi';
import { cartApi } from '../../api/cartApi';
import { useAuth } from '../../context/AuthContext';

export default function ProductDetailPage() {
  const { id } = useParams();
  const navigate = useNavigate();
  const { isAuthenticated } = useAuth();

  const [product, setProduct] = useState(null);
  const [inventory, setInventory] = useState(null);
  const [reviews, setReviews] = useState({ content: [], totalElements: 0 });
  const [summary, setSummary] = useState(null);
  const [quantity, setQuantity] = useState(1);
  const [statusMsg, setStatusMsg] = useState('');
  const [error, setError] = useState('');
  const [loading, setLoading] = useState(true);

  useEffect(() => {
    let active = true;
    setLoading(true);

    Promise.all([
      catalogApi.getProduct(id),
      catalogApi.getInventory(id).catch(() => null),
      catalogApi.getProductReviews(id).catch(() => ({ content: [], totalElements: 0 })),
      isAuthenticated ? catalogApi.getReviewSummary(id).catch(() => null) : Promise.resolve(null),
    ])
      .then(([prod, inv, revs, sum]) => {
        if (!active) return;
        setProduct(prod);
        setInventory(inv);
        setReviews(revs);
        setSummary(sum);
      })
      .catch((err) => active && setError(err.message))
      .finally(() => active && setLoading(false));

    return () => {
      active = false;
    };
  }, [id, isAuthenticated]);

  const handleAddToCart = async () => {
    if (!isAuthenticated) {
      navigate('/login', { state: { from: `/products/${id}` } });
      return;
    }
    setError('');
    setStatusMsg('');
    try {
      await cartApi.addItem(Number(id), Number(quantity));
      setStatusMsg('Added to cart!');
    } catch (err) {
      setError(err.message);
    }
  };

  const handleWishlist = async () => {
    if (!isAuthenticated) {
      navigate('/login', { state: { from: `/products/${id}` } });
      return;
    }
    setError('');
    try {
      await cartApi.addToWishlist(Number(id));
      setStatusMsg('Saved to wishlist!');
    } catch (err) {
      setError(err.message);
    }
  };

  if (loading) return <div className="py-16 text-center text-sm text-slate-500">Loading product...</div>;
  if (!product) return <div className="py-16 text-center text-sm text-red-600">{error || 'Product not found'}</div>;

  const available = inventory?.quantityAvailable ?? 0;
  const inStock = inventory ? inventory.inStock : false;

  return (
    <div className="space-y-8">
      <Link to="/" className="inline-flex items-center gap-1.5 text-sm font-medium text-slate-600 hover:text-indigo-600">
        <ArrowLeft className="h-4 w-4" /> Back to catalog
      </Link>

      <div className="grid gap-8 rounded-2xl border border-slate-200 bg-white p-6 shadow-sm md:grid-cols-2">
        <div className="flex h-80 items-center justify-center overflow-hidden rounded-xl bg-slate-100">
          {product.imageUrls?.[0] ? (
            <img src={product.imageUrls[0]} alt={product.name} className="h-full w-full object-cover" />
          ) : (
            <Package className="h-16 w-16 text-slate-400" />
          )}
        </div>

        <div className="flex flex-col justify-between space-y-4">
          <div>
            <span className="text-xs font-semibold uppercase tracking-wider text-indigo-600">
              {product.categoryName}
            </span>
            <h1 className="mt-1 text-2xl font-bold text-slate-900">{product.name}</h1>

            <div className="mt-2 flex items-center gap-3 text-sm text-slate-600">
              <span className="inline-flex items-center gap-1 font-medium text-amber-600">
                <Star className="h-4 w-4 fill-amber-400 text-amber-400" />
                {summary ? `${summary.averageRating} (${summary.totalReviews} reviews)` : `${reviews.totalElements} reviews`}
              </span>
              <span>•</span>
              <span>SKU: {product.sku}</span>
            </div>

            <p className="mt-4 text-3xl font-bold text-slate-900">₹{Number(product.price).toFixed(2)}</p>

            <div className="mt-3">
              {inStock ? (
                <span className="inline-block rounded-full bg-emerald-50 px-3 py-1 text-xs font-semibold text-emerald-700">
                  In Stock ({available} available)
                </span>
              ) : (
                <span className="inline-block rounded-full bg-red-50 px-3 py-1 text-xs font-semibold text-red-700">
                  Out of Stock
                </span>
              )}
            </div>

            <p className="mt-4 text-sm leading-relaxed text-slate-600">
              {product.description || 'No description provided.'}
            </p>
          </div>

          <div className="space-y-3 pt-4">
            {statusMsg && <div className="rounded-lg bg-emerald-50 px-3 py-2 text-sm text-emerald-700">{statusMsg}</div>}
            {error && <div className="rounded-lg bg-red-50 px-3 py-2 text-sm text-red-700">{error}</div>}

            <div className="flex flex-wrap items-center gap-3">
              <input
                type="number"
                min={1}
                max={Math.max(1, available)}
                value={quantity}
                onChange={(e) => setQuantity(e.target.value)}
                className="w-20 rounded-lg border border-slate-300 px-3 py-2.5 text-sm"
              />
              <button
                disabled={!inStock}
                onClick={handleAddToCart}
                className="flex flex-1 items-center justify-center gap-2 rounded-lg bg-indigo-600 px-5 py-2.5 text-sm font-semibold text-white hover:bg-indigo-700 disabled:opacity-40"
              >
                <ShoppingCart className="h-4 w-4" /> Add to Cart
              </button>
              <button
                onClick={handleWishlist}
                className="flex items-center gap-1.5 rounded-lg border border-slate-300 px-4 py-2.5 text-sm font-medium text-slate-700 hover:bg-slate-50"
              >
                <Heart className="h-4 w-4" /> Save
              </button>
            </div>
          </div>
        </div>
      </div>

      {/* Customer Reviews */}
      <div className="rounded-2xl border border-slate-200 bg-white p-6 shadow-sm">
        <h2 className="text-lg font-semibold text-slate-900">Customer Reviews ({reviews.totalElements})</h2>
        {reviews.content.length === 0 ? (
          <p className="mt-3 text-sm text-slate-500">No reviews yet. Purchase and receive this item to leave the first review!</p>
        ) : (
          <div className="mt-4 divide-y divide-slate-100">
            {reviews.content.map((rev) => (
              <div key={rev.id} className="py-4">
                <div className="flex items-center gap-2">
                  <span className="inline-flex items-center gap-1 rounded bg-amber-50 px-2 py-0.5 text-xs font-semibold text-amber-700">
                    <Star className="h-3.5 w-3.5 fill-amber-400 text-amber-400" /> {rev.rating}/5
                  </span>
                  <span className="text-xs text-slate-400">
                    {new Date(rev.createdAt).toLocaleDateString()}
                  </span>
                </div>
                {rev.comment && <p className="mt-2 text-sm text-slate-700">{rev.comment}</p>}
              </div>
            ))}
          </div>
        )}
      </div>
    </div>
  );
}