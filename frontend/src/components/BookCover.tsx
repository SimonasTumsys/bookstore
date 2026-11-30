import { Book } from '@carbon/icons-react';

export function BookCover({ url, title, eager }: { url?: string; title: string; eager?: boolean }) {
  if (!url) {
    return (
      <div className="bw-cover bw-cover--empty" role="img" aria-label={`No cover for ${title}`}>
        <Book size={32} />
      </div>
    );
  }
  return <img className="bw-cover" src={url} alt={`Cover of ${title}`} loading={eager ? 'eager' : 'lazy'} />;
}
