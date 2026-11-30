import { useState } from 'react';
import { Link } from 'react-router-dom';
import { Button } from '@carbon/react';
import { api } from '../api/endpoints';
import { errorMessage } from '../api/client';
import { ErrorNotice } from '../components/ErrorNotice';
import { PageSkeleton } from '../components/Loading';
import { useAuth } from '../context/AuthContext';
import { useAsync } from '../hooks/useAsync';

export function WritersPage() {
  const { isGuest, requireLogin } = useAuth();
  const writers = useAsync(`writers:${isGuest}`, async () => (isGuest ? [] : api.listWriters()));
  const [problem, setProblem] = useState<string | null>(null);

  if (isGuest) {
    return (
      <div className="bw-page">
        <h1>My Writers</h1>
        <p>Log in to follow your favourite writers.</p>
        <Button onClick={requireLogin}>Log in</Button>
      </div>
    );
  }
  if (writers.error) {
    return (
      <div className="bw-page">
        <ErrorNotice error={writers.error} />
      </div>
    );
  }
  if (!writers.data) return <PageSkeleton />;
  const list = writers.data;

  const unfollow = async (authorId: number) => {
    setProblem(null);
    try {
      await api.unfollowWriter(authorId);
      writers.setData(list.filter((w) => w.id !== authorId));
    } catch (e) {
      setProblem(errorMessage(e));
    }
  };

  return (
    <div className="bw-page">
      <h1>My Writers</h1>
      <ErrorNotice error={problem} />
      {list.length === 0 ? (
        <p>
          You are not following any writers yet. <Link to="/">Browse books</Link> and follow a writer from a book page.
        </p>
      ) : (
        list.map((w) => (
          <section className="bw-panel bw-writer" key={w.id} aria-label={w.name} style={{ marginBottom: '1rem' }}>
            {w.photoUrl ? (
              <img className="bw-writer__photo" src={w.photoUrl} alt={`Photo of ${w.name}`} />
            ) : (
              <div className="bw-writer__avatar" aria-hidden="true" />
            )}
            <div>
              <h2>{w.name}</h2>
              {w.bio && <p>{w.bio}</p>}
              <div style={{ marginTop: '0.75rem' }}>
                <Link to={`/?q=${encodeURIComponent(w.name)}`}>See books by {w.name}</Link>{' '}
                <Button size="sm" kind="ghost" onClick={() => void unfollow(w.id)}>
                  Unfollow
                </Button>
              </div>
            </div>
          </section>
        ))
      )}
    </div>
  );
}
