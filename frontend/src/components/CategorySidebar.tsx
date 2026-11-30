import type { Category } from '../api/types';

interface Props {
  categories: Category[];
  selected: string;
  onSelect: (slug: string) => void;
}

export function CategorySidebar({ categories, selected, onSelect }: Props) {
  const items = [{ id: 0, name: 'All', slug: '' }, ...categories];
  return (
    <nav className="bw-sidebar" aria-label="Categories">
      <ul>
        {items.map((c) => (
          <li key={c.id}>
            <button type="button" aria-current={selected === c.slug} onClick={() => onSelect(c.slug)}>
              {c.name}
            </button>
          </li>
        ))}
      </ul>
    </nav>
  );
}
