import { useState } from 'react';
import { Link } from 'react-router-dom';
import { Button } from '@carbon/react';
import { api } from '../api/endpoints';
import { errorMessage } from '../api/client';
import { BookCard } from '../components/BookCard';
import { ErrorNotice } from '../components/ErrorNotice';
import { PageSkeleton } from '../components/Loading';
import { useAuth } from '../context/AuthContext';
import { useCart } from '../context/CartContext';
import { useAsync } from '../hooks/useAsync';

export function WishlistPage() {
  const { isGuest, requireLogin } = useAuth();
  const { addItem } = useCart();
  const wishlist = useAsync(`wishlist:${isGuest}`, async () => (isGuest ? [] : api.listWishlist()));
  const [problem, setProblem] = useState<string | null>(null);

  if (isGuest) {
    return (
      <div className="bw-page">
        <h1>My Wishlist</h1>
        <p>Log in to save books to your wishlist.</p>
        <Button onClick={requireLogin}>Log in</Button>
      </div>
    );
  }
  if (wishlist.error) {
    return (
      <div className="bw-page">
        <ErrorNotice error={wishlist.error} />
      </div>
    );
  }
  if (!wishlist.data) return <PageSkeleton />;
  const books = wishlist.data;

  const remove = async (bookId: number) => {
    setProblem(null);
    try {
      await api.removeFromWishlist(bookId);
      wishlist.setData(books.filter((b) => b.id !== bookId));
    } catch (e) {
      setProblem(errorMessage(e));
    }
  };

  const addToCart = async (bookId: number) => {
    setProblem(null);
    try {
      await addItem(bookId, 1);
    } catch (e) {
      setProblem(errorMessage(e));
    }
  };

  return (
    <div className="bw-page">
      <h1>My Wishlist</h1>
      <ErrorNotice error={problem} />
      {books.length === 0 ? (
        <p>
          Your wishlist is empty. <Link to="/">Find something to read</Link>
        </p>
      ) : (
        <div className="bw-grid">
          {books.map((b) => (
            <BookCard
              key={b.id}
              book={b}
              actions={
                <div className="bw-order__actions">
                  <Button size="sm" onClick={() => void addToCart(b.id)}>
                    Add to Cart
                  </Button>
                  <Button size="sm" kind="ghost" onClick={() => void remove(b.id)}>
                    Remove
                  </Button>
                </div>
              }
            />
          ))}
        </div>
      )}
    </div>
  );
}
