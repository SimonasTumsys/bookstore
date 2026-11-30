import { InlineNotification } from '@carbon/react';
import { errorMessage } from '../api/client';

/** Carbon inline error. Shows only the API `message` (or a generic one). */
export function ErrorNotice({ error, title = 'Error' }: { error: unknown; title?: string }) {
  if (error === undefined || error === null || error === '') return null;
  const subtitle = typeof error === 'string' ? error : errorMessage(error);
  return (
    <div aria-live="polite">
      <InlineNotification
        kind="error"
        lowContrast
        hideCloseButton
        title={title}
        subtitle={subtitle}
      />
    </div>
  );
}
