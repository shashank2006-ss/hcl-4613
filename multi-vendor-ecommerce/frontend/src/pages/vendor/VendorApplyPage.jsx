import { useEffect, useState } from 'react';
import { useNavigate } from 'react-router-dom';
import { BadgeCheck, Store } from 'lucide-react';
import { vendorApi } from '../../api/vendorApi';
import { useAuth } from '../../context/AuthContext';

export default function VendorApplyPage() {
  const { user, hasRole, refreshSession } = useAuth();
  const navigate = useNavigate();

  const [vendor, setVendor] = useState(null);
  const [form, setForm] = useState({
    businessName: '',
    businessEmail: user?.email || '',
    businessPhone: user?.phoneNumber || '',
    description: '',
  });
  const [docForm, setDocForm] = useState({ documentType: 'GST_CERT', fileUrl: '' });
  const [msg, setMsg] = useState('');
  const [error, setError] = useState('');

  const loadVendor = () => {
    vendorApi.getMyVendorProfile().then(setVendor).catch(() => setVendor(null));
  };

  useEffect(() => {
    loadVendor();
  }, []);

  const handleApply = async (e) => {
    e.preventDefault();
    setError('');
    setMsg('');
    try {
      const saved = await vendorApi.applyVendor(form);
      setVendor(saved);
      setMsg('Application submitted! An admin will review and approve it shortly.');
    } catch (err) {
      setError(err.message);
    }
  };

  const handleUploadDoc = async (e) => {
    e.preventDefault();
    setError('');
    try {
      await vendorApi.uploadDocument(docForm);
      setDocForm({ documentType: 'GST_CERT', fileUrl: '' });
      setMsg('Verification document attached.');
      loadVendor();
    } catch (err) {
      setError(err.message);
    }
  };

  const handleActivateVendor = async () => {
    await refreshSession();
    navigate('/vendor');
  };

  if (hasRole('ROLE_VENDOR')) {
    return (
      <div className="mx-auto max-w-lg rounded-3xl border border-emerald-200 bg-white p-8 text-center shadow-xs">
        <BadgeCheck className="mx-auto h-10 w-10 text-emerald-600" />
        <h2 className="mt-3 text-xl font-bold text-slate-900">Your seller store is active!</h2>
        <button
          onClick={() => navigate('/vendor')}
          className="mt-4 rounded-xl bg-indigo-600 px-5 py-2.5 text-sm font-semibold text-white hover:bg-indigo-700"
        >
          Go to Vendor Hub
        </button>
      </div>
    );
  }

  return (
    <div className="mx-auto max-w-2xl space-y-6">
      <div className="rounded-3xl bg-gradient-to-r from-indigo-600 to-indigo-800 p-6 text-white shadow-xs">
        <div className="flex items-center gap-2 text-xs font-semibold uppercase tracking-wider text-indigo-100">
          <Store className="h-4 w-4" /> Seller Onboarding
        </div>
        <h1 className="mt-1 text-2xl font-bold">Start Selling on MarketHub</h1>
        <p className="mt-1 text-sm text-indigo-100">
          1. Submit your store details &rarr; 2. Admin reviews &rarr; 3. List products and manage orders.
        </p>
      </div>

      {msg && <div className="rounded-xl bg-emerald-50 p-3 text-sm text-emerald-700">{msg}</div>}
      {error && <div className="rounded-xl bg-red-50 p-3 text-sm text-red-700">{error}</div>}

      {vendor && (
        <div className="space-y-3 rounded-2xl border border-slate-200 bg-white p-6 shadow-xs">
          <div className="flex items-center justify-between">
            <h2 className="text-lg font-bold text-slate-900">{vendor.businessName}</h2>
            <span className="rounded-full bg-indigo-50 px-3 py-1 text-xs font-bold text-indigo-700">
              {vendor.status}
            </span>
          </div>
          {vendor.remarks && <p className="text-sm text-slate-600">Admin remarks: {vendor.remarks}</p>}

          {vendor.status === 'APPROVED' && (
            <button
              onClick={handleActivateVendor}
              className="rounded-xl bg-emerald-600 px-5 py-2.5 text-sm font-semibold text-white hover:bg-emerald-700"
            >
              Activate Vendor Session &amp; Open Hub
            </button>
          )}

          {/* Attach verification documents */}
          <form onSubmit={handleUploadDoc} className="mt-4 flex flex-wrap gap-2 border-t border-slate-100 pt-4">
            <input
              required
              placeholder="Document Type (e.g. PAN, GST)"
              value={docForm.documentType}
              onChange={(e) => setDocForm({ ...docForm, documentType: e.target.value })}
              className="rounded-xl border border-slate-300 px-3 py-1.5 text-sm"
            />
            <input
              required
              placeholder="Document URL (https://...)"
              value={docForm.fileUrl}
              onChange={(e) => setDocForm({ ...docForm, fileUrl: e.target.value })}
              className="flex-1 rounded-xl border border-slate-300 px-3 py-1.5 text-sm"
            />
            <button className="rounded-xl border border-indigo-600 px-4 py-1.5 text-sm font-semibold text-indigo-600">
              Attach Doc
            </button>
          </form>
        </div>
      )}

      {(!vendor || vendor.status === 'REJECTED') && (
        <form onSubmit={handleApply} className="space-y-4 rounded-2xl border border-slate-200 bg-white p-6 shadow-xs">
          <h2 className="text-lg font-bold text-slate-900">Store Application</h2>
          <input required placeholder="Business / Shop Name" value={form.businessName} onChange={(e) => setForm({ ...form, businessName: e.target.value })} className="w-full rounded-xl border border-slate-300 px-3 py-2 text-sm" />
          <input required type="email" placeholder="Business Email" value={form.businessEmail} onChange={(e) => setForm({ ...form, businessEmail: e.target.value })} className="w-full rounded-xl border border-slate-300 px-3 py-2 text-sm" />
          <input required placeholder="Business Phone" value={form.businessPhone} onChange={(e) => setForm({ ...form, businessPhone: e.target.value })} className="w-full rounded-xl border border-slate-300 px-3 py-2 text-sm" />
          <textarea rows={3} placeholder="Tell buyers what your store sells" value={form.description} onChange={(e) => setForm({ ...form, description: e.target.value })} className="w-full rounded-xl border border-slate-300 p-2.5 text-sm" />
          <button className="rounded-xl bg-indigo-600 px-5 py-2.5 text-sm font-semibold text-white hover:bg-indigo-700">
            Submit Application
          </button>
        </form>
      )}
    </div>
  );
}
