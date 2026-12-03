import { useCallback, useEffect, useState } from "react";
import type { FormEvent } from "react";
import { Badge } from "../components/Badge";
import { FormField } from "../components/FormField";
import { Icon } from "../components/Icon";
import { PageHeader } from "../components/PageHeader";
import { InlineError } from "../components/States";
import { useAuth } from "../context/AuthContext";
import { useToast } from "../context/ToastContext";
import { API_BASE_URL, api, getErrorMessage } from "../services/api";
import { primaryRoleLabel, roleLabel } from "../utils/data";
import { formatDateTime, initials } from "../utils/format";

export default function ProfilePage() {
  const { user, refreshUser } = useAuth();
  const toast = useToast();
  const [loading, setLoading] = useState(true);
  const [error, setError] = useState<string | null>(null);
  const [fullName, setFullName] = useState(user?.fullName ?? "");
  const [displaySubmitting, setDisplaySubmitting] = useState(false);
  const [displayError, setDisplayError] = useState<string | null>(null);
  const [currentPassword, setCurrentPassword] = useState("");
  const [newPassword, setNewPassword] = useState("");
  const [confirmPassword, setConfirmPassword] = useState("");
  const [passwordSubmitting, setPasswordSubmitting] = useState(false);
  const [passwordError, setPasswordError] = useState<string | null>(null);

  const load = useCallback(async () => {
    setLoading(true);
    setError(null);
    try {
      await refreshUser();
    } catch (requestError: unknown) {
      setError(getErrorMessage(requestError));
    } finally {
      setLoading(false);
    }
  }, [refreshUser]);

  useEffect(() => {
    void load();
  }, [load]);

  useEffect(() => {
    setFullName(user?.fullName ?? "");
  }, [user?.fullName]);

  const displayName = user?.fullName ?? "User";
  const statusText = user?.locked ? "Locked" : user?.enabled === false ? "Disabled" : "Active";
  const statusTone = user?.locked ? "danger" : user?.enabled === false ? "warning" : "success";

  const handleDisplayName = async (event: FormEvent<HTMLFormElement>) => {
    event.preventDefault();
    const trimmed = fullName.trim();
    if (!trimmed) {
      setDisplayError("Enter a display name.");
      return;
    }
    setDisplaySubmitting(true);
    setDisplayError(null);
    try {
      await api.put("/users/me", { fullName: trimmed });
      await refreshUser();
      toast.success("Display name updated.");
    } catch (requestError: unknown) {
      const message = getErrorMessage(requestError);
      setDisplayError(message);
      toast.error(message);
    } finally {
      setDisplaySubmitting(false);
    }
  };

  const handlePassword = async (event: FormEvent<HTMLFormElement>) => {
    event.preventDefault();
    if (!currentPassword) {
      setPasswordError("Enter your current password.");
      return;
    }
    if (newPassword.length < 8) {
      setPasswordError("Your new password must be at least 8 characters long.");
      return;
    }
    if (newPassword !== confirmPassword) {
      setPasswordError("The new password and confirmation do not match.");
      return;
    }
    setPasswordSubmitting(true);
    setPasswordError(null);
    try {
      await api.post("/users/me/change-password", { currentPassword, newPassword });
      toast.success("Password changed successfully.");
      setCurrentPassword("");
      setNewPassword("");
      setConfirmPassword("");
    } catch (requestError: unknown) {
      const message = getErrorMessage(requestError);
      setPasswordError(message);
      toast.error(message);
    } finally {
      setPasswordSubmitting(false);
    }
  };

  return (
    <div className="page">
      <PageHeader
        eyebrow="Account"
        title="Profile"
        description="Your institutional identity, access roles, and session details."
        actions={
          <button type="button" className="button button-secondary" onClick={() => void load()} disabled={loading}>
            <Icon name="refresh" size={16} />
            Refresh
          </button>
        }
      />
      {error ? <InlineError message={error} onRetry={() => void load()} /> : null}
      <div className="profile-grid">
        <section className="card profile-card">
          <div className="profile-hero">
            <span className="profile-avatar" aria-hidden="true">
              {initials(displayName)}
            </span>
            <div>
              <h2>{displayName}</h2>
              <p>{user?.email ?? "No email available"}</p>
              <div className="badge-row">
                {(user?.roles ?? []).length > 0 ? (
                  (user?.roles ?? []).map((role) => (
                    <Badge key={role} tone="info">
                      {roleLabel(role)}
                    </Badge>
                  ))
                ) : (
                  <Badge tone="neutral">Member</Badge>
                )}
              </div>
            </div>
          </div>
          <dl className="detail-list">
            <div>
              <dt>Account ID</dt>
              <dd>{user?.id ?? "—"}</dd>
            </div>
            <div>
              <dt>Email address</dt>
              <dd>{user?.email ?? "—"}</dd>
            </div>
            <div>
              <dt>Primary role</dt>
              <dd>{primaryRoleLabel(user)}</dd>
            </div>
            <div>
              <dt>Account status</dt>
              <dd>
                <Badge tone={statusTone}>{statusText}</Badge>
              </dd>
            </div>
            {user?.lastLoginAt ? (
              <div>
                <dt>Last sign in</dt>
                <dd>{formatDateTime(user.lastLoginAt)}</dd>
              </div>
            ) : null}
            <div>
              <dt>Session</dt>
              <dd>Authenticated</dd>
            </div>
          </dl>
        </section>
        <section className="card profile-side-card">
          <div className="side-card-header">
            <span className="side-icon">
              <Icon name="shield" size={18} />
            </span>
            <div>
              <h2 className="card-title">Access and security</h2>
              <p className="card-description">Role-based permissions applied to your workspace.</p>
            </div>
          </div>
          <ul className="permission-list">
            {(user?.roles ?? []).length > 0 ? (
              (user?.roles ?? []).map((role) => (
                <li key={role}>
                  <span className="permission-check">
                    <Icon name="check" size={14} />
                  </span>
                  <div>
                    <strong>{roleLabel(role)}</strong>
                    <span>Role granted by the institution</span>
                  </div>
                </li>
              ))
            ) : (
              <li>
                <span className="permission-check">
                  <Icon name="check" size={14} />
                </span>
                <div>
                  <strong>Member</strong>
                  <span>Standard workspace access</span>
                </div>
              </li>
            )}
          </ul>
          <div className="session-note">
            <span>Connected API</span>
            <code>{API_BASE_URL}</code>
          </div>
        </section>
      </div>

      <div className="profile-forms">
        <section className="card profile-form-card">
          <div className="side-card-header">
            <span className="side-icon">
              <Icon name="profile" size={18} />
            </span>
            <div>
              <h2 className="card-title">Display name</h2>
              <p className="card-description">The name shown on your profile, navigation, and activity.</p>
            </div>
          </div>
          <form className="entity-form" onSubmit={handleDisplayName}>
            {displayError ? (
              <div className="form-alert" role="alert">
                <Icon name="warning" size={17} />
                <span>{displayError}</span>
              </div>
            ) : null}
            <FormField
              label="Full name"
              name="profile-full-name"
              value={fullName}
              onChange={(value) => setFullName(String(value))}
              placeholder="Your full name"
              autoComplete="name"
              required
            />
            <div className="profile-form-actions">
              <button type="submit" className="button button-primary" disabled={displaySubmitting || loading}>
                {displaySubmitting ? <span className="button-spinner" aria-hidden="true" /> : null}
                {displaySubmitting ? "Saving" : "Update display name"}
              </button>
            </div>
          </form>
        </section>

        <section className="card profile-form-card">
          <div className="side-card-header">
            <span className="side-icon side-icon-amber">
              <Icon name="shield" size={18} />
            </span>
            <div>
              <h2 className="card-title">Change password</h2>
              <p className="card-description">Use at least 8 characters and confirm the new password.</p>
            </div>
          </div>
          <form className="entity-form" onSubmit={handlePassword}>
            {passwordError ? (
              <div className="form-alert" role="alert">
                <Icon name="warning" size={17} />
                <span>{passwordError}</span>
              </div>
            ) : null}
            <FormField
              label="Current password"
              name="profile-current-password"
              type="password"
              value={currentPassword}
              onChange={(value) => setCurrentPassword(String(value))}
              autoComplete="current-password"
              required
            />
            <FormField
              label="New password"
              name="profile-new-password"
              type="password"
              value={newPassword}
              onChange={(value) => setNewPassword(String(value))}
              autoComplete="new-password"
              help="Minimum 8 characters."
              required
            />
            <FormField
              label="Confirm new password"
              name="profile-confirm-password"
              type="password"
              value={confirmPassword}
              onChange={(value) => setConfirmPassword(String(value))}
              autoComplete="new-password"
              required
            />
            <div className="profile-form-actions">
              <button type="submit" className="button button-primary" disabled={passwordSubmitting}>
                {passwordSubmitting ? <span className="button-spinner" aria-hidden="true" /> : null}
                {passwordSubmitting ? "Updating" : "Change password"}
              </button>
            </div>
          </form>
        </section>
      </div>
    </div>
  );
}
