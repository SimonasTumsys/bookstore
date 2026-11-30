import { useState } from 'react';
import { Button, TextArea } from '@carbon/react';
import { ArrowRight } from '@carbon/icons-react';
import { errorMessage } from '../api/client';
import type { ReviewInput } from '../api/types';
import { ErrorNotice } from './ErrorNotice';
import { StarSelector } from './StarRating';

export const REVIEW_MAX = 100;

interface Props {
  onSubmit: (input: ReviewInput) => Promise<void>;
}

export function ReviewForm({ onSubmit }: Props) {
  const [text, setText] = useState('');
  const [stars, setStars] = useState(0);
  const [problem, setProblem] = useState<string | null>(null);
  const [busy, setBusy] = useState(false);

  const submit = async (e: React.FormEvent) => {
    e.preventDefault();
    const trimmed = text.trim();
    if (!trimmed) return setProblem('Write a short review first.');
    if (stars < 1) return setProblem('Choose a star rating.');
    setProblem(null);
    setBusy(true);
    try {
      await onSubmit({ text: trimmed, stars });
      setText('');
      setStars(0);
    } catch (err) {
      setProblem(errorMessage(err));
    } finally {
      setBusy(false);
    }
  };

  return (
    <form onSubmit={submit} noValidate aria-label="Leave your review">
      <TextArea
        id="review-text"
        labelText="Leave Your Review"
        placeholder="Share what you thought of this book"
        maxLength={REVIEW_MAX}
        rows={5}
        enableCounter
        counterMode="character"
        value={text}
        onChange={(e) => setText(e.target.value.slice(0, REVIEW_MAX))}
      />
      <p className="bw-sr-only" aria-live="polite">
        {text.length} of {REVIEW_MAX} characters
      </p>
      <div className="bw-reviews__submit">
        <StarSelector value={stars} onChange={setStars} />
        <Button type="submit" renderIcon={ArrowRight} disabled={busy}>
          Submit
        </Button>
      </div>
      <ErrorNotice error={problem} title="Review" />
    </form>
  );
}
