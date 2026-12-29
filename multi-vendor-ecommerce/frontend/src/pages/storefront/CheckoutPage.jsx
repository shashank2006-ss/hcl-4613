import { useEffect, useState } from 'react';
import { useNavigate } from 'react-router-dom';
import { CheckCircle2, CreditCard, MapPin, ShieldCheck, Smartphone, Wallet } from 'lucide-react';
import { userApi } from '../../api/userApi';
import { orderApi, signDevPayment } from '../../api/orderApi';

const PAYMENT_OPTIONS = [
  { id: 'UPI', label: 'UPI / QR', sub: 'Google Pay, PhonePe, Paytm', icon: Smartphone },
  { id: 'CARD', label: 'Credit / Debit Card', sub: 'Visa, Mastercard, RuPay', icon: CreditCard },
  { id: 'RAZORPAY', label: 'Razorpay Checkout', sub: 'Wallets & Netbanking', icon: Wallet },
];

export default function CheckoutPage() {
  const navigate = useNavigate();
  const [addresses, setAddresses] = useState([]);
  const [selectedAddressId, setSelectedAddressId] = useState('');
  const [paymentMethod, setPaymentMethod] = useState('UPI');
  const [newAddr, setNewAddr] = useState({
    line1: '', line2: '', city: '', state: '', postalCode: '', country: 'IN', isDefault: true,
  });
  const [pendingOrder, setPendingOrder] = useState(null);
  const [error, setError] = useState('');
  const [loading, setLoading] = useState(false);

  useEffect(() => {
    userApi.getAddresses().then((list) => {
      setAddresses(list);
      const def = list.find((a) => a.isDefault) || list[0];
      if (def) setSelectedAddressId(String(def.id));
    }).catch((err) => setError(err.message));
  }, []);

  const handleAddAddress = async (e) => {
    e.preventDefault();
    setError('');
    try {
      const created = await userApi.addAddress(newAddr);
      setAddresses((prev) => [...prev, created]);
      setSelectedAddressId(String(created.id));
      setNewAddr({ line1: '', line2: '', city: '', state: '', postalCode: '', country: 'IN', isDefault: false });
    } catch (err) {
      setError(err.message);
    }
  };

  const handlePlaceOrder = async () => {
    if (!selectedAddressId) return setError('Please select or add a delivery address first.');
    setError('');
    setLoading(true);
    try {
      const order = await orderApi.checkout(Number(selectedAddressId), paymentMethod);
      setPendingOrder(order);
    } catch (err) {
      setError(err.message);
    } finally {
      setLoading(false);
    }
  };

  const handleVerifyPayment = async () => {
    if (!pendingOrder?.payment) return;
    setError('');
    setLoading(true);
    try {
      const providerOrderId = pendingOrder.payment.providerOrderId;
      const providerPaymentId = `pay_ui_${Date.now()}`;
      const signature = await signDevPayment(providerOrderId, providerPaymentId);

      await orderApi.verifyPayment({
        orderId: pendingOrder.parentOrderId,
        providerOrderId,
        providerPaymentId,
        signature,
      });
      window.dispatchEvent(new Event('cart:updated'));
      navigate('/orders');
    } catch (err) {
      setError(err.message);
    } finally {
      setLoading(false);
    }
  };

  return (
    <div className="mx-auto max-w-3xl space-y-6">
      <h1 className="text-2xl font-bold text-slate-900">Checkout</h1>
      {error && <div className="rounded-xl bg-red-50 p-3 text-sm text-red-700">{error}</div>}

      {pendingOrder ? (
        <div className="space-y-4 rounded-3xl border border-indigo-200 bg-white p-8 shadow-xs">
          <div className="flex items-center gap-2 text-indigo-600">
            <CheckCircle2 className="h-6 w-6" />
            <h2 className="text-xl font-bold text-slate-900">
              Order Created: {pendingOrder.orderNumber}
            </h2>
          </div>
          <p className="text-sm text-slate-600">
            Total Payable:{' '}
            <span className="font-bold text-slate-900">
              ₹{Number(pendingOrder.totalAmount).toLocaleString('en-IN')}
            </span>{' '}
            • Reference:{' '}
            <code className="rounded bg-slate-100 px-1.5 py-0.5">{pendingOrder.payment?.providerOrderId}</code>
          </p>
          <button
            disabled={loading}
            onClick={handleVerifyPayment}
            className="inline-flex items-center gap-2 rounded-xl bg-emerald-600 px-6 py-3 text-sm font-semibold text-white transition hover:bg-emerald-700 disabled:opacity-50"
          >
            <ShieldCheck className="h-4 w-4" />
            {loading ? 'Confirming payment...' : `Complete ${paymentMethod} Payment`}
          </button>
        </div>
      ) : (
        <>
          <div className="space-y-4 rounded-3xl border border-slate-200 bg-white p-6 shadow-xs">
            <div className="flex items-center gap-2">
              <MapPin className="h-5 w-5 text-indigo-600" />
              <h2 className="text-lg font-bold text-slate-900">1. Delivery Address</h2>
            </div>

            {addresses.length === 0 && (
              <p className="text-xs text-slate-500">Add your shipping address below to continue.</p>
            )}

            {addresses.map((addr) => (
              <label
                key={addr.id}
                className={`flex cursor-pointer items-start gap-3 rounded-2xl border p-3.5 transition ${
                  selectedAddressId === String(addr.id)
                    ? 'border-indigo-600 bg-indigo-50/40'
                    : 'border-slate-200 hover:bg-slate-50'
                }`}
              >
                <input
                  type="radio"
                  name="address"
                  checked={selectedAddressId === String(addr.id)}
                  onChange={() => setSelectedAddressId(String(addr.id))}
                  className="mt-1"
                />
                <span className="text-sm text-slate-700">
                  {addr.line1}
                  {addr.line2 ? `, ${addr.line2}` : ''}, {addr.city}, {addr.state} {addr.postalCode}, {addr.country}
                </span>
              </label>
            ))}

            <form onSubmit={handleAddAddress} className="grid gap-3 border-t border-slate-100 pt-4 sm:grid-cols-2">
              <input
                required
                placeholder="House / Flat / Street Address"
                value={newAddr.line1}
                onChange={(e) => setNewAddr({ ...newAddr, line1: e.target.value })}
                className="rounded-xl border border-slate-300 px-3 py-2 text-sm sm:col-span-2"
              />
              <input
                placeholder="Landmark / Apartment (optional)"
                value={newAddr.line2}
                onChange={(e) => setNewAddr({ ...newAddr, line2: e.target.value })}
                className="rounded-xl border border-slate-300 px-3 py-2 text-sm sm:col-span-2"
              />
              <input
                required
                placeholder="City"
                value={newAddr.city}
                onChange={(e) => setNewAddr({ ...newAddr, city: e.target.value })}
                className="rounded-xl border border-slate-300 px-3 py-2 text-sm"
              />
              <input
                required
                placeholder="State"
                value={newAddr.state}
                onChange={(e) => setNewAddr({ ...newAddr, state: e.target.value })}
                className="rounded-xl border border-slate-300 px-3 py-2 text-sm"
              />
              <input
                required
                placeholder="PIN / Postal Code"
                value={newAddr.postalCode}
                onChange={(e) => setNewAddr({ ...newAddr, postalCode: e.target.value })}
                className="rounded-xl border border-slate-300 px-3 py-2 text-sm"
              />
              <button className="rounded-xl border border-indigo-600 px-4 py-2 text-sm font-semibold text-indigo-600 transition hover:bg-indigo-50">
                + Save Address
              </button>
            </form>
          </div>

          <div className="space-y-4 rounded-3xl border border-slate-200 bg-white p-6 shadow-xs">
            <h2 className="text-lg font-bold text-slate-900">2. Payment Method</h2>
            <div className="grid gap-3 sm:grid-cols-3">
              {PAYMENT_OPTIONS.map(({ id, label, sub, icon: Icon }) => (
                <button
                  key={id}
                  type="button"
                  onClick={() => setPaymentMethod(id)}
                  className={`flex flex-col items-start rounded-2xl border p-4 text-left transition ${
                    paymentMethod === id
                      ? 'border-indigo-600 bg-indigo-50/50 ring-1 ring-indigo-600'
                      : 'border-slate-200 hover:bg-slate-50'
                  }`}
                >
                  <Icon className={`h-5 w-5 ${paymentMethod === id ? 'text-indigo-600' : 'text-slate-500'}`} />
                  <span className="mt-2 text-sm font-bold text-slate-900">{label}</span>
                  <span className="mt-0.5 text-xs text-slate-500">{sub}</span>
                </button>
              ))}
            </div>

            <button
              disabled={loading || !selectedAddressId}
              onClick={handlePlaceOrder}
              className="w-full rounded-xl bg-indigo-600 py-3 text-sm font-semibold text-white transition hover:bg-indigo-700 disabled:opacity-50"
            >
              {loading ? 'Creating order...' : 'Place Order'}
            </button>
          </div>
        </>
      )}
    </div>
  );
}
