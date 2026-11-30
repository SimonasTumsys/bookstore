import { useState } from 'react';
import { Link, useNavigate } from 'react-router-dom';
import { Button, TextInput } from '@carbon/react';
import { api } from '../api/endpoints';
import { errorMessage } from '../api/client';
import type { Order } from '../api/types';
import { BookCard } from '../components/BookCard';
import { ErrorNotice } from '../components/ErrorNotice';
import { PageSkeleton } from '../components/Loading';
import { useAuth } from '../context/AuthContext';
import { useCart } from '../context/CartContext';
import { useAsync } from '../hooks/useAsync';
import { formatDateTime, formatMoney, formatOrderStatus, formatTimeLeft } from '../utils/format';

function OrderCard({ order, onChanged }: { order: Order; onChanged: (order: Order) => void }) {
  const navigate = useNavigate();
  const { replaceCart } = useCart();
  const [busy, setBusy] = useState(false);
  const [problem, setProblem] = useState<string | null>(null);
  const [returning, setReturning] = useState(false);
  const [reason, setReason] = useState('');

  const run = async (action: () => Promise<void>) => {
    setProblem(null);
    setBusy(true);
    try {
      await action();
    } catch (e) {
      setProblem(errorMessage(e));
    } finally {
      setBusy(false);
    }
  };

  const timeLeft = order.cancelDeadline ? formatTimeLeft(order.cancelDeadline) : '';
  const canCancel = order.status === 'CONFIRMED' && Boolean(order.cancellable ?? timeLeft);
  const canReturn = order.status === 'DELIVERED';
  const canBuyAgain = order.status !== 'PENDING_PAYMENT';

  return (
    <article className="bw-order" aria-label={`Order ${order.id}`}>
      <div className="bw-order__head">
        <div>
          <h2>Order #{order.id}</h2>
          <p>
            Placed {formatDateTime(order.createdAt)} · <strong>{formatOrderStatus(order.status)}</strong>
          </p>
        </div>
        <strong>{formatMoney(order.totals.total)}</strong>
      </div>

      <div className="bw-order__items">
        {order.items.map((i) => (
          <BookCard key={i.book.id} book={i.book} actions={<span>Quantity: {i.quantity}</span>} />
        ))}
      </div>

      <div className="bw-order__actions">
        {order.status === 'PENDING_PAYMENT' && (
          <Button size="sm" onClick={() => navigate(`/orders/${order.id}/payment`)}>
            Complete payment
          </Button>
        )}
        {canCancel && (
          <Button
            size="sm"
            kind="danger--tertiary"
            disabled={busy}
            onClick={() => void run(async () => onChanged(await api.cancelOrder(order.id)))}
          >
            Cancel order
          </Button>
        )}
        {canCancel && timeLeft && <span>{timeLeft} to cancel</span>}
        {canReturn && !returning && (
          <Button size="sm" kind="tertiary" disabled={busy} onClick={() => setReturning(true)}>
            Return
          </Button>
        )}
        {canBuyAgain && (
          <Button
            size="sm"
            kind="secondary"
            disabled={busy}
            onClick={() =>
              void run(async () => {
                replaceCart(await api.buyAgain(order.id));
                navigate('/cart');
              })
            }
          >
            Buy It Again
          </Button>
        )}
      </div>

      {returning && (
        <form
          className="bw-order__actions"
          onSubmit={(e) => {
            e.preventDefault();
            const trimmed = reason.trim();
            if (!trimmed) {
              setProblem('Tell us why you are returning this order.');
              return;
            }
            void run(async () => {
              onChanged(await api.returnOrder(order.id, trimmed));
              setReturning(false);
              setReason('');
            });
          }}
        >
          <TextInput
            id={`return-reason-${order.id}`}
            labelText="Reason for return"
            maxLength={200}
            value={reason}
            onChange={(e) => setReason(e.target.value)}
          />
          <Button type="submit" size="sm" disabled={busy}>
            Request return
          </Button>
          <Button kind="ghost" size="sm" onClick={() => setReturning(false)}>
            Keep order
          </Button>
        </form>
      )}
      <ErrorNotice error={problem} />
    </article>
  );
}

export function OrdersPage() {
  const { isGuest, requireLogin } = useAuth();
  const orders = useAsync(`orders-page:${isGuest}`, async () => (isGuest ? ([] as Order[]) : api.listOrders()));

  if (isGuest) {
    return (
      <div className="bw-page">
        <h1>My Orders</h1>
        <p>Log in to see your orders.</p>
        <Button onClick={requireLogin}>Log in</Button>
      </div>
    );
  }
  if (orders.error) {
    return (
      <div className="bw-page">
        <ErrorNotice error={orders.error} />
      </div>
    );
  }
  if (!orders.data) return <PageSkeleton />;

  const replace = (updated: Order) =>
    orders.setData(orders.data!.map((o) => (o.id === updated.id ? updated : o)));

  return (
    <div className="bw-page">
      <h1>My Orders</h1>
      {orders.data.length === 0 ? (
        <p>
          You have not placed any orders yet. <Link to="/">Start shopping</Link>
        </p>
      ) : (
        orders.data.map((o) => <OrderCard key={o.id} order={o} onChanged={replace} />)
      )}
    </div>
  );
}
