import type { SortOption } from '../api/types';

export interface FilterState {
  q: string;
  language: string;
  format: string;
  price: string;
  sort: SortOption;
}

export const EMPTY_FILTERS: FilterState = { q: '', language: '', format: '', price: '', sort: 'relevance' };

export const PRICE_RANGES: { value: string; label: string; min?: number; max?: number }[] = [
  { value: '', label: 'All' },
  { value: 'u200', label: 'Under ₹200', max: 200 },
  { value: '200-400', label: '₹200 to ₹400', min: 200, max: 400 },
  { value: 'o400', label: 'Over ₹400', min: 400 },
];

export function hasActiveFilters(f: FilterState): boolean {
  return Boolean(f.q.trim() || f.language || f.format || f.price || f.sort !== 'relevance');
}
