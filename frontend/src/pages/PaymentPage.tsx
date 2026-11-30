import { useState } from 'react';
import { Link, useNavigate, useParams } from 'react-router-dom';
import { api } from '../api/endpoints';
import { errorMessage } from '../api/client';
import type { PaymentRequest } from '../api/types';
import { ErrorNotice } from '../components/ErrorNotice';
import { PageSkeleton } from '../components/Loading';
import { PaymentForm } from '../components/PaymentForm';
import { useCart } from '../context/CartContext';
import { useAsync } from '../hooks/useAsync';
import { formatMoney } from '../utils/format';

export function PaymentPage() {
  const { id = '' } = useParams();
  const navigate = useNavigate();
  const { refresh } = useCart();
  const order = useAsync(`order:${id}`, () => api.getOrder(id));
  const [busy, setBusy] = useState(false);
  const [problem, setProblem] = useState<string | null>(null);

  if (order.error) {
    return (
      <div className="bw-page">
        <ErrorNotice error={order.error} title="Order not available" />
        <Link to="/orders">My Orders</Link>
      </div>
    );
  }
  if (!order.data) return <PageSkeleton />;

  if (order.data.status !== 'PENDING_PAYMENT') {
    return (
      <div className="bw-page">
        <p>This order has already been paid or closed.</p>
        <Link to="/orders">My Orders</Link>
      </div>
    );
  }

  const submit = async (request: PaymentRequest) => {
    setProblem(null);
    setBusy(true);
    try {
      const payment = await api.payOrder(id, request);
      if (payment.status !== 'SUCCESS') {
        // A declined payment is returned as HTTP 201 with status FAILED: stay on this page.
        setProblem('Your payment was declined. Please check the details or try another method.');
        return;
      }
      await refresh();
      navigate(`/orders/${id}/confirmation`);
    } catch (e) {
      setProblem(errorMessage(e));
    } finally {
      setBusy(false);
    }
  };

  return (
    <div className="bw-bg">
      <section className="bw-pay" aria-labelledby="pay-heading">
        <div className="bw-pay__head">
          <h1 id="pay-heading">Payment</h1>
          <strong>{formatMoney(order.data.totals.total)}</strong>
        </div>
        <PaymentForm busy={busy} onSubmit={submit} />
        <div style={{ padding: '0 1rem 1rem' }}>
          <ErrorNotice error={problem} title="Payment failed" />
        </div>
      </section>
    </div>
  );
}
