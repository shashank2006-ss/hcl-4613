import { Link } from 'react-router-dom';
import { Package } from 'lucide-react';

export default function ProductCard({ product }) {
  const imageUrl = product.imageUrls?.[0];

  return (
    <Link
      to={`/products/${product.id}`}
      className="group flex flex-col overflow-hidden rounded-2xl border border-slate-200 bg-white transition hover:-translate-y-0.5 hover:shadow-md"
    >
      <div className="flex h-48 items-center justify-center bg-slate-100">
        {imageUrl ? (
          <img
            src={imageUrl}
            alt={product.name}
            className="h-full w-full object-cover transition group-hover:scale-105"
          />
        ) : (
          <Package className="h-12 w-12 text-slate-400" />
        )}
      </div>

      <div className="flex flex-1 flex-col p-4">
        <span className="text-xs font-medium uppercase tracking-wide text-indigo-600">
          {product.categoryName}
        </span>
        <h3 className="mt-1 line-clamp-1 font-semibold text-slate-900">{product.name}</h3>
        <p className="mt-1 line-clamp-2 flex-1 text-xs text-slate-500">
          {product.description || 'No description provided.'}
        </p>

        <div className="mt-4 flex items-center justify-between">
          <span className="text-lg font-bold text-slate-900">
            ₹{Number(product.price).toFixed(2)}
          </span>
          <span className="text-xs font-medium text-slate-500">SKU: {product.sku}</span>
        </div>
      </div>
    </Link>
  );
}