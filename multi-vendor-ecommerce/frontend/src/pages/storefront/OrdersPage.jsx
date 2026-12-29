import { useEffect, useState } from 'react';
import { orderApi } from '../../api/orderApi';
import { engagementApi } from '../../api/engagementApi';

const STATUS_BADGE = {
  CONFIRMED: 'bg-indigo-50 text-indigo-700',
  PROCESSING: 'bg-amber-50 text-amber-800',
  SHIPPED: 'bg-sky-50 text-sky-700',
  DELIVERED: 'bg-emerald-50 text-emerald-700',
  CANCELLED: 'bg-red-50 text-red-700',
  REFUNDED: 'bg-slate-100 text-slate-700',
};

export default function OrdersPage() {
  const [ordersPage, setOrdersPage] = useState({ content: [] });
  const [reviewDraft, setReviewDraft] = useState(null); // { orderItemId, productName, rating, comment }
  const [msg, setMsg] = useState('');
  const [error, setError] = useState('');

  const loadOrders = () => {
    orderApi.getMyOrders().then(setOrdersPage).catch((e) => setError(e.message));
  };

  useEffect(() => {
    loadOrders();
  }, []);

  const handleCancel = async (orderId) => {
    setError('');
    setMsg('');
    try {
      await orderApi.cancelOrder(orderId);
      setMsg('Order cancelled / refund initiated.');
      loadOrders();
    } catch (e) {
      setError(e.message);
    }
  };

  const handleSubmitReview = async (e) => {
    e.preventDefault();
    setError('');
    setMsg('');
    try {
      await engagementApi.submitReview({
        orderItemId: reviewDraft.orderItemId,
        rating: Number(reviewDraft.rating),
        comment: reviewDraft.comment,
      });
      setMsg(`Review submitted for ${reviewDraft.productName}!`);
      setReviewDraft(null);
    } catch (err) {
      setError(err.message);
    }
  };

  return (
    <div className="space-y-6">
      <h1 className="text-2xl font-bold text-slate-900">My Orders</h1>
      {msg && <div className="rounded-xl bg-emerald-50 p-3 text-sm text-emerald-700">{msg}</div>}
      {error && <div className="rounded-xl bg-red-50 p-3 text-sm text-red-700">{error}</div>}

      {reviewDraft && (
        <form onSubmit={handleSubmitReview} className="space-y-3 rounded-2xl border border-indigo-200 bg-white p-5 shadow-xs">
          <h3 className="font-semibold text-slate-900">Review: {reviewDraft.productName}</h3>
          <div className="flex items-center gap-3">
            <label className="text-sm font-medium">Rating:</label>
            <select
              value={reviewDraft.rating}
              onChange={(e) => setReviewDraft({ ...reviewDraft, rating: e.target.value })}
              className="rounded-xl border border-slate-300 px-3 py-1.5 text-sm"
            >
              {[5, 4, 3, 2, 1].map((n) => (
                <option key={n} value={n}>{n} Stars</option>
              ))}
            </select>
          </div>
          <textarea
            rows={3}
            placeholder="Share your experience..."
            value={reviewDraft.comment}
            onChange={(e) => setReviewDraft({ ...reviewDraft, comment: e.target.value })}
            className="w-full rounded-xl border border-slate-300 p-2.5 text-sm"
          />
          <div className="flex gap-2">
            <button className="rounded-xl bg-indigo-600 px-4 py-1.5 text-sm font-semibold text-white">Submit Review</button>
            <button type="button" onClick={() => setReviewDraft(null)} className="rounded-xl border border-slate-300 px-4 py-1.5 text-sm">Cancel</button>
          </div>
        </form>
      )}

      <div className="space-y-4">
        {ordersPage.content.length === 0 ? (
          <div className="rounded-2xl border border-dashed border-slate-300 bg-white p-10 text-center text-sm text-slate-500">
            You haven't placed any orders yet.
          </div>
        ) : (
          ordersPage.content.map((order) => (
            <div key={order.parentOrderId} className="space-y-4 rounded-2xl border border-slate-200 bg-white p-5 shadow-xs">
              <div className="flex flex-wrap items-center justify-between gap-3 border-b border-slate-100 pb-3">
                <div className="flex items-center gap-3">
                  <span className="font-bold text-slate-900">{order.orderNumber}</span>
                  <span className={`rounded-full px-2.5 py-0.5 text-xs font-semibold ${STATUS_BADGE[order.status] || 'bg-slate-100 text-slate-700'}`}>
                    {order.status}
                  </span>
                </div>
                <div className="flex items-center gap-4">
                  <span className="font-bold text-slate-900">₹{Number(order.totalAmount).toLocaleString('en-IN')}</span>
                  {['PENDING_PAYMENT', 'CONFIRMED', 'PROCESSING'].includes(order.status) && (
                    <button
                      onClick={() => handleCancel(order.parentOrderId)}
                      className="rounded-xl border border-red-200 px-3 py-1 text-xs font-semibold text-red-600 hover:bg-red-50"
                    >
                      Cancel Order
                    </button>
                  )}
                </div>
              </div>

              {order.vendorSuborders?.map((sub) => (
                <div key={sub.vendorOrderId} className="space-y-2 rounded-xl bg-slate-50 p-3.5">
                  <div className="flex justify-between text-xs font-semibold text-slate-600">
                    <span>Vendor #{sub.vendorId}</span>
                    <span className={`rounded-full px-2 py-0.5 ${STATUS_BADGE[sub.status] || 'bg-slate-200 text-slate-700'}`}>
                      {sub.status}
                    </span>
                  </div>
                  {sub.items.map((item) => (
                    <div key={item.id} className="flex items-center justify-between text-sm">
                      <span>{item.productName} × {item.quantity}</span>
                      <div className="flex items-center gap-3">
                        <span className="font-medium">₹{Number(item.lineTotal).toLocaleString('en-IN')}</span>
                        {sub.status === 'DELIVERED' && (
                          <button
                            onClick={() => setReviewDraft({ orderItemId: item.id, productName: item.productName, rating: 5, comment: '' })}
                            className="rounded-lg bg-amber-100 px-2.5 py-1 text-xs font-semibold text-amber-800 hover:bg-amber-200"
                          >
                            Write Review
                          </button>
                        )}
                      </div>
                    </div>
                  ))}
                </div>
              ))}
            </div>
          ))
        )}
      </div>
    </div>
  );
}
