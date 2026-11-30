import { useState } from 'react';
import { useLocation, useNavigate } from 'react-router-dom';
import { Button, PasswordInput, TextInput } from '@carbon/react';
import { errorMessage } from '../api/client';
import { ErrorNotice } from '../components/ErrorNotice';
import { useAuth } from '../context/AuthContext';

function returnPath(state: unknown): string {
  const from = (state as { from?: unknown } | null)?.from;
  // Only same-origin paths: never follow an absolute or protocol-relative URL.
  return typeof from === 'string' && from.startsWith('/') && !from.startsWith('//') ? from : '/';
}

export function LoginPage() {
  const { login, continueAsGuest } = useAuth();
  const navigate = useNavigate();
  const location = useLocation();
  const [email, setEmail] = useState('');
  const [password, setPassword] = useState('');
  const [problem, setProblem] = useState<string | null>(null);
  const [busy, setBusy] = useState(false);

  const submit = async (e: React.FormEvent) => {
    e.preventDefault();
    if (!email.trim() || !password) {
      setProblem('Enter your e-mail and password.');
      return;
    }
    setProblem(null);
    setBusy(true);
    try {
      await login(email.trim(), password);
      navigate(returnPath(location.state), { replace: true });
    } catch (err) {
      setProblem(errorMessage(err));
      setPassword('');
    } finally {
      setBusy(false);
    }
  };

  const guest = async () => {
    setBusy(true);
    try {
      await continueAsGuest();
      navigate('/', { replace: true });
    } catch (err) {
      setProblem(errorMessage(err));
    } finally {
      setBusy(false);
    }
  };

  return (
    <div className="bw-login">
      <h1>Log in to Book Worm</h1>
      <form onSubmit={submit} noValidate>
        <TextInput
          id="login-email"
          type="email"
          labelText="e-mail"
          autoComplete="username"
          maxLength={120}
          value={email}
          onChange={(e) => setEmail(e.target.value)}
        />
        <PasswordInput
          id="login-password"
          labelText="Password"
          autoComplete="current-password"
          maxLength={128}
          value={password}
          onChange={(e) => setPassword(e.target.value)}
        />
        <ErrorNotice error={problem} title="Login failed" />
        <Button type="submit" disabled={busy}>
          Log in
        </Button>
        <Button kind="ghost" onClick={() => void guest()} disabled={busy}>
          Continue as guest
        </Button>
        <p className="bw-login__hint">Guests can browse books but cannot buy, review or save items.</p>
      </form>
    </div>
  );
}
