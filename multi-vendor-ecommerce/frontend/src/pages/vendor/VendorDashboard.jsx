import { useEffect, useState } from 'react';
import { catalogApi } from '../../api/catalogApi';
import { vendorApi } from '../../api/vendorApi';
import { Camera, Upload } from 'lucide-react';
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

  const [newProd, setNewProd] = useState({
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

  const handleCreateProduct = async (e) => {
    e.preventDefault();
    setError('');
    setMsg('');
    try {
      await vendorApi.createProduct({
        name: newProd.name,
        description: newProd.description,
        categoryId: Number(newProd.categoryId),
        price: Number(newProd.price),
        sku: newProd.sku,
        imageUrls: newProd.imageUrl ? [newProd.imageUrl] : [],
      });
      setNewProd({ name: '', description: '', categoryId: '', price: '', sku: '', imageUrl: '' });
      setMsg('Product created and inventory initialized!');
      loadAll();
    } catch (err) {
      setError(err.message);
    }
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
    setNewProd((prev) => ({ ...prev, imageUrl: res.imageUrl }));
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
      <h1 className="text-2xl font-bold text-slate-900">Vendor Dashboard</h1>
      {msg && <div className="rounded-lg bg-emerald-50 p-3 text-sm text-emerald-700">{msg}</div>}
      {error && <div className="rounded-lg bg-red-50 p-3 text-sm text-red-700">{error}</div>}

      {/* Earnings Summary */}
      {earnings && (
        <div className="grid gap-4 sm:grid-cols-4">
          <div className="rounded-2xl border border-slate-200 bg-white p-4">
            <p className="text-xs text-slate-500">Total Suborders</p>
            <p className="mt-1 text-2xl font-bold text-slate-900">{earnings.totalSuborders}</p>
          </div>
          <div className="rounded-2xl border border-slate-200 bg-white p-4">
            <p className="text-xs text-slate-500">Gross Sales</p>
            <p className="mt-1 text-2xl font-bold text-slate-900">₹{Number(earnings.grossSales).toFixed(2)}</p>
          </div>
          <div className="rounded-2xl border border-slate-200 bg-white p-4">
            <p className="text-xs text-slate-500">Commission</p>
            <p className="mt-1 text-2xl font-bold text-amber-600">₹{Number(earnings.totalCommission).toFixed(2)}</p>
          </div>
          <div className="rounded-2xl border border-slate-200 bg-white p-4">
            <p className="text-xs text-slate-500">Net Payable</p>
            <p className="mt-1 text-2xl font-bold text-emerald-600">₹{Number(earnings.netVendorPayable).toFixed(2)}</p>
          </div>
        </div>
      )}

      {lowStock.length > 0 && (
        <div className="rounded-xl border border-amber-200 bg-amber-50 p-4 text-sm text-amber-800">
          <strong>Low Stock Alert:</strong> {lowStock.length} product(s) have 5 or fewer units available.
        </div>
      )}

      {/* Add Product Form */}
      <form onSubmit={handleCreateProduct} className="rounded-2xl border border-slate-200 bg-white p-6 shadow-sm space-y-4">
        <h2 className="text-lg font-semibold text-slate-900">Add New Product</h2>
        <div className="grid gap-3 sm:grid-cols-3">
          <input required placeholder="Product Name" value={newProd.name} onChange={(e) => setNewProd({ ...newProd, name: e.target.value })} className="rounded-lg border border-slate-300 px-3 py-2 text-sm" />
          <select required value={newProd.categoryId} onChange={(e) => setNewProd({ ...newProd, categoryId: e.target.value })} className="rounded-lg border border-slate-300 px-3 py-2 text-sm">
            <option value="">Select Category...</option>
            {categories.map((c) => <option key={c.id} value={c.id}>{c.name}</option>)}
          </select>
          <input required type="number" step="0.01" min="0.01" placeholder="Price (₹)" value={newProd.price} onChange={(e) => setNewProd({ ...newProd, price: e.target.value })} className="rounded-lg border border-slate-300 px-3 py-2 text-sm" />
          <input required placeholder="Unique SKU" value={newProd.sku} onChange={(e) => setNewProd({ ...newProd, sku: e.target.value })} className="rounded-lg border border-slate-300 px-3 py-2 text-sm" />
          <div className="sm:col-span-2 flex flex-wrap items-center gap-2">
  <label className="inline-flex cursor-pointer items-center gap-1.5 rounded-lg border border-slate-300 bg-slate-50 px-3 py-2 text-xs font-semibold text-slate-700 hover:bg-slate-100">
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
    className="inline-flex items-center gap-1.5 rounded-lg border border-indigo-200 bg-indigo-50 px-3 py-2 text-xs font-semibold text-indigo-700 hover:bg-indigo-100"
  >
    <Camera className="h-4 w-4" /> Use Camera
  </button>

  <input
    placeholder="Or paste Image URL"
    value={newProd.imageUrl}
    onChange={(e) => setNewProd({ ...newProd, imageUrl: e.target.value })}
    className="flex-1 min-w-[180px] rounded-lg border border-slate-300 px-3 py-2 text-sm"
  />

  {newProd.imageUrl && (
    <img
      src={newProd.imageUrl}
      alt="Preview"
      className="h-10 w-10 rounded-lg border border-slate-200 object-cover"
    />
  )}
</div>
          <textarea placeholder="Description" value={newProd.description} onChange={(e) => setNewProd({ ...newProd, description: e.target.value })} className="rounded-lg border border-slate-300 p-2.5 text-sm sm:col-span-3" rows={2} />
        </div>
        <button className="rounded-lg bg-indigo-600 px-5 py-2 text-sm font-semibold text-white hover:bg-indigo-700">
          Create Product
        </button>
      </form>

      {/* My Products & Stock */}
      <div className="rounded-2xl border border-slate-200 bg-white p-6 shadow-sm">
        <h2 className="text-lg font-semibold text-slate-900">My Products & Stock</h2>
        <div className="mt-4 divide-y divide-slate-100">
          {products.map((p) => {
            const inv = stockByProduct[p.id];
            return (
              <div key={p.id} className="flex flex-wrap items-center justify-between gap-4 py-3 text-sm">
                <div>
                  <p className="font-semibold text-slate-900">{p.name} <span className="text-xs text-slate-400">({p.status})</span></p>
                  <p className="text-xs text-slate-500">SKU: {p.sku} • ₹{Number(p.price).toFixed(2)} • Available: {inv?.quantityAvailable ?? 0} • Reserved: {inv?.quantityReserved ?? 0}</p>
                </div>
                <div className="flex items-center gap-2">
                  <input
                    type="number"
                    min={0}
                    placeholder="New qty"
                    value={stockDrafts[p.id] ?? ''}
                    onChange={(e) => setStockDrafts({ ...stockDrafts, [p.id]: e.target.value })}
                    className="w-24 rounded-lg border border-slate-300 px-2.5 py-1 text-sm"
                  />
                  <button onClick={() => handleSaveStock(p.id)} className="rounded-lg bg-slate-900 px-3 py-1 text-xs font-semibold text-white">
                    Save Stock
                  </button>
                  {p.status === 'ACTIVE' && (
                    <button onClick={() => handleDeactivate(p.id)} className="rounded-lg border border-red-200 px-3 py-1 text-xs font-semibold text-red-600">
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
      <div className="rounded-2xl border border-slate-200 bg-white p-6 shadow-sm">
        <h2 className="text-lg font-semibold text-slate-900">Incoming Orders</h2>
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
                      Status: <span className="font-semibold text-indigo-700">{vo.status}</span> • Net Payable: ₹{Number(vo.vendorPayable).toFixed(2)}
                    </p>
                  </div>
                  {nextStatus && (
                    <button
                      onClick={() => handleAdvanceOrder(vo.vendorOrderId, nextStatus)}
                      className="rounded-lg bg-indigo-600 px-4 py-1.5 text-xs font-semibold text-white hover:bg-indigo-700"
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