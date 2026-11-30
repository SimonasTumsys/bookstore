import { Link, Navigate, useParams } from 'react-router-dom';
import { Button } from '@carbon/react';
import { Book, CheckmarkFilled } from '@carbon/icons-react';
import { api } from '../api/endpoints';
import { BookCard } from '../components/BookCard';
import { ErrorNotice } from '../components/ErrorNotice';
import { PageSkeleton } from '../components/Loading';
import { useAsync } from '../hooks/useAsync';

export function ConfirmationPage() {
  const { id = '' } = useParams();
  const order = useAsync(`order:${id}`, () => api.getOrder(id));

  if (order.error) {
    return (
      <div className="bw-page">
        <ErrorNotice error={order.error} title="Order not available" />
      </div>
    );
  }
  if (!order.data) return <PageSkeleton />;
  // Never show "successful" for an order that has not been paid.
  if (order.data.status === 'PENDING_PAYMENT') return <Navigate to={`/orders/${id}/payment`} replace />;

  return (
    <div className="bw-bg">
      <section className="bw-confirm" aria-labelledby="confirm-heading">
        <CheckmarkFilled className="bw-confirm__check" size={48} aria-hidden="true" />
        <h1 id="confirm-heading">
          Your purchase of the following reads is successful
        </h1>
        <div className="bw-confirm__books">
          {order.data.items.map((i) => (
            <BookCard key={i.book.id} book={i.book} />
          ))}
        </div>
        <Button as={Link} to="/" renderIcon={Book}>
          Continue your Shopping
        </Button>
      </section>
    </div>
  );
}
