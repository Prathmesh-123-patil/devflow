import { useEffect, useState } from "react";
import { useNavigate } from "react-router-dom";
import {
  getMyProfile,
  updateMyProfile,
  changeMyPassword,
} from "../api/settingsApi";
import type { SettingsUser } from "../api/settingsApi";

function Settings() {
  const navigate = useNavigate();

  const [user, setUser] = useState<SettingsUser | null>(null);
  const [fullName, setFullName] = useState("");
  const [currentPassword, setCurrentPassword] = useState("");
  const [newPassword, setNewPassword] = useState("");
  const [confirmPassword, setConfirmPassword] = useState("");

  const [loading, setLoading] = useState(true);
  const [savingProfile, setSavingProfile] = useState(false);
  const [changingPassword, setChangingPassword] = useState(false);

  const [error, setError] = useState("");
  const [success, setSuccess] = useState("");

  const getErrorMessage = (err: unknown, fallback: string) => {
    const response = (
      err as { response?: { data?: { message?: string; detail?: string } } }
    ).response?.data;

    return response?.message || response?.detail || fallback;
  };

  const handleLogout = () => {
    localStorage.removeItem("accessToken");
    localStorage.removeItem("user");
    window.dispatchEvent(new Event("devflow-auth-changed"));
    navigate("/", { replace: true });
  };

  useEffect(() => {
    const loadProfile = async () => {
      try {
        const profile = await getMyProfile();
        setUser(profile);
        setFullName(profile.fullName);
      } catch (err: unknown) {
        setError(getErrorMessage(err, "Unable to load account information."));
      } finally {
        setLoading(false);
      }
    };

    loadProfile();
  }, []);

  const handleProfileUpdate = async (
    event: React.FormEvent<HTMLFormElement>
  ) => {
    event.preventDefault();

    try {
      setSavingProfile(true);
      setError("");
      setSuccess("");

      const updatedUser = await updateMyProfile({
        fullName: fullName.trim(),
      });

      setUser(updatedUser);
      setFullName(updatedUser.fullName);
      setSuccess("Profile updated successfully.");
    } catch (err: unknown) {
      setError(getErrorMessage(err, "Unable to update profile."));
    } finally {
      setSavingProfile(false);
    }
  };

  const handlePasswordChange = async (
    event: React.FormEvent<HTMLFormElement>
  ) => {
    event.preventDefault();

    setError("");
    setSuccess("");

    if (newPassword !== confirmPassword) {
      setError("New password and confirmation do not match.");
      return;
    }

    if (newPassword.length < 8) {
      setError("New password must contain at least 8 characters.");
      return;
    }

    try {
      setChangingPassword(true);

      await changeMyPassword({
        currentPassword,
        newPassword,
      });

      setCurrentPassword("");
      setNewPassword("");
      setConfirmPassword("");
      setSuccess("Password changed successfully.");
    } catch (err: unknown) {
      setError(getErrorMessage(err, "Unable to change password."));
    } finally {
      setChangingPassword(false);
    }
  };

  return (
    <div className="min-h-screen bg-gray-100 flex">
      <aside className="hidden md:flex w-64 bg-gray-900 text-white flex-col p-6">
        <h1 className="text-2xl font-bold mb-10">DevFlow</h1>

        <nav className="space-y-3">
          <button
            onClick={() => navigate("/dashboard")}
            className="w-full text-left px-4 py-3 rounded-lg hover:bg-gray-700"
          >
            Overview
          </button>

          <button
            onClick={() => navigate("/projects")}
            className="w-full text-left px-4 py-3 rounded-lg hover:bg-gray-700"
          >
            My Projects
          </button>

          <button
            onClick={() => navigate("/sprints")}
            className="w-full text-left px-4 py-3 rounded-lg hover:bg-gray-700"
          >
            Sprints
          </button>

          <button
            onClick={() => navigate("/team")}
            className="w-full text-left px-4 py-3 rounded-lg hover:bg-gray-700"
          >
            Team
          </button>

          <button
            onClick={() => navigate("/settings")}
            className="w-full text-left px-4 py-3 rounded-lg bg-blue-600"
          >
            Settings
          </button>
        </nav>

        <button
          onClick={handleLogout}
          className="mt-auto w-full bg-red-600 hover:bg-red-700 px-4 py-3 rounded-lg"
        >
          Logout
        </button>
      </aside>

      <main className="flex-1 p-6 md:p-10">
        <div className="flex flex-col sm:flex-row sm:justify-between sm:items-center gap-4 mb-8">
          <div>
            <h2 className="text-3xl font-bold text-gray-800">
              Account Settings
            </h2>
            <p className="text-gray-500 mt-2">
              Manage your profile and account security.
            </p>
          </div>

          <button
            onClick={handleLogout}
            className="md:hidden bg-red-600 text-white px-5 py-2 rounded-lg"
          >
            Logout
          </button>
        </div>

        {error && (
          <div className="mb-5 rounded-lg bg-red-100 border border-red-300 p-4 text-red-700">
            {error}
          </div>
        )}

        {success && (
          <div className="mb-5 rounded-lg bg-green-100 border border-green-300 p-4 text-green-700">
            {success}
          </div>
        )}

        {loading ? (
          <p className="text-gray-500">Loading account information...</p>
        ) : user ? (
          <div className="max-w-3xl space-y-8">
            <section className="bg-white p-6 rounded-xl shadow-sm">
              <h3 className="text-xl font-bold text-gray-800 mb-5">
                Profile Information
              </h3>

              <form onSubmit={handleProfileUpdate} className="space-y-5">
                <div>
                  <label className="block text-sm font-medium text-gray-700 mb-2">
                    Full Name
                  </label>
                  <input
                    type="text"
                    required
                    maxLength={100}
                    value={fullName}
                    onChange={(event) => setFullName(event.target.value)}
                    className="w-full border border-gray-300 rounded-lg px-4 py-3"
                    placeholder="Enter your full name"
                  />
                </div>

                <div>
                  <label className="block text-sm font-medium text-gray-700 mb-2">
                    Email Address
                  </label>
                  <input
                    type="email"
                    value={user.email}
                    readOnly
                    className="w-full border border-gray-200 bg-gray-100 rounded-lg px-4 py-3 text-gray-500"
                  />
                </div>

                <button
                  type="submit"
                  disabled={savingProfile || !fullName.trim()}
                  className="bg-blue-600 hover:bg-blue-700 text-white px-6 py-3 rounded-lg disabled:opacity-50"
                >
                  {savingProfile ? "Saving..." : "Save Profile"}
                </button>
              </form>
            </section>

            <section className="bg-white p-6 rounded-xl shadow-sm">
              <h3 className="text-xl font-bold text-gray-800 mb-5">
                Change Password
              </h3>

              <form onSubmit={handlePasswordChange} className="space-y-5">
                <div>
                  <label className="block text-sm font-medium text-gray-700 mb-2">
                    Current Password
                  </label>
                  <input
                    type="password"
                    required
                    autoComplete="current-password"
                    value={currentPassword}
                    onChange={(event) => setCurrentPassword(event.target.value)}
                    className="w-full border border-gray-300 rounded-lg px-4 py-3"
                    placeholder="Enter current password"
                  />
                </div>

                <div>
                  <label className="block text-sm font-medium text-gray-700 mb-2">
                    New Password
                  </label>
                  <input
                    type="password"
                    required
                    minLength={8}
                    autoComplete="new-password"
                    value={newPassword}
                    onChange={(event) => setNewPassword(event.target.value)}
                    className="w-full border border-gray-300 rounded-lg px-4 py-3"
                    placeholder="Enter new password"
                  />
                </div>

                <div>
                  <label className="block text-sm font-medium text-gray-700 mb-2">
                    Confirm New Password
                  </label>
                  <input
                    type="password"
                    required
                    minLength={8}
                    autoComplete="new-password"
                    value={confirmPassword}
                    onChange={(event) => setConfirmPassword(event.target.value)}
                    className="w-full border border-gray-300 rounded-lg px-4 py-3"
                    placeholder="Confirm new password"
                  />
                </div>

                <button
                  type="submit"
                  disabled={
                    changingPassword ||
                    !currentPassword ||
                    !newPassword ||
                    !confirmPassword
                  }
                  className="bg-blue-600 hover:bg-blue-700 text-white px-6 py-3 rounded-lg disabled:opacity-50"
                >
                  {changingPassword ? "Changing..." : "Change Password"}
                </button>
              </form>
            </section>

            <section className="bg-white p-6 rounded-xl shadow-sm">
              <h3 className="text-xl font-bold text-gray-800 mb-5">
                Account Information
              </h3>

              <div className="space-y-4">
                <div className="flex justify-between gap-4 border-b pb-3">
                  <span className="text-gray-500">User ID</span>
                  <span className="font-medium text-gray-800">{user.id}</span>
                </div>

                <div className="flex justify-between gap-4 border-b pb-3">
                  <span className="text-gray-500">Account Role</span>
                  <span className="font-medium text-gray-800">{user.role}</span>
                </div>

                <div className="flex justify-between gap-4">
                  <span className="text-gray-500">Joined</span>
                  <span className="font-medium text-gray-800">
                    {new Date(user.createdAt).toLocaleDateString()}
                  </span>
                </div>
              </div>
            </section>
          </div>
        ) : (
          <p className="text-gray-500">Account information is unavailable.</p>
        )}
      </main>
    </div>
  );
}

export default Settings;
