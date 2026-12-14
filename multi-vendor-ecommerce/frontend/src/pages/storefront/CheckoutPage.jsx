import { useEffect, useState } from 'react';
import { useNavigate } from 'react-router-dom';
import { userApi } from '../../api/userApi';
import { orderApi, signDevPayment } from '../../api/orderApi';

export default function CheckoutPage() {
  const navigate = useNavigate();
  const [addresses, setAddresses] = useState([]);
  const [selectedAddressId, setSelectedAddressId] = useState('');
  const [paymentMethod, setPaymentMethod] = useState('RAZORPAY');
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
    if (!selectedAddressId) return setError('Select or add a delivery address.');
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
      {error && <div className="rounded-lg bg-red-50 p-3 text-sm text-red-700">{error}</div>}

      {pendingOrder ? (
        <div className="rounded-2xl border border-indigo-200 bg-white p-6 shadow-sm space-y-4">
          <h2 className="text-lg font-semibold text-slate-900">
            Order Created: {pendingOrder.orderNumber}
          </h2>
          <p className="text-sm text-slate-600">
            Total Payable: <span className="font-bold text-slate-900">₹{Number(pendingOrder.totalAmount).toFixed(2)}</span> •
            Provider Order ID: <code className="rounded bg-slate-100 px-1.5 py-0.5">{pendingOrder.payment?.providerOrderId}</code>
          </p>
          <button
            disabled={loading}
            onClick={handleVerifyPayment}
            className="rounded-lg bg-emerald-600 px-6 py-2.5 text-sm font-semibold text-white hover:bg-emerald-700 disabled:opacity-50"
          >
            {loading ? 'Verifying payment...' : 'Pay & Verify (Dev Sandbox)'}
          </button>
        </div>
      ) : (
        <>
          <div className="rounded-2xl border border-slate-200 bg-white p-6 shadow-sm space-y-4">
            <h2 className="text-lg font-semibold text-slate-900">1. Shipping Address</h2>
            {addresses.map((addr) => (
              <label key={addr.id} className="flex cursor-pointer items-start gap-3 rounded-xl border border-slate-200 p-3 hover:bg-slate-50">
                <input
                  type="radio"
                  name="address"
                  checked={selectedAddressId === String(addr.id)}
                  onChange={() => setSelectedAddressId(String(addr.id))}
                  className="mt-1"
                />
                <span className="text-sm text-slate-700">
                  {addr.line1}{addr.line2 ? `, ${addr.line2}` : ''}, {addr.city}, {addr.state} {addr.postalCode}, {addr.country}
                </span>
              </label>
            ))}

            <form onSubmit={handleAddAddress} className="grid gap-3 border-t border-slate-100 pt-4 sm:grid-cols-2">
              <input required placeholder="Address line 1" value={newAddr.line1} onChange={(e) => setNewAddr({ ...newAddr, line1: e.target.value })} className="rounded-lg border border-slate-300 px-3 py-2 text-sm sm:col-span-2" />
              <input placeholder="Line 2 (optional)" value={newAddr.line2} onChange={(e) => setNewAddr({ ...newAddr, line2: e.target.value })} className="rounded-lg border border-slate-300 px-3 py-2 text-sm sm:col-span-2" />
              <input required placeholder="City" value={newAddr.city} onChange={(e) => setNewAddr({ ...newAddr, city: e.target.value })} className="rounded-lg border border-slate-300 px-3 py-2 text-sm" />
              <input required placeholder="State" value={newAddr.state} onChange={(e) => setNewAddr({ ...newAddr, state: e.target.value })} className="rounded-lg border border-slate-300 px-3 py-2 text-sm" />
              <input required placeholder="Postal Code" value={newAddr.postalCode} onChange={(e) => setNewAddr({ ...newAddr, postalCode: e.target.value })} className="rounded-lg border border-slate-300 px-3 py-2 text-sm" />
              <button className="rounded-lg border border-indigo-600 px-4 py-2 text-sm font-semibold text-indigo-600 hover:bg-indigo-50">
                + Add Address
              </button>
            </form>
          </div>

          <div className="rounded-2xl border border-slate-200 bg-white p-6 shadow-sm space-y-4">
            <h2 className="text-lg font-semibold text-slate-900">2. Payment Method</h2>
            <select
              value={paymentMethod}
              onChange={(e) => setPaymentMethod(e.target.value)}
              className="w-full rounded-lg border border-slate-300 px-3 py-2 text-sm"
            >
              <option value="RAZORPAY">Razorpay (Sandbox)</option>
              <option value="UPI">UPI</option>
              <option value="CARD">Card</option>
            </select>

            <button
              disabled={loading}
              onClick={handlePlaceOrder}
              className="w-full rounded-lg bg-indigo-600 py-2.5 text-sm font-semibold text-white hover:bg-indigo-700 disabled:opacity-50"
            >
              {loading ? 'Creating order...' : 'Place Order'}
            </button>
          </div>
        </>
      )}
    </div>
  );
}