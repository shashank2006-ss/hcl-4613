import { useEffect, useState } from 'react';
import { useNavigate } from 'react-router-dom';
import { BadgeCheck, Camera, CheckCircle2, Clock, Eye, FileText, Store, Upload, XCircle } from 'lucide-react';
import { vendorApi } from '../../api/vendorApi';
import { useAuth } from '../../context/AuthContext';
import CameraCaptureModal from '../../components/CameraCaptureModal';

const DOC_REQUIREMENTS = [
  {
    type: 'PAN_CARD',
    label: 'PAN Card',
    hint: 'Personal PAN (sole proprietor) or Business PAN (firm/company)',
    required: true,
  },
  {
    type: 'GST_CERT',
    label: 'GSTIN / GST Certificate',
    hint: 'Standard GST certificate (not required if GST Exemption is declared)',
    requiredWhenTaxable: true,
  },
  {
    type: 'CANCELLED_CHEQUE',
    label: 'Bank Proof (Cancelled Cheque / Statement)',
    hint: 'Active bank account proof clearly showing account number & IFSC',
    required: true,
  },
  {
    type: 'ADDRESS_PROOF',
    label: 'Address & Pickup Proof',
    hint: 'Electricity bill, rent agreement + NOC, or property tax receipt',
    required: true,
  },
  {
    type: 'GOVT_ID',
    label: 'Government Identity Proof',
    hint: 'Aadhaar, Passport, Voter ID, or Driving License of signatory',
    required: true,
  },
  {
    type: 'BRAND_AUTH',
    label: 'Category License / Brand Authorization',
    hint: 'Optional unless selling restricted brands or regulated categories',
    required: false,
  },
];

const DOC_STATUS_STYLE = {
  VERIFIED: 'bg-emerald-50 text-emerald-700 border-emerald-200',
  REJECTED: 'bg-red-50 text-red-700 border-red-200',
  PENDING: 'bg-amber-50 text-amber-800 border-amber-200',
};

export default function VendorApplyPage() {
  const { user, hasRole, refreshSession } = useAuth();
  const navigate = useNavigate();

  const [vendor, setVendor] = useState(null);
  const [sameAsBusiness, setSameAsBusiness] = useState(true);
  const [form, setForm] = useState({
    businessName: '',
    businessEmail: user?.email || '',
    businessPhone: user?.phoneNumber || '',
    description: '',
    businessType: 'SOLE_PROPRIETOR',
    panNumber: '',
    gstExempt: false,
    gstin: '',
    bankAccountHolderName: '',
    bankAccountNumber: '',
    bankIfscCode: '',
    registeredAddress: '',
    pickupAddress: '',
    governmentIdType: 'AADHAAR',
    governmentIdNumber: '',
    signatoryName: '',
  });
  const [uploadingType, setUploadingType] = useState('');
  const [cameraDocType, setCameraDocType] = useState('');
  const [urlDoc, setUrlDoc] = useState({ documentType: 'PAN_CARD', fileUrl: '' });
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
    const payload = {
      ...form,
      pickupAddress: sameAsBusiness ? form.registeredAddress : form.pickupAddress,
    };
    try {
      const saved = await vendorApi.applyVendor(payload);
      setVendor(saved);
      setMsg('Store & KYC details saved! Now upload your required KYC documents below for admin verification.');
    } catch (err) {
      setError(err.message);
    }
  };

  const handleFileUpload = async (documentType, file) => {
    if (!file) return;
    setError('');
    setMsg('');
    setUploadingType(documentType);
    try {
      await vendorApi.uploadDocumentFile(documentType, file);
      setMsg(`${documentType.replace(/_/g, ' ')} uploaded successfully.`);
      loadVendor();
    } catch (err) {
      setError(err.message);
    } finally {
      setUploadingType('');
    }
  };

  const handleUploadDocUrl = async (e) => {
    e.preventDefault();
    setError('');
    setMsg('');
    try {
      await vendorApi.uploadDocument(urlDoc);
      setUrlDoc((prev) => ({ ...prev, fileUrl: '' }));
      setMsg('Verification document URL attached.');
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
        <h2 className="mt-3 text-xl font-bold text-slate-900">Your seller store is KYC-verified &amp; active!</h2>
        <button
          onClick={() => navigate('/vendor')}
          className="mt-4 rounded-xl bg-indigo-600 px-5 py-2.5 text-sm font-semibold text-white hover:bg-indigo-700"
        >
          Go to Vendor Hub
        </button>
      </div>
    );
  }

  const docsByType = Object.fromEntries((vendor?.documents || []).map((d) => [d.documentType, d]));

  return (
    <div className="mx-auto max-w-3xl space-y-6">
      {cameraDocType && (
        <CameraCaptureModal
          onCapture={(file) => {
            const targetType = cameraDocType;
            setCameraDocType('');
            handleFileUpload(targetType, file);
          }}
          onClose={() => setCameraDocType('')}
        />
      )}

      <div className="rounded-3xl bg-gradient-to-r from-indigo-600 to-indigo-800 p-6 text-white shadow-xs">
        <div className="flex items-center gap-2 text-xs font-semibold uppercase tracking-wider text-indigo-100">
          <Store className="h-4 w-4" /> Seller KYC &amp; Onboarding
        </div>
        <h1 className="mt-1 text-2xl font-bold">Start Selling on MarketHub</h1>
        <p className="mt-1 text-sm text-indigo-100">
          1. Submit Business, PAN/GST &amp; Bank details &rarr; 2. Upload KYC documents &rarr; 3. Admin verifies &amp; activates your store.
        </p>
      </div>

      {msg && <div className="rounded-xl bg-emerald-50 p-3 text-sm text-emerald-700">{msg}</div>}
      {error && <div className="rounded-xl bg-red-50 p-3 text-sm text-red-700">{error}</div>}

      {vendor && (
        <div className="space-y-5 rounded-3xl border border-slate-200 bg-white p-6 shadow-xs">
          <div className="flex flex-wrap items-center justify-between gap-2 border-b border-slate-100 pb-4">
            <div>
              <h2 className="text-lg font-bold text-slate-900">{vendor.businessName}</h2>
              <p className="text-xs text-slate-500">
                PAN: <strong>{vendor.panNumber}</strong> •{' '}
                {vendor.gstExempt ? 'GST Exempt Declared' : `GSTIN: ${vendor.gstin}`} •{' '}
                IFSC: <strong>{vendor.bankIfscCode}</strong>
              </p>
            </div>
            <span className="rounded-full bg-indigo-50 px-3 py-1 text-xs font-bold text-indigo-700">
              {vendor.status}
            </span>
          </div>

          {vendor.remarks && (
            <p className="rounded-xl bg-slate-50 p-3 text-sm text-slate-700">
              <strong>Admin Remarks:</strong> {vendor.remarks}
            </p>
          )}

          {vendor.status === 'APPROVED' && (
            <button
              onClick={handleActivateVendor}
              className="rounded-xl bg-emerald-600 px-5 py-2.5 text-sm font-semibold text-white hover:bg-emerald-700"
            >
              Activate Vendor Session &amp; Open Hub
            </button>
          )}

          {vendor.status === 'PENDING' && (
            <div
              className={`rounded-2xl border p-4 text-sm ${
                vendor.missingRequiredDocuments?.length === 0
                  ? 'border-emerald-200 bg-emerald-50 text-emerald-800'
                  : 'border-amber-200 bg-amber-50 text-amber-900'
              }`}
            >
              {vendor.missingRequiredDocuments?.length === 0 ? (
                <span>All mandatory KYC documents are uploaded. Your application is queued for Admin verification!</span>
              ) : (
                <span>
                  <strong>Action needed before Admin approval:</strong> Please upload:{' '}
                  {vendor.missingRequiredDocuments.map((d) => d.replace(/_/g, ' ')).join(', ')}.
                </span>
              )}
            </div>
          )}

          {/* Document Verification Checklist */}
          <div className="space-y-3">
            <h3 className="text-base font-bold text-slate-900">KYC Verification Documents</h3>
            <div className="space-y-3">
              {DOC_REQUIREMENTS.map((req) => {
                const isRequired = req.required || (req.requiredWhenTaxable && !vendor.gstExempt);
                const doc = docsByType[req.type];
                return (
                  <div key={req.type} className="rounded-2xl border border-slate-200 p-4">
                    <div className="flex flex-wrap items-start justify-between gap-3">
                      <div>
                        <div className="flex flex-wrap items-center gap-2">
                          <FileText className="h-4 w-4 text-indigo-600" />
                          <span className="text-sm font-bold text-slate-900">{req.label}</span>
                          {isRequired ? (
                            <span className="rounded bg-slate-100 px-1.5 py-0.5 text-[10px] font-bold uppercase text-slate-600">
                              Required
                            </span>
                          ) : (
                            <span className="rounded bg-slate-50 px-1.5 py-0.5 text-[10px] font-medium text-slate-400">
                              {req.requiredWhenTaxable && vendor.gstExempt ? 'Exempt' : 'Optional'}
                            </span>
                          )}
                          {doc && (
                            <span className={`inline-flex items-center gap-1 rounded-full border px-2 py-0.5 text-[11px] font-semibold ${DOC_STATUS_STYLE[doc.reviewStatus] || ''}`}>
                              {doc.reviewStatus === 'VERIFIED' && <CheckCircle2 className="h-3 w-3" />}
                              {doc.reviewStatus === 'REJECTED' && <XCircle className="h-3 w-3" />}
                              {doc.reviewStatus === 'PENDING' && <Clock className="h-3 w-3" />}
                              {doc.reviewStatus}
                            </span>
                          )}
                        </div>
                        <p className="mt-1 text-xs text-slate-500">{req.hint}</p>
                        {doc?.reviewRemarks && (
                          <p className="mt-1 text-xs font-medium text-red-600">Admin note: {doc.reviewRemarks}</p>
                        )}
                      </div>

                      <div className="flex flex-wrap items-center gap-2">
                        {doc && (
                          <button
                            type="button"
                            onClick={() => vendorApi.openProtectedDocument(doc.fileUrl).catch((e) => setError(e.message))}
                            className="inline-flex items-center gap-1 rounded-xl border border-slate-300 px-3 py-1.5 text-xs font-semibold text-slate-700 hover:bg-slate-50"
                          >
                            <Eye className="h-3.5 w-3.5" /> View
                          </button>
                        )}
                        <label className="inline-flex cursor-pointer items-center gap-1.5 rounded-xl bg-indigo-600 px-3 py-1.5 text-xs font-semibold text-white hover:bg-indigo-700">
                          <Upload className="h-3.5 w-3.5" />
                          {uploadingType === req.type ? 'Uploading...' : doc ? 'Replace File' : 'Upload PDF / Photo'}
                          <input
                            type="file"
                            accept="application/pdf,image/jpeg,image/png,image/webp"
                            className="hidden"
                            onChange={(e) => handleFileUpload(req.type, e.target.files?.[0])}
                          />
                        </label>
                        <button
                          type="button"
                          onClick={() => setCameraDocType(req.type)}
                          className="inline-flex items-center gap-1 rounded-xl border border-indigo-200 bg-indigo-50 px-3 py-1.5 text-xs font-semibold text-indigo-700 hover:bg-indigo-100"
                        >
                          <Camera className="h-3.5 w-3.5" /> Camera
                        </button>
                      </div>
                    </div>
                  </div>
                );
              })}
            </div>

            {/* Optional external link fallback */}
            <form onSubmit={handleUploadDocUrl} className="flex flex-wrap gap-2 border-t border-slate-100 pt-3">
              <select
                value={urlDoc.documentType}
                onChange={(e) => setUrlDoc({ ...urlDoc, documentType: e.target.value })}
                className="rounded-xl border border-slate-300 bg-white px-3 py-1.5 text-xs font-medium"
              >
                {DOC_REQUIREMENTS.map((r) => (
                  <option key={r.type} value={r.type}>{r.label}</option>
                ))}
              </select>
              <input
                required
                placeholder="Or paste external document URL (https://...)"
                value={urlDoc.fileUrl}
                onChange={(e) => setUrlDoc({ ...urlDoc, fileUrl: e.target.value })}
                className="flex-1 rounded-xl border border-slate-300 px-3 py-1.5 text-xs"
              />
              <button className="rounded-xl border border-indigo-600 px-3 py-1.5 text-xs font-semibold text-indigo-600 hover:bg-indigo-50">
                Attach URL
              </button>
            </form>
          </div>
        </div>
      )}

      {(!vendor || vendor.status === 'REJECTED') && (
        <form onSubmit={handleApply} className="space-y-6 rounded-3xl border border-slate-200 bg-white p-6 shadow-xs">
          <div>
            <h2 className="text-lg font-bold text-slate-900">1. Business &amp; Tax Registration (PAN / GSTIN)</h2>
            <div className="mt-3 grid gap-3 sm:grid-cols-2">
              <input required placeholder="Legal / Store Name" value={form.businessName} onChange={(e) => setForm({ ...form, businessName: e.target.value })} className="rounded-xl border border-slate-300 px-3 py-2 text-sm" />
              <select value={form.businessType} onChange={(e) => setForm({ ...form, businessType: e.target.value })} className="rounded-xl border border-slate-300 bg-white px-3 py-2 text-sm">
                <option value="SOLE_PROPRIETOR">Sole Proprietorship</option>
                <option value="PARTNERSHIP">Partnership Firm</option>
                <option value="LLP">LLP</option>
                <option value="PRIVATE_LIMITED">Private Limited Company</option>
              </select>
              <input required type="email" placeholder="Business Email" value={form.businessEmail} onChange={(e) => setForm({ ...form, businessEmail: e.target.value })} className="rounded-xl border border-slate-300 px-3 py-2 text-sm" />
              <input required placeholder="Business Phone" value={form.businessPhone} onChange={(e) => setForm({ ...form, businessPhone: e.target.value })} className="rounded-xl border border-slate-300 px-3 py-2 text-sm" />
              <input required placeholder="PAN Number (e.g. ABCDE1234F)" value={form.panNumber} onChange={(e) => setForm({ ...form, panNumber: e.target.value.toUpperCase() })} className="rounded-xl border border-slate-300 px-3 py-2 text-sm uppercase" />
              <div className="flex flex-col justify-center gap-1">
                <input
                  required={!form.gstExempt}
                  disabled={form.gstExempt}
                  placeholder="15-digit GSTIN (e.g. 29ABCDE1234F1Z5)"
                  value={form.gstExempt ? '' : form.gstin}
                  onChange={(e) => setForm({ ...form, gstin: e.target.value.toUpperCase() })}
                  className="rounded-xl border border-slate-300 px-3 py-2 text-sm uppercase disabled:bg-slate-100"
                />
                <label className="flex items-center gap-2 text-xs text-slate-600">
                  <input
                    type="checkbox"
                    checked={form.gstExempt}
                    onChange={(e) => setForm({ ...form, gstExempt: e.target.checked })}
                  />
                  Declare GST exemption (eligible small/local seller)
                </label>
              </div>
              <textarea rows={2} placeholder="What categories / products do you sell?" value={form.description} onChange={(e) => setForm({ ...form, description: e.target.value })} className="rounded-xl border border-slate-300 p-2.5 text-sm sm:col-span-2" />
            </div>
          </div>

          <div className="border-t border-slate-100 pt-5">
            <h2 className="text-lg font-bold text-slate-900">2. Bank Account &amp; Business/Pickup Address</h2>
            <div className="mt-3 grid gap-3 sm:grid-cols-3">
              <input required placeholder="Account Holder Name" value={form.bankAccountHolderName} onChange={(e) => setForm({ ...form, bankAccountHolderName: e.target.value })} className="rounded-xl border border-slate-300 px-3 py-2 text-sm" />
              <input required placeholder="Bank Account Number" value={form.bankAccountNumber} onChange={(e) => setForm({ ...form, bankAccountNumber: e.target.value })} className="rounded-xl border border-slate-300 px-3 py-2 text-sm" />
              <input required placeholder="IFSC Code (e.g. HDFC0001234)" value={form.bankIfscCode} onChange={(e) => setForm({ ...form, bankIfscCode: e.target.value.toUpperCase() })} className="rounded-xl border border-slate-300 px-3 py-2 text-sm uppercase" />
            </div>
            <div className="mt-3 space-y-3">
              <textarea required rows={2} placeholder="Registered Place of Business Address (with City, State, PIN)" value={form.registeredAddress} onChange={(e) => setForm({ ...form, registeredAddress: e.target.value })} className="w-full rounded-xl border border-slate-300 p-2.5 text-sm" />
              <label className="flex items-center gap-2 text-xs text-slate-600">
                <input type="checkbox" checked={sameAsBusiness} onChange={(e) => setSameAsBusiness(e.target.checked)} />
                Pickup / Warehouse address is the same as registered business address
              </label>
              {!sameAsBusiness && (
                <textarea required rows={2} placeholder="Warehouse / Pickup Address (with PIN)" value={form.pickupAddress} onChange={(e) => setForm({ ...form, pickupAddress: e.target.value })} className="w-full rounded-xl border border-slate-300 p-2.5 text-sm" />
              )}
            </div>
          </div>

          <div className="border-t border-slate-100 pt-5">
            <h2 className="text-lg font-bold text-slate-900">3. Authorized Signatory &amp; Identity Proof</h2>
            <div className="mt-3 grid gap-3 sm:grid-cols-3">
              <input required placeholder="Authorized Signatory Name" value={form.signatoryName} onChange={(e) => setForm({ ...form, signatoryName: e.target.value })} className="rounded-xl border border-slate-300 px-3 py-2 text-sm" />
              <select value={form.governmentIdType} onChange={(e) => setForm({ ...form, governmentIdType: e.target.value })} className="rounded-xl border border-slate-300 bg-white px-3 py-2 text-sm">
                <option value="AADHAAR">Aadhaar Card</option>
                <option value="PASSPORT">Passport</option>
                <option value="VOTER_ID">Voter ID</option>
                <option value="DRIVING_LICENSE">Driving License</option>
              </select>
              <input required placeholder="ID Number / Last 4 Digits" value={form.governmentIdNumber} onChange={(e) => setForm({ ...form, governmentIdNumber: e.target.value })} className="rounded-xl border border-slate-300 px-3 py-2 text-sm" />
            </div>
          </div>

          <button className="w-full rounded-xl bg-indigo-600 py-3 text-sm font-semibold text-white hover:bg-indigo-700">
            Save KYC Details &amp; Proceed to Document Upload
          </button>
        </form>
      )}
    </div>
  );
}
