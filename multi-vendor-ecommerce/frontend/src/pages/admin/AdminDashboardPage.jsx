import { useEffect, useState } from 'react';
import { CheckCircle2, Eye, XCircle } from 'lucide-react';
import { adminApi } from '../../api/adminApi';
import { catalogApi } from '../../api/catalogApi';
import { vendorApi } from '../../api/vendorApi';

export default function AdminDashboardPage() {
  const [tab, setTab] = useState('vendors');
  const [vendors, setVendors] = useState([]);
  const [categories, setCategories] = useState([]);
  const [products, setProducts] = useState([]);
  const [orders, setOrders] = useState([]);
  const [users, setUsers] = useState([]);

  const [catForm, setCatForm] = useState({ name: '', slug: '' });
  const [commissionDrafts, setCommissionDrafts] = useState({});
  const [msg, setMsg] = useState('');
  const [error, setError] = useState('');

  const loadAll = async () => {
    try {
      const [v, c, p, o, u] = await Promise.all([
        adminApi.listVendors(),
        catalogApi.getCategories(),
        catalogApi.searchProducts({ page: 0, size: 50 }),
        adminApi.listOrders(),
        adminApi.listUsers(),
      ]);
      setVendors(v.content || []);
      setCategories(c || []);
      setProducts(p.content || []);
      setOrders(o.content || []);
      setUsers(u.content || []);
    } catch (err) {
      setError(err.message);
    }
  };

  useEffect(() => {
    loadAll();
  }, []);

  const runAction = async (fn, successMsg) => {
    setError('');
    setMsg('');
    try {
      await fn();
      setMsg(successMsg);
      await loadAll();
    } catch (err) {
      setError(err.message);
    }
  };

  const handleCreateCategory = (e) => {
    e.preventDefault();
    runAction(
      () => adminApi.createCategory({ name: catForm.name, slug: catForm.slug, parentId: null }),
      'Category created!'
    ).then(() => setCatForm({ name: '', slug: '' }));
  };

  const handleRefundOrder = async (orderId) => {
    setError('');
    setMsg('');
    try {
      const payment = await adminApi.getPaymentByOrder(orderId);
      await adminApi.issueRefund(payment.paymentId, payment.amount, 'Admin initiated refund');
      setMsg(`Refund issued for order #${orderId}!`);
      loadAll();
    } catch (err) {
      setError(err.message);
    }
  };

  const pendingVendorsCount = vendors.filter((v) => v.status === 'PENDING').length;

  return (
    <div className="space-y-6">
      <div className="flex flex-wrap items-center justify-between gap-4">
        <h1 className="text-2xl font-bold text-slate-900">Admin Console</h1>
        <div className="flex flex-wrap gap-2">
          {[
            ['vendors', `Vendors (${vendors.length})`],
            ['catalog', 'Categories & Products'],
            ['orders', `Orders (${orders.length})`],
            ['users', `Users (${users.length})`],
          ].map(([key, label]) => (
            <button
              key={key}
              onClick={() => setTab(key)}
              className={`rounded-xl px-4 py-2 text-sm font-semibold transition ${
                tab === key ? 'bg-indigo-600 text-white shadow-xs' : 'border border-slate-200 bg-white text-slate-700 hover:bg-slate-50'
              }`}
            >
              {label}
            </button>
          ))}
        </div>
      </div>

      {/* Platform Overview Cards */}
      <div className="grid gap-4 sm:grid-cols-4">
        <div className="rounded-2xl border border-slate-200 bg-white p-4 shadow-xs">
          <p className="text-xs font-medium text-slate-500">Vendors</p>
          <p className="mt-1 text-2xl font-bold text-slate-900">
            {vendors.length}
            {pendingVendorsCount > 0 && (
              <span className="ml-2 rounded-full bg-amber-100 px-2 py-0.5 text-xs font-semibold text-amber-800">
                {pendingVendorsCount} pending
              </span>
            )}
          </p>
        </div>
        <div className="rounded-2xl border border-slate-200 bg-white p-4 shadow-xs">
          <p className="text-xs font-medium text-slate-500">Active Products</p>
          <p className="mt-1 text-2xl font-bold text-slate-900">{products.length}</p>
        </div>
        <div className="rounded-2xl border border-slate-200 bg-white p-4 shadow-xs">
          <p className="text-xs font-medium text-slate-500">Total Orders</p>
          <p className="mt-1 text-2xl font-bold text-slate-900">{orders.length}</p>
        </div>
        <div className="rounded-2xl border border-slate-200 bg-white p-4 shadow-xs">
          <p className="text-xs font-medium text-slate-500">Registered Accounts</p>
          <p className="mt-1 text-2xl font-bold text-slate-900">{users.length}</p>
        </div>
      </div>

      {msg && <div className="rounded-xl bg-emerald-50 p-3 text-sm text-emerald-700">{msg}</div>}
      {error && <div className="rounded-xl bg-red-50 p-3 text-sm text-red-700">{error}</div>}

      {/* 1. VENDORS TAB */}
      {tab === 'vendors' && (
        <div className="space-y-4">
          {vendors.map((v) => (
            <div key={v.id} className="space-y-4 rounded-2xl border border-slate-200 bg-white p-5 text-sm shadow-xs">
              <div className="flex flex-wrap items-start justify-between gap-4">
                <div>
                  <p className="text-base font-bold text-slate-900">
                    {v.businessName}{' '}
                    <span className="ml-2 rounded-full bg-slate-100 px-2.5 py-0.5 text-xs font-bold">{v.status}</span>
                  </p>
                  <p className="mt-0.5 text-xs text-slate-500">
                    {v.businessEmail} • {v.businessPhone} • Commission: {v.commissionRate}%
                  </p>
                  {v.panNumber && (
                    <div className="mt-2 grid gap-1 text-xs text-slate-600 sm:grid-cols-2">
                      <p><strong>Type:</strong> {v.businessType} • <strong>PAN:</strong> {v.panNumber}</p>
                      <p><strong>GST:</strong> {v.gstExempt ? 'Exempt Declared' : (v.gstin || '—')}</p>
                      <p><strong>Bank:</strong> {v.bankAccountHolderName} • A/C {v.bankAccountNumber} • IFSC {v.bankIfscCode}</p>
                      <p><strong>Signatory:</strong> {v.signatoryName} ({v.governmentIdType}: {v.governmentIdNumber})</p>
                      <p className="sm:col-span-2"><strong>Registered Address:</strong> {v.registeredAddress}</p>
                      <p className="sm:col-span-2"><strong>Pickup Address:</strong> {v.pickupAddress}</p>
                    </div>
                  )}
                </div>

                <div className="flex flex-wrap items-center gap-2">
                  {v.status !== 'APPROVED' && (
                    <button
                      onClick={() => runAction(() => adminApi.decideVendor(v.id, 'APPROVE', 'KYC verified and approved by admin'), `Approved ${v.businessName}`)}
                      className="rounded-xl bg-emerald-600 px-3 py-1.5 text-xs font-semibold text-white hover:bg-emerald-700"
                    >
                      Approve
                    </button>
                  )}
                  {v.status === 'PENDING' && (
                    <button
                      onClick={() => runAction(() => adminApi.decideVendor(v.id, 'REJECT', 'KYC details or documents incomplete'), `Rejected ${v.businessName}`)}
                      className="rounded-xl border border-red-200 px-3 py-1.5 text-xs font-semibold text-red-600"
                    >
                      Reject
                    </button>
                  )}
                  {v.status === 'APPROVED' && (
                    <button
                      onClick={() => runAction(() => adminApi.decideVendor(v.id, 'SUSPEND', 'Suspended by admin'), `Suspended ${v.businessName}`)}
                      className="rounded-xl border border-amber-300 px-3 py-1.5 text-xs font-semibold text-amber-700"
                    >
                      Suspend
                    </button>
                  )}
                  <input
                    type="number"
                    step="0.5"
                    placeholder="Comm %"
                    value={commissionDrafts[v.id] ?? ''}
                    onChange={(e) => setCommissionDrafts({ ...commissionDrafts, [v.id]: e.target.value })}
                    className="w-20 rounded-xl border border-slate-300 px-2 py-1 text-xs"
                  />
                  <button
                    onClick={() => runAction(() => adminApi.updateCommission(v.id, commissionDrafts[v.id]), 'Commission updated!')}
                    className="rounded-xl bg-slate-900 px-2.5 py-1.5 text-xs font-semibold text-white"
                  >
                    Set %
                  </button>
                </div>
              </div>

              {v.status === 'PENDING' && v.missingRequiredDocuments?.length > 0 && (
                <div className="rounded-xl border border-amber-200 bg-amber-50 px-3 py-2 text-xs text-amber-900">
                  <strong>Missing Mandatory KYC Docs:</strong> {v.missingRequiredDocuments.join(', ')}
                </div>
              )}

              {v.documents?.length > 0 && (
                <div className="space-y-2 border-t border-slate-100 pt-3">
                  <p className="text-xs font-bold uppercase tracking-wider text-slate-500">Uploaded KYC Documents</p>
                  <div className="grid gap-2 sm:grid-cols-2">
                    {v.documents.map((doc) => (
                      <div key={doc.id} className="flex items-center justify-between gap-2 rounded-xl border border-slate-200 bg-slate-50 px-3 py-2 text-xs">
                        <div>
                          <p className="font-semibold text-slate-900">{doc.documentType}</p>
                          <p className="text-[11px] text-slate-500">Status: <strong>{doc.reviewStatus}</strong></p>
                        </div>
                        <div className="flex items-center gap-1.5">
                          <button
                            type="button"
                            onClick={() => vendorApi.openProtectedDocument(doc.fileUrl).catch((e) => setError(e.message))}
                            className="inline-flex items-center gap-1 rounded-lg border border-slate-300 bg-white px-2 py-1 font-medium text-slate-700 hover:bg-slate-100"
                          >
                            <Eye className="h-3 w-3" /> View
                          </button>
                          {doc.reviewStatus !== 'VERIFIED' && (
                            <button
                              type="button"
                              onClick={() => runAction(() => adminApi.reviewVendorDocument(v.id, doc.id, 'VERIFIED', 'Document verified'), `Verified ${doc.documentType}`)}
                              className="inline-flex items-center gap-1 rounded-lg bg-emerald-600 px-2 py-1 font-semibold text-white"
                            >
                              <CheckCircle2 className="h-3 w-3" /> Verify
                            </button>
                          )}
                          {doc.reviewStatus !== 'REJECTED' && (
                            <button
                              type="button"
                              onClick={() => runAction(() => adminApi.reviewVendorDocument(v.id, doc.id, 'REJECTED', 'Document unclear or mismatched'), `Rejected ${doc.documentType}`)}
                              className="inline-flex items-center gap-1 rounded-lg border border-red-200 bg-white px-2 py-1 font-semibold text-red-600"
                            >
                              <XCircle className="h-3 w-3" /> Reject
                            </button>
                          )}
                        </div>
                      </div>
                    ))}
                  </div>
                </div>
              )}
            </div>
          ))}
        </div>
      )}

      {/* 2. CATEGORIES & PRODUCTS TAB */}
      {tab === 'catalog' && (
        <div className="space-y-6">
          <form onSubmit={handleCreateCategory} className="flex flex-wrap gap-3 rounded-2xl border border-slate-200 bg-white p-4">
            <input required placeholder="Category Name" value={catForm.name} onChange={(e) => setCatForm({ ...catForm, name: e.target.value })} className="rounded-xl border border-slate-300 px-3 py-1.5 text-sm" />
            <input required placeholder="Slug (e.g. electronics)" value={catForm.slug} onChange={(e) => setCatForm({ ...catForm, slug: e.target.value })} className="rounded-xl border border-slate-300 px-3 py-1.5 text-sm" />
            <button className="rounded-xl bg-indigo-600 px-4 py-1.5 text-sm font-semibold text-white">+ Add Category</button>
          </form>

          <div className="rounded-2xl border border-slate-200 bg-white p-4">
            <h3 className="font-semibold text-slate-900">Active Categories</h3>
            <div className="mt-3 flex flex-wrap gap-2">
              {categories.map((c) => (
                <span key={c.id} className="inline-flex items-center gap-2 rounded-full bg-slate-100 px-3 py-1 text-xs font-medium">
                  {c.name} ({c.slug})
                  <button
                    onClick={() => runAction(() => adminApi.deleteCategory(c.id), `Deactivated ${c.name}`)}
                    className="text-red-500 hover:text-red-700"
                  >
                    ×
                  </button>
                </span>
              ))}
            </div>
          </div>

          <div className="divide-y divide-slate-200 rounded-2xl border border-slate-200 bg-white">
            {products.map((p) => (
              <div key={p.id} className="flex items-center justify-between p-4 text-sm">
                <div>
                  <p className="font-semibold text-slate-900">{p.name} ({p.status})</p>
                  <p className="text-xs text-slate-500">SKU: {p.sku} • ₹{Number(p.price).toLocaleString('en-IN')}</p>
                </div>
                <div className="flex gap-2">
                  <button
                    onClick={() => runAction(() => adminApi.moderateProduct(p.id, 'BLOCKED'), `Blocked ${p.name}`)}
                    className="rounded-xl border border-red-200 px-3 py-1 text-xs font-semibold text-red-600"
                  >
                    Block
                  </button>
                  <button
                    onClick={() => runAction(() => adminApi.moderateProduct(p.id, 'ACTIVE'), `Activated ${p.name}`)}
                    className="rounded-xl border border-emerald-200 px-3 py-1 text-xs font-semibold text-emerald-700"
                  >
                    Activate
                  </button>
                </div>
              </div>
            ))}
          </div>
        </div>
      )}

      {/* 3. ORDERS & REFUNDS TAB */}
      {tab === 'orders' && (
        <div className="divide-y divide-slate-200 rounded-2xl border border-slate-200 bg-white">
          {orders.map((o) => (
            <div key={o.parentOrderId} className="flex flex-wrap items-center justify-between gap-4 p-4 text-sm">
              <div>
                <p className="font-semibold text-slate-900">{o.orderNumber} — {o.status}</p>
                <p className="text-xs text-slate-500">Customer #{o.customerId} • Total: ₹{Number(o.totalAmount).toLocaleString('en-IN')}</p>
              </div>
              {['CONFIRMED', 'PROCESSING', 'REFUND_PENDING'].includes(o.status) && (
                <button
                  onClick={() => handleRefundOrder(o.parentOrderId)}
                  className="rounded-xl border border-red-200 px-3 py-1 text-xs font-semibold text-red-600 hover:bg-red-50"
                >
                  Issue Refund
                </button>
              )}
            </div>
          ))}
        </div>
      )}

      {/* 4. USERS TAB */}
      {tab === 'users' && (
        <div className="divide-y divide-slate-200 rounded-2xl border border-slate-200 bg-white">
          {users.map((u) => {
            const label = u.email || u.phoneNumber || `User #${u.id}`;
            return (
              <div key={u.id} className="flex flex-wrap items-center justify-between gap-4 p-4 text-sm">
                <div>
                  <p className="font-semibold text-slate-900">
                    {label}
                    {u.email && u.phoneNumber && (
                      <span className="ml-2 text-xs font-normal text-slate-500">({u.phoneNumber})</span>
                    )}
                  </p>
                  <p className="text-xs text-slate-500">Status: {u.status} • Roles: {u.roles.join(', ')}</p>
                </div>
                {u.status === 'ACTIVE' ? (
                  <button
                    onClick={() => runAction(() => adminApi.updateUserStatus(u.id, 'SUSPENDED'), `Suspended ${label}`)}
                    className="rounded-xl border border-red-200 px-3 py-1.5 text-xs font-semibold text-red-600"
                  >
                    Suspend
                  </button>
                ) : (
                  <button
                    onClick={() => runAction(() => adminApi.updateUserStatus(u.id, 'ACTIVE'), `Activated ${label}`)}
                    className="rounded-xl border border-emerald-200 px-3 py-1.5 text-xs font-semibold text-emerald-700"
                  >
                    Activate
                  </button>
                )}
              </div>
            );
          })}
        </div>
      )}
    </div>
  );
}
