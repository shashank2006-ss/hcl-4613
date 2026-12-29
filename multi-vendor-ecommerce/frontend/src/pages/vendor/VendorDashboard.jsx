import { useEffect, useState } from 'react';
import { Camera, Edit3, Package, Upload, X } from 'lucide-react';
import { catalogApi } from '../../api/catalogApi';
import { vendorApi } from '../../api/vendorApi';
import CameraCaptureModal from '../../components/CameraCaptureModal';

const NEXT_STATUS = {
  CONFIRMED: 'PROCESSING',
  PROCESSING: 'SHIPPED',
  SHIPPED: 'DELIVERED',
};

export default function VendorDashboardPage() {
  const [earnings, setEarnings] = useState(null);
  const [products, setProducts] = useState([]);
  const [stockByProduct, setStockByProduct] = useState({});
  const [lowStock, setLowStock] = useState([]);
  const [orders, setOrders] = useState([]);
  const [categories, setCategories] = useState([]);
  const [uploadingImage, setUploadingImage] = useState(false);
  const [showCamera, setShowCamera] = useState(false);
  const [editingId, setEditingId] = useState(null);

  const [productForm, setProductForm] = useState({
    name: '', description: '', categoryId: '', price: '', sku: '', imageUrl: '',
  });
  const [stockDrafts, setStockDrafts] = useState({});
  const [msg, setMsg] = useState('');
  const [error, setError] = useState('');

  const loadAll = async () => {
    try {
      const [earn, prodsPage, ordsPage, low, cats] = await Promise.all([
        vendorApi.getEarnings(),
        vendorApi.getMyProducts(),
        vendorApi.getMyOrders(),
        vendorApi.getLowStock(5).catch(() => []),
        catalogApi.getCategories(),
      ]);
      setEarnings(earn);
      const list = prodsPage.content || [];
      setProducts(list);
      setOrders(ordsPage.content || []);
      setLowStock(low);
      setCategories(cats);

      const invEntries = await Promise.all(
        list.map((p) =>
          catalogApi.getInventory(p.id).then((inv) => [p.id, inv]).catch(() => [p.id, null])
        )
      );
      setStockByProduct(Object.fromEntries(invEntries));
    } catch (err) {
      setError(err.message);
    }
  };

  useEffect(() => {
    loadAll();
  }, []);

  const resetForm = () => {
    setEditingId(null);
    setProductForm({ name: '', description: '', categoryId: '', price: '', sku: '', imageUrl: '' });
  };

  const handleSubmitProduct = async (e) => {
    e.preventDefault();
    setError('');
    setMsg('');
    const payload = {
      name: productForm.name,
      description: productForm.description,
      categoryId: Number(productForm.categoryId),
      price: Number(productForm.price),
      sku: productForm.sku,
      imageUrls: productForm.imageUrl ? [productForm.imageUrl] : [],
    };
    try {
      if (editingId) {
        await vendorApi.updateProduct(editingId, payload);
        setMsg(`Updated ${productForm.name}!`);
      } else {
        await vendorApi.createProduct(payload);
        setMsg('Product created and ready to stock!');
      }
      resetForm();
      loadAll();
    } catch (err) {
      setError(err.message);
    }
  };

  const startEditing = (product) => {
    setEditingId(product.id);
    setProductForm({
      name: product.name || '',
      description: product.description || '',
      categoryId: String(product.categoryId || ''),
      price: String(product.price || ''),
      sku: product.sku || '',
      imageUrl: product.imageUrls?.[0] || '',
    });
    window.scrollTo({ top: 0, behavior: 'smooth' });
  };

  const handleSaveStock = async (productId) => {
    setError('');
    setMsg('');
    const qty = stockDrafts[productId];
    if (qty === undefined || qty === '') return;
    try {
      await vendorApi.updateStock(productId, Number(qty));
      setMsg(`Updated stock for product #${productId}`);
      loadAll();
    } catch (err) {
      setError(err.message);
    }
  };

  const handleImageFile = async (file) => {
    if (!file) return;
    setError('');
    setUploadingImage(true);
    try {
      const res = await vendorApi.uploadProductImage(file);
      setProductForm((prev) => ({ ...prev, imageUrl: res.imageUrl }));
      setMsg('Product image uploaded!');
    } catch (err) {
      setError(err.message);
    } finally {
      setUploadingImage(false);
    }
  };

  const handleDeactivate = async (productId) => {
    setError('');
    try {
      await vendorApi.deactivateProduct(productId);
      setMsg(`Product #${productId} deactivated.`);
      loadAll();
    } catch (err) {
      setError(err.message);
    }
  };

  const handleAdvanceOrder = async (vendorOrderId, nextStatus) => {
    setError('');
    setMsg('');
    try {
      await vendorApi.updateSuborderStatus(vendorOrderId, nextStatus);
      setMsg(`Suborder #${vendorOrderId} moved to ${nextStatus}.`);
      loadAll();
    } catch (err) {
      setError(err.message);
    }
  };

  return (
    <div className="space-y-8">
      {showCamera && (
        <CameraCaptureModal
          onCapture={handleImageFile}
          onClose={() => setShowCamera(false)}
        />
      )}
      <h1 className="text-2xl font-bold text-slate-900">Vendor Hub</h1>
      {msg && <div className="rounded-xl bg-emerald-50 p-3 text-sm text-emerald-700">{msg}</div>}
      {error && <div className="rounded-xl bg-red-50 p-3 text-sm text-red-700">{error}</div>}

      {/* Earnings Summary */}
      {earnings && (
        <div className="grid gap-4 sm:grid-cols-4">
          <div className="rounded-2xl border border-slate-200 bg-white p-4 shadow-xs">
            <p className="text-xs font-medium text-slate-500">Total Suborders</p>
            <p className="mt-1 text-2xl font-bold text-slate-900">{earnings.totalSuborders}</p>
          </div>
          <div className="rounded-2xl border border-slate-200 bg-white p-4 shadow-xs">
            <p className="text-xs font-medium text-slate-500">Gross Sales</p>
            <p className="mt-1 text-2xl font-bold text-slate-900">₹{Number(earnings.grossSales).toLocaleString('en-IN')}</p>
          </div>
          <div className="rounded-2xl border border-slate-200 bg-white p-4 shadow-xs">
            <p className="text-xs font-medium text-slate-500">Commission</p>
            <p className="mt-1 text-2xl font-bold text-amber-600">₹{Number(earnings.totalCommission).toLocaleString('en-IN')}</p>
          </div>
          <div className="rounded-2xl border border-slate-200 bg-white p-4 shadow-xs">
            <p className="text-xs font-medium text-slate-500">Net Payable</p>
            <p className="mt-1 text-2xl font-bold text-emerald-600">₹{Number(earnings.netVendorPayable).toLocaleString('en-IN')}</p>
          </div>
        </div>
      )}

      {lowStock.length > 0 && (
        <div className="rounded-xl border border-amber-200 bg-amber-50 p-4 text-sm text-amber-800">
          <strong>Low Stock Alert:</strong> {lowStock.length} product(s) have 5 or fewer units available.
        </div>
      )}

      {/* Add / Edit Product Form */}
      <form onSubmit={handleSubmitProduct} className="space-y-4 rounded-2xl border border-slate-200 bg-white p-6 shadow-xs">
        <div className="flex items-center justify-between">
          <h2 className="text-lg font-bold text-slate-900">
            {editingId ? `Edit Product #${editingId}` : 'Add New Product'}
          </h2>
          {editingId && (
            <button
              type="button"
              onClick={resetForm}
              className="inline-flex items-center gap-1 text-xs font-semibold text-slate-500 hover:text-slate-800"
            >
              <X className="h-3.5 w-3.5" /> Cancel Edit
            </button>
          )}
        </div>
        <div className="grid gap-3 sm:grid-cols-3">
          <input required placeholder="Product Name" value={productForm.name} onChange={(e) => setProductForm({ ...productForm, name: e.target.value })} className="rounded-xl border border-slate-300 px-3 py-2 text-sm" />
          <select required value={productForm.categoryId} onChange={(e) => setProductForm({ ...productForm, categoryId: e.target.value })} className="rounded-xl border border-slate-300 px-3 py-2 text-sm">
            <option value="">Select Category...</option>
            {categories.map((c) => <option key={c.id} value={c.id}>{c.name}</option>)}
          </select>
          <input required type="number" step="0.01" min="0.01" placeholder="Price (₹)" value={productForm.price} onChange={(e) => setProductForm({ ...productForm, price: e.target.value })} className="rounded-xl border border-slate-300 px-3 py-2 text-sm" />
          <input required placeholder="Unique SKU" value={productForm.sku} onChange={(e) => setProductForm({ ...productForm, sku: e.target.value })} className="rounded-xl border border-slate-300 px-3 py-2 text-sm" />
          <div className="flex flex-wrap items-center gap-2 sm:col-span-2">
            <label className="inline-flex cursor-pointer items-center gap-1.5 rounded-xl border border-slate-300 bg-slate-50 px-3 py-2 text-xs font-semibold text-slate-700 hover:bg-slate-100">
              <Upload className="h-4 w-4" />
              {uploadingImage ? 'Uploading...' : 'Upload from Gallery'}
              <input
                type="file"
                accept="image/jpeg,image/png,image/webp,image/gif"
                className="hidden"
                onChange={(e) => handleImageFile(e.target.files?.[0])}
              />
            </label>

            <button
              type="button"
              onClick={() => setShowCamera(true)}
              className="inline-flex items-center gap-1.5 rounded-xl border border-indigo-200 bg-indigo-50 px-3 py-2 text-xs font-semibold text-indigo-700 hover:bg-indigo-100"
            >
              <Camera className="h-4 w-4" /> Use Camera
            </button>

            <input
              placeholder="Or paste Image URL"
              value={productForm.imageUrl}
              onChange={(e) => setProductForm({ ...productForm, imageUrl: e.target.value })}
              className="min-w-[180px] flex-1 rounded-xl border border-slate-300 px-3 py-2 text-sm"
            />

            {productForm.imageUrl && (
              <img
                src={productForm.imageUrl}
                alt="Preview"
                className="h-10 w-10 rounded-lg border border-slate-200 object-cover"
              />
            )}
          </div>
          <textarea placeholder="Description" value={productForm.description} onChange={(e) => setProductForm({ ...productForm, description: e.target.value })} className="rounded-xl border border-slate-300 p-2.5 text-sm sm:col-span-3" rows={2} />
        </div>
        <button className="rounded-xl bg-indigo-600 px-5 py-2.5 text-sm font-semibold text-white hover:bg-indigo-700">
          {editingId ? 'Save Changes' : 'Create Product'}
        </button>
      </form>

      {/* My Products & Stock */}
      <div className="rounded-2xl border border-slate-200 bg-white p-6 shadow-xs">
        <h2 className="text-lg font-bold text-slate-900">My Products &amp; Stock</h2>
        <div className="mt-4 divide-y divide-slate-100">
          {products.map((p) => {
            const inv = stockByProduct[p.id];
            return (
              <div key={p.id} className="flex flex-wrap items-center justify-between gap-4 py-3.5 text-sm">
                <div className="flex items-center gap-3">
                  {p.imageUrls?.[0] ? (
                    <img src={p.imageUrls[0]} alt={p.name} className="h-12 w-12 rounded-xl border border-slate-200 object-contain bg-slate-50" />
                  ) : (
                    <div className="flex h-12 w-12 items-center justify-center rounded-xl bg-slate-100 text-slate-400">
                      <Package className="h-5 w-5" />
                    </div>
                  )}
                  <div>
                    <p className="font-semibold text-slate-900">
                      {p.name} <span className="text-xs text-slate-400">({p.status})</span>
                    </p>
                    <p className="text-xs text-slate-500">
                      SKU: {p.sku} • ₹{Number(p.price).toLocaleString('en-IN')} • Available: {inv?.quantityAvailable ?? 0} • Reserved: {inv?.quantityReserved ?? 0}
                    </p>
                  </div>
                </div>
                <div className="flex flex-wrap items-center gap-2">
                  <input
                    type="number"
                    min={0}
                    placeholder="New qty"
                    value={stockDrafts[p.id] ?? ''}
                    onChange={(e) => setStockDrafts({ ...stockDrafts, [p.id]: e.target.value })}
                    className="w-24 rounded-xl border border-slate-300 px-2.5 py-1 text-sm"
                  />
                  <button onClick={() => handleSaveStock(p.id)} className="rounded-xl bg-slate-900 px-3 py-1.5 text-xs font-semibold text-white">
                    Save Stock
                  </button>
                  <button
                    type="button"
                    onClick={() => startEditing(p)}
                    className="inline-flex items-center gap-1 rounded-xl border border-slate-300 px-3 py-1.5 text-xs font-semibold text-slate-700 hover:bg-slate-50"
                  >
                    <Edit3 className="h-3.5 w-3.5" /> Edit
                  </button>
                  {p.status === 'ACTIVE' && (
                    <button onClick={() => handleDeactivate(p.id)} className="rounded-xl border border-red-200 px-3 py-1.5 text-xs font-semibold text-red-600 hover:bg-red-50">
                      Deactivate
                    </button>
                  )}
                </div>
              </div>
            );
          })}
        </div>
      </div>

      {/* Vendor Fulfillment Orders */}
      <div className="rounded-2xl border border-slate-200 bg-white p-6 shadow-xs">
        <h2 className="text-lg font-bold text-slate-900">Incoming Orders</h2>
        <div className="mt-4 space-y-3">
          {orders.length === 0 ? (
            <p className="text-sm text-slate-500">No orders yet.</p>
          ) : (
            orders.map((vo) => {
              const nextStatus = NEXT_STATUS[vo.status];
              return (
                <div key={vo.vendorOrderId} className="flex flex-wrap items-center justify-between gap-4 rounded-xl border border-slate-200 p-4 text-sm">
                  <div>
                    <p className="font-semibold text-slate-900">{vo.orderNumber} (Suborder #{vo.vendorOrderId})</p>
                    <p className="text-xs text-slate-500">
                      Status: <span className="font-semibold text-indigo-700">{vo.status}</span> • Net Payable: ₹{Number(vo.vendorPayable).toLocaleString('en-IN')}
                    </p>
                  </div>
                  {nextStatus && (
                    <button
                      onClick={() => handleAdvanceOrder(vo.vendorOrderId, nextStatus)}
                      className="rounded-xl bg-indigo-600 px-4 py-1.5 text-xs font-semibold text-white hover:bg-indigo-700"
                    >
                      Mark {nextStatus}
                    </button>
                  )}
                </div>
              );
            })
          )}
        </div>
      </div>
    </div>
  );
}
