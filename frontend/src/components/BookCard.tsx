import { Link } from 'react-router-dom';
import type { BookSummary } from '../api/types';
import { formatBookFormat, formatDeliveryDate, formatMoney } from '../utils/format';
import { BookCover } from './BookCover';

interface Props {
  book: BookSummary;
  /** Tag links filter the catalogue by tag text (search). */
  actions?: React.ReactNode;
}

export function BookCard({ book, actions }: Props) {
  const delivery = formatDeliveryDate(book.deliveryBy);
  return (
    <article className="bw-card" aria-label={book.title}>
      <Link className="bw-card__cover" to={`/books/${book.id}`} tabIndex={-1} aria-hidden="true">
        <BookCover url={book.coverUrl} title={book.title} />
      </Link>
      <div className="bw-card__body">
        <h3 className="bw-card__title">
          <Link to={`/books/${book.id}`}>{book.title}</Link>
        </h3>
        <p className="bw-card__author">
          by <Link to={`/?q=${encodeURIComponent(book.author.name)}`}>{book.author.name}</Link>
        </p>
        {book.shortDescription && <p>{book.shortDescription}</p>}
        <p className="bw-card__format">{formatBookFormat(book.format)}</p>
        {book.tags && book.tags.length > 0 && (
          <p>
            {book.tags.map((tag, i) => (
              <span key={tag.id}>
                {i > 0 && ', '}
                <Link to={`/?q=${encodeURIComponent(tag.name)}`}>{tag.name}</Link>
              </span>
            ))}
          </p>
        )}
        <p className="bw-card__price">{formatMoney(book.price)}</p>
        {delivery && (
          <p className="bw-card__delivery">
            Delivery by <strong>{delivery}</strong>
          </p>
        )}
        {actions && <div className="bw-card__actions">{actions}</div>}
      </div>
    </article>
  );
}
