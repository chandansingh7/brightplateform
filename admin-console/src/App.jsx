import { useEffect, useState } from 'react';

const links = [
  { href: '/portal', label: 'Thymeleaf portal' },
  { href: '/health', label: 'Health check' },
  { href: '/.well-known/openid-configuration', label: 'OIDC discovery' },
  { href: '/scim/v2/ServiceProviderConfig', label: 'SCIM config (when enabled)' },
];

export default function App() {
  const [health, setHealth] = useState(null);
  const [error, setError] = useState(null);

  useEffect(() => {
    fetch('/health')
      .then((response) => response.json())
      .then(setHealth)
      .catch((err) => setError(err.message));
  }, []);

  return (
    <div className="layout">
      <aside className="sidebar">
        <h1>BrightPlateform</h1>
        <p className="subtitle">React admin console (Phase 10 preview)</p>
        <nav>
          {links.map((link) => (
            <a key={link.href} href={link.href}>
              {link.label}
            </a>
          ))}
        </nav>
      </aside>
      <main className="main">
        <section className="card">
          <h2>Platform status</h2>
          {error && <p className="error">Could not reach BrightGate: {error}</p>}
          {health && (
            <ul>
              <li>
                <strong>Service:</strong> {health.service}
              </li>
              <li>
                <strong>Status:</strong> {health.status}
              </li>
            </ul>
          )}
        </section>
        <section className="card">
          <h2>Next steps</h2>
          <p>
            This shell replaces the Thymeleaf portal over time. Build with{' '}
            <code>cd admin-console && npm install && npm run build</code>, then reload{' '}
            <code>/admin</code>.
          </p>
          <p>
            Development: <code>npm run dev</code> on port 5173 with API proxy to BrightGate.
          </p>
        </section>
      </main>
    </div>
  );
}
