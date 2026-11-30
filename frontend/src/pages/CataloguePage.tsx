import { useMemo, useState } from 'react';
import { useNavigate, useSearchParams } from 'react-router-dom';
import { Button } from '@carbon/react';
import { api } from '../api/endpoints';
import type { BookQuery, BookSummary, HomeSections, Order } from '../api/types';
import { BookCard } from '../components/BookCard';
import { CategorySidebar } from '../components/CategorySidebar';
import { ErrorNotice } from '../components/ErrorNotice';
import { FilterBar } from '../components/FilterBar';
import { EMPTY_FILTERS, PRICE_RANGES, hasActiveFilters, type FilterState } from '../utils/filters';
import { CardsSkeleton } from '../components/Loading';
import { useAuth } from '../context/AuthContext';
import { useCart } from '../context/CartContext';
import { useAsync } from '../hooks/useAsync';
import { useDebouncedValue } from '../hooks/useDebouncedValue';
import { errorMessage } from '../api/client';

const LANGUAGES = ['English', 'Hindi'];
const EMPTY_HOME: HomeSections = { recommendedForYou: [], bestsellersThisMonth: [], newLaunches: [] };

function Section({ title, books }: { title: string; books: BookSummary[] }) {
  if (books.length === 0) return null;
  const headingId = `sec-${title.toLowerCase().replace(/[^a-z0-9]+/g, '-')}`;
  return (
    <section className="bw-section" aria-labelledby={headingId}>
      <h2 id={headingId}>{title}</h2>
      <div className="bw-grid">
        {books.map((b) => (
          <BookCard key={b.id} book={b} />
        ))}
      </div>
    </section>
  );
}

function BuyItAgain({ orders }: { orders: Order[] }) {
  const navigate = useNavigate();
  const { replaceCart } = useCart();
  const [error, setError] = useState<string | null>(null);
  const last = orders.find((o) => o.status !== 'CANCELLED' && o.status !== 'PENDING_PAYMENT');
  if (!last) return null;

  const again = async () => {
    setError(null);
    try {
      replaceCart(await api.buyAgain(last.id));
      navigate('/cart');
    } catch (e) {
      setError(errorMessage(e));
    }
  };

  return (
    <section className="bw-section" aria-labelledby="sec-buy-again">
      <h2 id="sec-buy-again">Buy It Again</h2>
      <div className="bw-grid">
        {last.items.map((i) => (
          <BookCard key={i.book.id} book={i.book} />
        ))}
      </div>
      <div style={{ marginTop: '0.75rem' }}>
        <Button size="sm" kind="tertiary" onClick={again}>
          Buy It Again
        </Button>
      </div>
      <ErrorNotice error={error} />
    </section>
  );
}

export function CataloguePage() {
  const { isGuest } = useAuth();
  const [params] = useSearchParams();
  const [filters, setFilters] = useState<FilterState>({ ...EMPTY_FILTERS, q: params.get('q') ?? '' });
  const [category, setCategory] = useState('');
  const debouncedQ = useDebouncedValue(filters.q.trim(), 300);

  const categories = useAsync('categories', () => api.listCategories());
  const home = useAsync(`home:${isGuest}`, () => api.getHome());
  const orders = useAsync(`orders:${isGuest}`, async () => {
    if (isGuest) return [] as Order[];
    try {
      return await api.listOrders();
    } catch {
      return [] as Order[];
    }
  });

  const query = useMemo<BookQuery>(() => {
    const range = PRICE_RANGES.find((p) => p.value === filters.price);
    return {
      q: debouncedQ || undefined,
      category: category || undefined,
      language: filters.language || undefined,
      format: (filters.format || undefined) as BookQuery['format'],
      minPrice: range?.min,
      maxPrice: range?.max,
      sort: filters.sort,
    };
  }, [debouncedQ, category, filters.language, filters.format, filters.price, filters.sort]);

  const filtering = Boolean(category) || hasActiveFilters({ ...filters, q: debouncedQ });
  const results = useAsync(`search:${JSON.stringify(query)}`, () => api.searchBooks(query));

  const homeData = home.data ?? EMPTY_HOME;

  return (
    <div className="bw-catalogue">
      <CategorySidebar
        categories={categories.data ?? []}
        selected={category}
        onSelect={setCategory}
      />
      <div className="bw-catalogue__content">
        <FilterBar value={filters} languages={LANGUAGES} onChange={setFilters} />
        {filtering ? (
          <section aria-labelledby="results-heading" aria-live="polite">
            <h2 id="results-heading" className="bw-sr-only">
              Search results
            </h2>
            <ErrorNotice error={results.error} />
            {results.loading && !results.data ? (
              <CardsSkeleton />
            ) : results.data && results.data.content.length === 0 ? (
              <p>No books match your filters.</p>
            ) : (
              <div className="bw-grid">
                {results.data?.content.map((b) => (
                  <BookCard key={b.id} book={b} />
                ))}
              </div>
            )}
          </section>
        ) : (
          <>
            <ErrorNotice error={home.error} />
            {!isGuest && orders.data && <BuyItAgain orders={orders.data} />}
            {home.loading && !home.data ? (
              <CardsSkeleton count={6} />
            ) : (
              <>
                <Section title="Recommended for You" books={homeData.recommendedForYou} />
                <Section title="Bestsellers this Month" books={homeData.bestsellersThisMonth} />
                <Section title="New Launches" books={homeData.newLaunches} />
              </>
            )}
          </>
        )}
      </div>
    </div>
  );
}
