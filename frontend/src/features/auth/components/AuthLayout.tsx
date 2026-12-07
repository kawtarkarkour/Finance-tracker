import type { ReactNode } from 'react';
import ThemeToggle from '../../../components/ui/ThemeToggle';
import './auth.css';

interface AuthLayoutProps {
  eyebrow: string;
  title: string;
  description: string;
  children: ReactNode;
  footer: ReactNode;
}

export default function AuthLayout({
  eyebrow,
  title,
  description,
  children,
  footer,
}: AuthLayoutProps) {
  return (
    <main className="auth-page">
      <section className="auth-showcase" aria-label="Finance Tracker overview">
        <div className="showcase-theme">
          <ThemeToggle />
        </div>
        <div className="brand-lockup">
          <span className="brand-mark" aria-hidden="true">
            F
          </span>
          <span>Finance Tracker</span>
        </div>

        <div className="showcase-content">
          <p className="showcase-kicker">A clearer view of your money</p>
          <h2>Make every dirham count.</h2>
          <p className="showcase-copy">
            A calm place for balances, spending, and the plans ahead.
          </p>

          <svg className="ledger-motif" viewBox="0 0 420 160" role="img" aria-label="Abstract monthly balance chart">
            <defs>
              <linearGradient id="ledger-fill" x1="0" y1="0" x2="0" y2="1">
                <stop offset="0%" stopColor="#E9A23B" stopOpacity=".42" />
                <stop offset="100%" stopColor="#E9A23B" stopOpacity="0" />
              </linearGradient>
            </defs>
            <path d="M5 138 C70 126, 98 138, 148 102 C198 66, 226 82, 278 48 C330 14, 354 31, 415 8 L415 160 L5 160 Z" fill="url(#ledger-fill)" />
            <path d="M5 138 C70 126, 98 138, 148 102 C198 66, 226 82, 278 48 C330 14, 354 31, 415 8" fill="none" stroke="#F2C27A" strokeWidth="3" strokeLinecap="round" />
            <circle cx="278" cy="48" r="5" fill="#E9A23B" stroke="#FFF" strokeWidth="2" />
          </svg>
        </div>

        <p className="showcase-note">Private by design. Built for your next move.</p>
      </section>

      <section className="auth-panel">
        <div className="auth-panel-inner">
          <p className="auth-eyebrow">{eyebrow}</p>
          <h1>{title}</h1>
          <p className="auth-description">{description}</p>
          {children}
          {footer}
        </div>
      </section>
    </main>
  );
}