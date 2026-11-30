import { useCallback, useEffect, useState } from 'react';

interface Settled<T> {
  key: string;
  nonce: number;
  data?: T;
  error?: unknown;
}

export interface AsyncState<T> {
  data: T | undefined;
  error: unknown;
  loading: boolean;
  reload: () => void;
  setData: (data: T) => void;
}

/**
 * Loads data when `key` changes. `key` must encode every input of `load`.
 * While reloading with the same key the previous data stays visible.
 */
export function useAsync<T>(key: string, load: () => Promise<T>): AsyncState<T> {
  const [nonce, setNonce] = useState(0);
  const [state, setState] = useState<Settled<T> | null>(null);

  useEffect(() => {
    let cancelled = false;
    load().then(
      (data) => {
        if (!cancelled) setState({ key, nonce, data });
      },
      (error: unknown) => {
        if (!cancelled) setState({ key, nonce, error });
      },
    );
    return () => {
      cancelled = true;
    };
    // `load` is intentionally excluded: `key` describes its inputs.
    // eslint-disable-next-line react-hooks/exhaustive-deps
  }, [key, nonce]);

  const reload = useCallback(() => setNonce((n) => n + 1), []);
  const setData = useCallback(
    (data: T) => setState((s) => ({ key: s?.key ?? key, nonce: s?.nonce ?? 0, data })),
    [key],
  );

  const current = state !== null && state.key === key ? state : null;
  const reloading = current !== null && current.nonce !== nonce && current.error !== undefined;
  return {
    data: current?.data,
    error: current?.error,
    loading: current === null || reloading,
    reload,
    setData,
  };
}
