import { Link } from 'react-router-dom';
import { ArrowRight, Package } from 'lucide-react';

export default function ProductCard({ product }) {
  const imageUrl = product.imageUrls?.[0];

  return (
    <Link
      to={`/products/${product.id}`}
      className="group flex flex-col overflow-hidden rounded-2xl border border-slate-200/90 bg-white shadow-xs transition duration-200 hover:-translate-y-1 hover:border-indigo-200 hover:shadow-lg"
    >
      <div className="relative flex h-52 items-center justify-center overflow-hidden bg-slate-100/70 p-3">
        {imageUrl ? (
          <img
            src={imageUrl}
            alt={product.name}
            className="h-full w-full rounded-xl object-contain transition duration-300 group-hover:scale-105"
          />
        ) : (
          <Package className="h-12 w-12 text-slate-400" />
        )}
        <span className="absolute left-3 top-3 rounded-full bg-white/90 px-2.5 py-0.5 text-[11px] font-semibold text-indigo-700 shadow-xs backdrop-blur">
          {product.categoryName}
        </span>
      </div>

      <div className="flex flex-1 flex-col p-4">
        <h3 className="line-clamp-1 text-base font-bold text-slate-900 group-hover:text-indigo-700">
          {product.name}
        </h3>
        <p className="mt-1 line-clamp-2 flex-1 text-xs leading-relaxed text-slate-500">
          {product.description || 'Verified marketplace listing.'}
        </p>

        <div className="mt-4 flex items-center justify-between border-t border-slate-100 pt-3">
          <div>
            <span className="text-lg font-extrabold text-slate-900">
              ₹{Number(product.price).toLocaleString('en-IN')}
            </span>
          </div>
          <span className="inline-flex items-center gap-1 text-xs font-semibold text-indigo-600">
            View <ArrowRight className="h-3.5 w-3.5 transition group-hover:translate-x-0.5" />
          </span>
        </div>
      </div>
    </Link>
  );
}
