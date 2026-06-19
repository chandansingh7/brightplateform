import { FormEvent, useState } from 'react';

export type LoginBranding = {
  pageTitle?: string;
  logoUrl?: string;
  primaryColor?: string;
  backgroundColor?: string;
};

export type LoginFormProps = {
  branding?: LoginBranding;
  forgotPasswordUrl?: string;
  onPasswordSubmit: (email: string, password: string) => Promise<void>;
  onPasskeySubmit?: (email: string) => Promise<void>;
  onEmailBlur?: (email: string) => Promise<{ name?: string; loginPath?: string } | null>;
};

export function LoginForm({
  branding,
  forgotPasswordUrl = '/login/forgot',
  onPasswordSubmit,
  onPasskeySubmit,
  onEmailBlur
}: LoginFormProps) {
  const [email, setEmail] = useState('');
  const [password, setPassword] = useState('');
  const [error, setError] = useState<string | null>(null);
  const [idpHint, setIdpHint] = useState<{ name: string; loginPath: string } | null>(null);
  const [busy, setBusy] = useState(false);

  const primary = branding?.primaryColor ?? '#1f4fff';
  const background = branding?.backgroundColor ?? '#f5f7fb';

  async function handleSubmit(event: FormEvent) {
    event.preventDefault();
    setBusy(true);
    setError(null);
    try {
      await onPasswordSubmit(email.trim(), password);
    } catch (submitError) {
      setError(submitError instanceof Error ? submitError.message : 'Sign-in failed.');
    } finally {
      setBusy(false);
    }
  }

  async function handleEmailBlur() {
    if (!onEmailBlur || !email.includes('@')) {
      setIdpHint(null);
      return;
    }
    const hint = await onEmailBlur(email.trim());
    if (hint?.name && hint.loginPath) {
      setIdpHint({ name: hint.name, loginPath: hint.loginPath });
      return;
    }
    setIdpHint(null);
  }

  return (
    <main
      style={{
        maxWidth: 420,
        margin: '8vh auto',
        background: '#fff',
        padding: '2rem',
        borderRadius: 12,
        boxShadow: '0 8px 24px rgba(0,0,0,.08)'
      }}
    >
      {branding?.logoUrl ? (
        <img src={branding.logoUrl} alt="Logo" style={{ maxHeight: 48, marginBottom: '1rem' }} />
      ) : null}
      <h1 style={{ marginTop: 0 }}>{branding?.pageTitle ?? 'Sign in'}</h1>
      {error ? <p style={{ color: '#9b1c1c' }}>{error}</p> : null}
      {idpHint ? (
        <p style={{ background: '#eef2ff', padding: '.75rem', borderRadius: 8 }}>
          Sign in with <a href={idpHint.loginPath}>{idpHint.name}</a>
        </p>
      ) : null}
      <form onSubmit={handleSubmit}>
        <label htmlFor="email">Email</label>
        <input
          id="email"
          type="text"
          autoComplete="username"
          required
          value={email}
          onChange={(event) => setEmail(event.target.value)}
          onBlur={() => void handleEmailBlur()}
          style={{ width: '100%', marginBottom: '1rem' }}
        />
        <label htmlFor="password">Password</label>
        <input
          id="password"
          type="password"
          autoComplete="current-password"
          required
          value={password}
          onChange={(event) => setPassword(event.target.value)}
          style={{ width: '100%', marginBottom: '1rem' }}
        />
        <button
          type="submit"
          disabled={busy}
          style={{
            width: '100%',
            padding: '.75rem',
            border: 0,
            borderRadius: 8,
            background: primary,
            color: '#fff',
            fontWeight: 600,
            marginBottom: '.75rem'
          }}
        >
          Continue with password
        </button>
        {onPasskeySubmit ? (
          <button
            type="button"
            disabled={busy}
            onClick={() => void onPasskeySubmit(email.trim())}
            style={{
              width: '100%',
              padding: '.75rem',
              border: 0,
              borderRadius: 8,
              background: `color-mix(in srgb, ${primary} 12%, white)`,
              color: primary,
              fontWeight: 600
            }}
          >
            Continue with passkey
          </button>
        ) : null}
      </form>
      <p style={{ marginTop: '1rem' }}>
        <a href={forgotPasswordUrl} style={{ color: primary }}>
          Forgot password?
        </a>
      </p>
      <style>{`:root { --login-bg: ${background}; } body { background: var(--login-bg); }`}</style>
    </main>
  );
}
