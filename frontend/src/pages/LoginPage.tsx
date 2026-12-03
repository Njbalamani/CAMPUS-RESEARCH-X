import { useState } from "react";
import type { FormEvent } from "react";
import { Navigate, useLocation, useNavigate } from "react-router-dom";
import { useAuth } from "../context/AuthContext";
import { getErrorMessage } from "../services/api";
import { FormField } from "../components/FormField";
import { Icon } from "../components/Icon";
import { PageLoader } from "../components/States";

const DEMO_EMAIL = "admin@campusresearchx.edu";
const DEMO_PASSWORD = "Admin@123";

interface LoginLocationState {
  from?: string;
}

export default function LoginPage() {
  const { user, loading, login } = useAuth();
  const navigate = useNavigate();
  const location = useLocation();
  const state = location.state as LoginLocationState | null;
  const from = state?.from ?? "/dashboard";
  const [email, setEmail] = useState("");
  const [password, setPassword] = useState("");
  const [error, setError] = useState<string | null>(null);
  const [submitting, setSubmitting] = useState(false);

  if (loading) {
    return (
      <div className="auth-loading">
        <PageLoader label="Checking your session" />
      </div>
    );
  }

  if (user) {
    return <Navigate to={from} replace />;
  }

  const handleSubmit = async (event: FormEvent<HTMLFormElement>) => {
    event.preventDefault();
    setSubmitting(true);
    setError(null);
    try {
      await login(email.trim(), password);
      navigate(from, { replace: true });
    } catch (requestError: unknown) {
      setError(getErrorMessage(requestError));
    } finally {
      setSubmitting(false);
    }
  };

  return (
    <div className="login-page">
      <section className="login-aside">
        <div className="login-brand">
          <span className="brand-mark brand-mark-large" aria-hidden="true">
            CR
          </span>
          <div>
            <strong>CampusResearchX</strong>
            <span>Research management platform</span>
          </div>
        </div>
        <div className="login-aside-content">
          <span className="login-eyebrow">One connected research office</span>
          <h1>Run research funding, delivery, and impact from a single workspace.</h1>
          <p>
            Coordinate researchers, projects, grants, budgets, publications, patents, and institutional
            documentation with clear workflows and real-time insight.
          </p>
          <ul className="login-feature-list">
            <li>
              <span>
                <Icon name="folder" size={18} />
              </span>
              Portfolio-wide project and milestone tracking
            </li>
            <li>
              <span>
                <Icon name="wallet" size={18} />
              </span>
              Grant applications and controlled budget workflows
            </li>
            <li>
              <span>
                <Icon name="book" size={18} />
              </span>
              Publication, patent, and innovation visibility
            </li>
          </ul>
        </div>
        <p className="login-aside-footer">Secure institutional access · CampusResearchX</p>
      </section>
      <section className="login-main">
        <div className="login-card">
          <div className="login-card-header">
            <span className="login-lock">
              <Icon name="shield" size={20} />
            </span>
            <div>
              <h2>Welcome back</h2>
              <p>Sign in with your campus research account.</p>
            </div>
          </div>
          {error ? (
            <div className="form-alert" role="alert">
              <Icon name="warning" size={17} />
              <span>{error}</span>
            </div>
          ) : null}
          <form className="login-form" onSubmit={handleSubmit}>
            <FormField
              label="Email address"
              name="email"
              type="email"
              value={email}
              onChange={(value) => setEmail(String(value))}
              placeholder="you@campus.edu"
              required
              autoComplete="email"
            />
            <FormField
              label="Password"
              name="password"
              type="password"
              value={password}
              onChange={(value) => setPassword(String(value))}
              placeholder="Enter your password"
              required
              autoComplete="current-password"
            />
            <button type="submit" className="button button-primary button-block" disabled={submitting}>
              {submitting ? <span className="button-spinner" aria-hidden="true" /> : null}
              {submitting ? "Signing in" : "Sign in"}
            </button>
          </form>
          <div className="demo-credentials">
            <div className="demo-credentials-header">
              <span className="demo-pill">Demo</span>
              <strong>Demo credentials</strong>
            </div>
            <p>
              <span>Email</span>
              <code>{DEMO_EMAIL}</code>
            </p>
            <p>
              <span>Password</span>
              <code>{DEMO_PASSWORD}</code>
            </p>
            <button
              type="button"
              className="button button-secondary button-small"
              onClick={() => {
                setEmail(DEMO_EMAIL);
                setPassword(DEMO_PASSWORD);
                setError(null);
              }}
            >
              Use demo credentials
            </button>
          </div>
        </div>
      </section>
    </div>
  );
}
