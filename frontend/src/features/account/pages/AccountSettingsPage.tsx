import axios from 'axios';
import { useEffect, useState, type FormEvent } from 'react';
import FinanceNavigation from '../../../components/layout/FinanceNavigation';
import ThemeToggle from '../../../components/ui/ThemeToggle';
import { authApi } from '../../auth/api/authApi';
import { useAuthStore } from '../../auth/store/authStore';
import type { User } from '../../../types/auth';
import './account-settings.css';

type ProfileForm = {
  firstName: string;
  lastName: string;
};

type PasswordForm = {
  currentPassword: string;
  newPassword: string;
  confirmPassword: string;
};

const emptyPasswordForm: PasswordForm = {
  currentPassword: '',
  newPassword: '',
  confirmPassword: '',
};

function getErrorMessage(error: unknown) {
  if (axios.isAxiosError<{ message?: string }>(error)) {
    return error.response?.data?.message || 'The request could not be completed.';
  }
  return 'The request could not be completed.';
}

export default function AccountSettingsPage() {
  const setUser = useAuthStore((state) => state.setUser);
  const [profile, setProfile] = useState<User | null>(null);
  const [profileForm, setProfileForm] = useState<ProfileForm>({ firstName: '', lastName: '' });
  const [passwordForm, setPasswordForm] = useState(emptyPasswordForm);
  const [isLoading, setIsLoading] = useState(true);
  const [isSavingProfile, setIsSavingProfile] = useState(false);
  const [isChangingPassword, setIsChangingPassword] = useState(false);
  const [loadError, setLoadError] = useState('');
  const [profileError, setProfileError] = useState('');
  const [profileSuccess, setProfileSuccess] = useState('');
  const [passwordError, setPasswordError] = useState('');
  const [passwordSuccess, setPasswordSuccess] = useState('');

  useEffect(() => {
    let active = true;

    authApi.me()
      .then(({ data }) => {
        if (!active) return;
        setProfile(data);
        setProfileForm({ firstName: data.firstName, lastName: data.lastName });
        setUser(data);
      })
      .catch((error: unknown) => {
        if (active) setLoadError(getErrorMessage(error));
      })
      .finally(() => {
        if (active) setIsLoading(false);
      });

    return () => {
      active = false;
    };
  }, [setUser]);

  const handleProfileSubmit = async (event: FormEvent<HTMLFormElement>) => {
    event.preventDefault();
    setProfileError('');
    setProfileSuccess('');
    if (!profileForm.firstName.trim() || !profileForm.lastName.trim()) {
      setProfileError('First and last name are required.');
      return;
    }
    setIsSavingProfile(true);

    try {
      const { data } = await authApi.updateProfile({
        firstName: profileForm.firstName.trim(),
        lastName: profileForm.lastName.trim(),
      });
      setProfile(data);
      setProfileForm({ firstName: data.firstName, lastName: data.lastName });
      setUser(data);
      setProfileSuccess('Your profile has been updated.');
    } catch (error) {
      setProfileError(getErrorMessage(error));
    } finally {
      setIsSavingProfile(false);
    }
  };

  const handlePasswordSubmit = async (event: FormEvent<HTMLFormElement>) => {
    event.preventDefault();
    setPasswordError('');
    setPasswordSuccess('');

    if (passwordForm.newPassword !== passwordForm.confirmPassword) {
      setPasswordError('The new passwords do not match.');
      return;
    }

    setIsChangingPassword(true);
    try {
      const { data } = await authApi.changePassword(passwordForm);
      setPasswordForm(emptyPasswordForm);
      setPasswordSuccess(data.message || 'Your password has been changed.');
    } catch (error) {
      setPasswordError(getErrorMessage(error));
    } finally {
      setIsChangingPassword(false);
    }
  };

  return (
    <main className="account-settings-page">
      <FinanceNavigation />
      <header className="account-settings-header">
        <div>
          <p className="account-settings-eyebrow">PERSONAL LEDGER</p>
          <h1>Account settings</h1>
          <p>Keep your profile and sign-in details up to date.</p>
        </div>
        <ThemeToggle />
      </header>

      {isLoading ? (
        <div className="account-settings-skeleton" role="status" aria-label="Loading account settings">
          <span />
          <span />
        </div>
      ) : loadError ? (
        <p className="account-settings-message account-settings-message--error" role="alert">
          {loadError}
        </p>
      ) : profile ? (
        <div className="account-settings-content">
          <section className="account-settings-card" aria-labelledby="profile-heading">
            <div className="account-settings-card-heading">
              <span>PROFILE</span>
              <h2 id="profile-heading">Personal information</h2>
              <p>Update the name shown on your account.</p>
            </div>
            <form className="account-settings-form" onSubmit={handleProfileSubmit}>
              <div className="account-settings-fields">
                <div className="account-settings-field">
                  <label htmlFor="account-first-name">First name</label>
                  <input
                    id="account-first-name"
                    autoComplete="given-name"
                    maxLength={100}
                    required
                    value={profileForm.firstName}
                    onChange={(event) => setProfileForm((current) => ({
                      ...current,
                      firstName: event.target.value,
                    }))}
                  />
                </div>
                <div className="account-settings-field">
                  <label htmlFor="account-last-name">Last name</label>
                  <input
                    id="account-last-name"
                    autoComplete="family-name"
                    maxLength={100}
                    required
                    value={profileForm.lastName}
                    onChange={(event) => setProfileForm((current) => ({
                      ...current,
                      lastName: event.target.value,
                    }))}
                  />
                </div>
              </div>
              <div className="account-settings-field">
                <label htmlFor="account-email">Email address</label>
                <input id="account-email" type="email" value={profile.email} readOnly />
                <small>Email changes aren’t available here.</small>
              </div>
              {profileError && (
                <p className="account-settings-message account-settings-message--error" role="alert">
                  {profileError}
                </p>
              )}
              {profileSuccess && (
                <p className="account-settings-message account-settings-message--success" role="status">
                  {profileSuccess}
                </p>
              )}
              <button className="account-settings-submit" type="submit" disabled={isSavingProfile}>
                {isSavingProfile ? 'Saving...' : 'Save profile'}
              </button>
            </form>
          </section>

          <section className="account-settings-card" aria-labelledby="password-heading">
            <div className="account-settings-card-heading">
              <span>SECURITY</span>
              <h2 id="password-heading">Change password</h2>
              <p>Use your current password to set a new one.</p>
            </div>
            {profile.provider === 'GOOGLE' ? (
              <p className="account-settings-note">
                This account uses Google sign-in. Manage its password through your Google account.
              </p>
            ) : (
              <form className="account-settings-form" onSubmit={handlePasswordSubmit}>
                <div className="account-settings-field">
                  <label htmlFor="current-password">Current password</label>
                  <input
                    id="current-password"
                    type="password"
                    autoComplete="current-password"
                    required
                    value={passwordForm.currentPassword}
                    onChange={(event) => setPasswordForm((current) => ({
                      ...current,
                      currentPassword: event.target.value,
                    }))}
                  />
                </div>
                <div className="account-settings-field">
                  <label htmlFor="new-password">New password</label>
                  <input
                    id="new-password"
                    type="password"
                    autoComplete="new-password"
                    minLength={8}
                    required
                    value={passwordForm.newPassword}
                    onChange={(event) => setPasswordForm((current) => ({
                      ...current,
                      newPassword: event.target.value,
                    }))}
                  />
                  <small>Use at least 8 characters.</small>
                </div>
                <div className="account-settings-field">
                  <label htmlFor="confirm-new-password">Confirm new password</label>
                  <input
                    id="confirm-new-password"
                    type="password"
                    autoComplete="new-password"
                    minLength={8}
                    required
                    value={passwordForm.confirmPassword}
                    onChange={(event) => setPasswordForm((current) => ({
                      ...current,
                      confirmPassword: event.target.value,
                    }))}
                  />
                </div>
                {passwordError && (
                  <p className="account-settings-message account-settings-message--error" role="alert">
                    {passwordError}
                  </p>
                )}
                {passwordSuccess && (
                  <p className="account-settings-message account-settings-message--success" role="status">
                    {passwordSuccess}
                  </p>
                )}
                <button className="account-settings-submit" type="submit" disabled={isChangingPassword}>
                  {isChangingPassword ? 'Changing password...' : 'Change password'}
                </button>
              </form>
            )}
          </section>
        </div>
      ) : null}
    </main>
  );
}
