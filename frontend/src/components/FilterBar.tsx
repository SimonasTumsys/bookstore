import { Search, Select, SelectItem } from '@carbon/react';
import type { SortOption } from '../api/types';
import { PRICE_RANGES, type FilterState } from '../utils/filters';

interface Props {
  value: FilterState;
  languages: string[];
  onChange: (next: FilterState) => void;
}

export function FilterBar({ value, languages, onChange }: Props) {
  const set = <K extends keyof FilterState>(key: K, v: FilterState[K]) => onChange({ ...value, [key]: v });
  return (
    <div className="bw-filters" role="search">
      <Search
        id="filter-search"
        size="lg"
        labelText="Search you want to read here"
        placeholder="Search"
        value={value.q}
        onChange={(e) => set('q', e.target.value.slice(0, 100))}
        onClear={() => set('q', '')}
      />
      <Select
        id="filter-language"
        labelText="Language"
        value={value.language}
        onChange={(e) => set('language', e.target.value)}
      >
        <SelectItem value="" text="All" />
        {languages.map((l) => (
          <SelectItem key={l} value={l} text={l} />
        ))}
      </Select>
      <Select
        id="filter-format"
        labelText="Format (Paperback, ebook etc)"
        value={value.format}
        onChange={(e) => set('format', e.target.value)}
      >
        <SelectItem value="" text="All" />
        <SelectItem value="PAPERBACK" text="Paperback" />
        <SelectItem value="HARDCOVER" text="Hardcover" />
        <SelectItem value="EBOOK" text="eBook" />
      </Select>
      <Select
        id="filter-price"
        labelText="Price Range"
        value={value.price}
        onChange={(e) => set('price', e.target.value)}
      >
        {PRICE_RANGES.map((p) => (
          <SelectItem key={p.value} value={p.value} text={p.label} />
        ))}
      </Select>
      <Select
        id="filter-sort"
        labelText="Sort by"
        value={value.sort}
        onChange={(e) => set('sort', e.target.value as SortOption)}
      >
        <SelectItem value="relevance" text="Relevance" />
        <SelectItem value="price_asc" text="Price: low to high" />
        <SelectItem value="price_desc" text="Price: high to low" />
        <SelectItem value="newest" text="Newest" />
        <SelectItem value="rating" text="Rating" />
      </Select>
    </div>
  );
}
