import { useEffect, useState } from 'react';
import { useNavigate } from 'react-router-dom';
import { vendorApi } from '../../api/vendorApi';
import { useAuth } from '../../context/AuthContext';

export default function VendorApplyPage() {
  const { user, hasRole, refreshSession } = useAuth();
  const navigate = useNavigate();

  const [vendor, setVendor] = useState(null);
  const [form, setForm] = useState({
    businessName: '',
    businessEmail: user?.email || '',
    businessPhone: '',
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
      setMsg('Application submitted! An admin will review it shortly.');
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
      <div className="mx-auto max-w-lg rounded-2xl border border-emerald-200 bg-white p-8 text-center">
        <h2 className="text-xl font-bold text-slate-900">Your store is active!</h2>
        <button
          onClick={() => navigate('/vendor')}
          className="mt-4 rounded-lg bg-indigo-600 px-5 py-2 text-sm font-semibold text-white"
        >
          Go to Vendor Hub
        </button>
      </div>
    );
  }

  return (
    <div className="mx-auto max-w-2xl space-y-6">
      <h1 className="text-2xl font-bold text-slate-900">Become a Vendor</h1>
      {msg && <div className="rounded-lg bg-emerald-50 p-3 text-sm text-emerald-700">{msg}</div>}
      {error && <div className="rounded-lg bg-red-50 p-3 text-sm text-red-700">{error}</div>}

      {vendor && (
        <div className="rounded-2xl border border-slate-200 bg-white p-6 shadow-sm space-y-3">
          <div className="flex items-center justify-between">
            <h2 className="text-lg font-semibold text-slate-900">{vendor.businessName}</h2>
            <span className="rounded-full bg-indigo-50 px-3 py-1 text-xs font-bold text-indigo-700">
              {vendor.status}
            </span>
          </div>
          {vendor.remarks && <p className="text-sm text-slate-600">Admin remarks: {vendor.remarks}</p>}

          {vendor.status === 'APPROVED' && (
            <button
              onClick={handleActivateVendor}
              className="rounded-lg bg-emerald-600 px-4 py-2 text-sm font-semibold text-white hover:bg-emerald-700"
            >
              Activate Vendor Session & Open Hub
            </button>
          )}

          {/* Attach verification documents */}
          <form onSubmit={handleUploadDoc} className="mt-4 flex flex-wrap gap-2 border-t border-slate-100 pt-4">
            <input
              required
              placeholder="Document Type (e.g. PAN, GST)"
              value={docForm.documentType}
              onChange={(e) => setDocForm({ ...docForm, documentType: e.target.value })}
              className="rounded-lg border border-slate-300 px-3 py-1.5 text-sm"
            />
            <input
              required
              placeholder="Document URL (https://...)"
              value={docForm.fileUrl}
              onChange={(e) => setDocForm({ ...docForm, fileUrl: e.target.value })}
              className="flex-1 rounded-lg border border-slate-300 px-3 py-1.5 text-sm"
            />
            <button className="rounded-lg border border-indigo-600 px-4 py-1.5 text-sm font-semibold text-indigo-600">
              Attach Doc
            </button>
          </form>
        </div>
      )}

      {(!vendor || vendor.status === 'REJECTED') && (
        <form onSubmit={handleApply} className="rounded-2xl border border-slate-200 bg-white p-6 shadow-sm space-y-4">
          <h2 className="text-lg font-semibold text-slate-900">Store Application</h2>
          <input required placeholder="Business Name" value={form.businessName} onChange={(e) => setForm({ ...form, businessName: e.target.value })} className="w-full rounded-lg border border-slate-300 px-3 py-2 text-sm" />
          <input required type="email" placeholder="Business Email" value={form.businessEmail} onChange={(e) => setForm({ ...form, businessEmail: e.target.value })} className="w-full rounded-lg border border-slate-300 px-3 py-2 text-sm" />
          <input required placeholder="Business Phone" value={form.businessPhone} onChange={(e) => setForm({ ...form, businessPhone: e.target.value })} className="w-full rounded-lg border border-slate-300 px-3 py-2 text-sm" />
          <textarea rows={3} placeholder="Store description" value={form.description} onChange={(e) => setForm({ ...form, description: e.target.value })} className="w-full rounded-lg border border-slate-300 p-2.5 text-sm" />
          <button className="rounded-lg bg-indigo-600 px-5 py-2 text-sm font-semibold text-white hover:bg-indigo-700">
            Submit Application
          </button>
        </form>
      )}
    </div>
  );
}