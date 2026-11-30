import { useState } from 'react';
import { Link, useParams } from 'react-router-dom';
import { Button } from '@carbon/react';
import { AddFilled, Bookmark, BookmarkFilled, ShoppingCart } from '@carbon/icons-react';
import { api } from '../api/endpoints';
import { errorMessage } from '../api/client';
import type { Review, ReviewInput } from '../api/types';
import { BookCard } from '../components/BookCard';
import { BookCover } from '../components/BookCover';
import { ErrorNotice } from '../components/ErrorNotice';
import { CardsSkeleton, PageSkeleton } from '../components/Loading';
import { ReviewForm } from '../components/ReviewForm';
import { StarRating } from '../components/StarRating';
import { useAuth } from '../context/AuthContext';
import { useCart } from '../context/CartContext';
import { useAsync } from '../hooks/useAsync';
import { formatBookFormat, formatDeliveryDate, formatMoney } from '../utils/format';

export function BookDetailPage() {
  const { id = '' } = useParams();
  const { isGuest, requireLogin } = useAuth();
  const { addItem } = useCart();
  const book = useAsync(`book:${id}:${isGuest}`, () => api.getBook(id));
  const related = useAsync(`related:${id}`, () => api.getRelated(id));
  const reviews = useAsync(`reviews:${id}`, () => api.listReviews(id));
  const [actionError, setActionError] = useState<string | null>(null);
  const [wishlistOverride, setWishlistOverride] = useState<{ id: string; value: boolean } | null>(null);
  const [added, setAdded] = useState(false);

  if (book.error) {
    return (
      <div className="bw-page">
        <ErrorNotice error={book.error} title="Book not available" />
        <Link to="/">Back to the catalogue</Link>
      </div>
    );
  }
  if (!book.data) return <PageSkeleton />;

  const b = book.data;
  const inWishlist = wishlistOverride?.id === id ? wishlistOverride.value : Boolean(b.inWishlist);
  const delivery = formatDeliveryDate(b.deliveryBy);
  const category = b.categories?.[0];

  const onAddToCart = async () => {
    setActionError(null);
    try {
      await addItem(b.id, 1);
      if (!isGuest) setAdded(true);
    } catch (e) {
      setActionError(errorMessage(e));
    }
  };

  const onToggleWishlist = async () => {
    if (isGuest) {
      requireLogin();
      return;
    }
    setActionError(null);
    try {
      if (inWishlist) await api.removeFromWishlist(b.id);
      else await api.addToWishlist(b.id);
      setWishlistOverride({ id, value: !inWishlist });
    } catch (e) {
      setActionError(errorMessage(e));
    }
  };

  const onSubmitReview = async (input: ReviewInput) => {
    if (isGuest) {
      requireLogin();
      return;
    }
    const created: Review = await api.createReview(b.id, input);
    reviews.setData([created, ...(reviews.data ?? [])]);
  };

  return (
    <div className="bw-detail">
      <div>
        <nav className="bw-breadcrumb" aria-label="Breadcrumb">
          <ol>
            <li>
              <Link to="/">Home</Link>
            </li>
            {category && (
              <li>
                <Link to={`/?q=${encodeURIComponent(category.name)}`}>{category.name}</Link>
              </li>
            )}
            <li aria-current="page">{b.title}</li>
          </ol>
        </nav>

        <section className="bw-product" aria-label="Book details">
          <BookCover url={b.coverUrl} title={b.title} eager />
          {b.backCoverUrl ? (
            <img className="bw-cover" src={b.backCoverUrl} alt={`Back cover of ${b.title}`} />
          ) : (
            <div />
          )}
          <div className="bw-product__info">
            <h1>{b.title}</h1>
            <p>
              by <Link to={`/?q=${encodeURIComponent(b.author.name)}`}>{b.author.name}</Link>
            </p>
            {b.shortDescription && <p>{b.shortDescription}</p>}
            {b.publisher && (
              <p>
                Published by: <Link to={`/?q=${encodeURIComponent(b.publisher.name)}`}>{b.publisher.name}</Link>
              </p>
            )}
            <p>{formatBookFormat(b.format)}</p>
            {b.categories && b.categories.length > 0 && (
              <p>
                {b.categories.map((c, i) => (
                  <span key={c.id}>
                    {i > 0 && ', '}
                    <Link to={`/?q=${encodeURIComponent(c.name)}`}>{c.name}</Link>
                  </span>
                ))}
              </p>
            )}
            <p className="bw-product__price">{formatMoney(b.price)}</p>
            {delivery && (
              <p>
                Delivery by <strong>{delivery}</strong>
              </p>
            )}
            <div className="bw-product__buttons">
              <Button renderIcon={ShoppingCart} onClick={onAddToCart}>
                Add to Cart
              </Button>
              <Button
                kind="secondary"
                renderIcon={inWishlist ? BookmarkFilled : Bookmark}
                onClick={onToggleWishlist}
                aria-pressed={inWishlist}
              >
                {inWishlist ? 'In Wishlist' : 'Add to Wishlist'}
              </Button>
            </div>
            {added && (
              <p role="status">
                Added to your cart. <Link to="/cart">View cart</Link>
              </p>
            )}
            <ErrorNotice error={actionError} />
            <dl className="bw-product__facts">
              {b.language && (
                <div>
                  <dt>Language</dt>
                  <dd>{b.language}</dd>
                </div>
              )}
              <div>
                <dt>Rating</dt>
                <dd>{b.rating ? <StarRating value={b.rating} /> : 'Not rated yet'}</dd>
              </div>
              <div>
                <dt>Sells</dt>
                <dd>
                  <strong>{b.copiesSold ?? 0} copies sold</strong>
                </dd>
              </div>
            </dl>
          </div>
        </section>

        <section className="bw-section" aria-labelledby="writer-heading">
          <h2 id="writer-heading">About the writer</h2>
          <WriterBlock authorId={b.author.id} fallback={b.author} />
        </section>

        <section className="bw-section" aria-labelledby="reviews-heading">
          <h2 id="reviews-heading">Reviews</h2>
          <div className="bw-reviews">
            <ReviewForm onSubmit={onSubmitReview} />
            <div>
              <ErrorNotice error={reviews.error} />
              {reviews.data && reviews.data.length === 0 && <p>No reviews yet. Be the first to share one.</p>}
              {reviews.data?.map((r) => (
                <article className="bw-review" key={r.id}>
                  <h3>{r.reviewerName}</h3>
                  <p>{r.text}</p>
                  <StarRating value={r.stars} label={`${r.stars} out of 5 stars`} />
                </article>
              ))}
            </div>
          </div>
        </section>
      </div>

      <aside className="bw-detail__related" aria-labelledby="related-heading">
        <h2 id="related-heading">Related Reads</h2>
        <ErrorNotice error={related.error} />
        {!related.data && !related.error && <CardsSkeleton count={2} />}
        {related.data?.map((r) => <BookCard key={r.id} book={r} />)}
      </aside>
    </div>
  );
}

function WriterBlock({ authorId, fallback }: { authorId: number; fallback: { name: string; bio?: string; photoUrl?: string; following?: boolean } }) {
  const { isGuest, requireLogin } = useAuth();
  const [override, setOverride] = useState<boolean | null>(null);
  const [error, setError] = useState<string | null>(null);
  const following = override ?? Boolean(fallback.following);

  const toggle = async () => {
    if (isGuest) {
      requireLogin();
      return;
    }
    setError(null);
    try {
      if (following) await api.unfollowWriter(authorId);
      else await api.followWriter(authorId);
      setOverride(!following);
    } catch (e) {
      setError(errorMessage(e));
    }
  };

  return (
    <div className="bw-writer">
      {fallback.photoUrl ? (
        <img className="bw-writer__photo" src={fallback.photoUrl} alt={`Photo of ${fallback.name}`} />
      ) : (
        <div className="bw-writer__avatar" aria-hidden="true" />
      )}
      <div>
        <h3>{fallback.name}</h3>
        {fallback.bio && <p>{fallback.bio}</p>}
        <div style={{ marginTop: '0.75rem' }}>
          <Button size="sm" kind={following ? 'tertiary' : 'secondary'} renderIcon={AddFilled} onClick={toggle} aria-pressed={following}>
            {following ? 'Following' : 'Follow writer'}
          </Button>
        </div>
        <ErrorNotice error={error} />
      </div>
    </div>
  );
}
