import { Star, StarFilled } from '@carbon/icons-react';

export function StarRating({ value, label }: { value: number; label?: string }) {
  const rounded = Math.round(value);
  return (
    <span className="bw-stars" role="img" aria-label={label ?? `Rated ${value.toFixed(1)} out of 5`}>
      {[1, 2, 3, 4, 5].map((n) =>
        n <= rounded ? <StarFilled key={n} size={16} /> : <Star key={n} size={16} />,
      )}
    </span>
  );
}

/** Radio-style 1 to 5 star selector. */
export function StarSelector({
  value,
  onChange,
}: {
  value: number;
  onChange: (stars: number) => void;
}) {
  return (
    <div className="bw-star-input" role="radiogroup" aria-label="Your rating">
      {[1, 2, 3, 4, 5].map((n) => (
        <button
          key={n}
          type="button"
          role="radio"
          aria-checked={value === n}
          aria-label={`${n} star${n > 1 ? 's' : ''}`}
          className={n <= value ? 'is-filled' : undefined}
          onClick={() => onChange(n)}
        >
          {n <= value ? <StarFilled size={24} /> : <Star size={24} />}
        </button>
      ))}
    </div>
  );
}
