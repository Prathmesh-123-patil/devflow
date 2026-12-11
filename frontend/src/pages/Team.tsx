import { useEffect, useState } from "react";
import { useNavigate } from "react-router-dom";
import { getOrganizations } from "../api/organizationApi";
import type { Organization } from "../api/organizationApi";
import {
  getOrganizationMembers,
  addOrganizationMember,
} from "../api/teamApi";
import type { OrganizationMember } from "../api/teamApi";

const roles = ["ADMIN", "MANAGER", "DEVELOPER"];

function Team() {
  const navigate = useNavigate();

  const [organizations, setOrganizations] = useState<Organization[]>([]);
  const [organizationId, setOrganizationId] = useState<number | null>(null);
  const [members, setMembers] = useState<OrganizationMember[]>([]);
  const [email, setEmail] = useState("");
  const [role, setRole] = useState("DEVELOPER");
  const [loading, setLoading] = useState(true);
  const [adding, setAdding] = useState(false);
  const [error, setError] = useState("");
  const [success, setSuccess] = useState("");

  const handleLogout = () => {
    localStorage.removeItem("accessToken");
    localStorage.removeItem("user");
    navigate("/", { replace: true });
  };

  useEffect(() => {
    const loadOrganizations = async () => {
      try {
        const data = await getOrganizations();
        setOrganizations(data);

        if (data.length > 0) {
          setOrganizationId(data[0].id);
        }
      } catch {
        setError("Unable to load organizations.");
      } finally {
        setLoading(false);
      }
    };

    loadOrganizations();
  }, []);

  useEffect(() => {
    if (organizationId === null) {
      setMembers([]);
      return;
    }

    const loadMembers = async () => {
      try {
        setError("");
        const data = await getOrganizationMembers(organizationId);
        setMembers(data);
      } catch (err: unknown) {
        const message =
          (err as { response?: { data?: { message?: string } } })
            .response?.data?.message;
        setError(message || "Unable to load team members.");
      }
    };

    loadMembers();
  }, [organizationId]);

  const handleAddMember = async (event: React.FormEvent<HTMLFormElement>) => {
    event.preventDefault();

    if (organizationId === null) return;

    try {
      setAdding(true);
      setError("");
      setSuccess("");

      await addOrganizationMember(organizationId, {
        email: email.trim().toLowerCase(),
        role,
      });

      setEmail("");
      setSuccess("Team member added successfully.");

      const updatedMembers = await getOrganizationMembers(organizationId);
      setMembers(updatedMembers);
    } catch (err: unknown) {
      const message =
        (err as { response?: { data?: { message?: string } } })
          .response?.data?.message;
      setError(message || "Unable to add team member.");
    } finally {
      setAdding(false);
    }
  };

  return (
    <div className="min-h-screen bg-gray-100 flex">
      <aside className="hidden md:flex w-64 bg-gray-900 text-white flex-col p-6">
        <h1 className="text-2xl font-bold mb-10">DevFlow</h1>

        <nav className="space-y-3">
          <button onClick={() => navigate("/dashboard")}
            className="w-full text-left px-4 py-3 rounded-lg hover:bg-gray-700">
            Overview
          </button>
          <button onClick={() => navigate("/projects")}
            className="w-full text-left px-4 py-3 rounded-lg hover:bg-gray-700">
            My Projects
          </button>
          <button onClick={() => navigate("/sprints")}
            className="w-full text-left px-4 py-3 rounded-lg hover:bg-gray-700">
            Sprints
          </button>
          <button onClick={() => navigate("/team")}
            className="w-full text-left px-4 py-3 rounded-lg bg-blue-600">
            Team
          </button>
          <button onClick={() => navigate("/settings")}
            className="w-full text-left px-4 py-3 rounded-lg hover:bg-gray-700">
            Settings
          </button>
        </nav>

        <button onClick={handleLogout}
          className="mt-auto w-full bg-red-600 hover:bg-red-700 px-4 py-3 rounded-lg">
          Logout
        </button>
      </aside>

      <main className="flex-1 p-6 md:p-10">
        <div className="flex flex-col sm:flex-row sm:justify-between sm:items-center gap-4 mb-8">
          <div>
            <h2 className="text-3xl font-bold text-gray-800">Team Management</h2>
            <p className="text-gray-500 mt-2">
              Manage your organization members and their roles.
            </p>
          </div>
          <button onClick={handleLogout}
            className="md:hidden bg-red-600 text-white px-5 py-2 rounded-lg">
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

        <section className="bg-white p-6 rounded-xl shadow-sm mb-8">
          <h3 className="text-xl font-bold mb-4">Select Organization</h3>

          {loading ? (
            <p className="text-gray-500">Loading organizations...</p>
          ) : organizations.length === 0 ? (
            <div>
              <p className="text-gray-500 mb-4">
                You haven't created an organization yet.
              </p>
              <button onClick={() => navigate("/projects")}
                className="bg-blue-600 text-white px-5 py-2 rounded-lg">
                Go to Projects
              </button>
            </div>
          ) : (
            <select
              value={organizationId ?? ""}
              onChange={(event) => setOrganizationId(Number(event.target.value))}
              className="w-full max-w-md border border-gray-300 rounded-lg px-4 py-3"
            >
              {organizations.map((organization) => (
                <option key={organization.id} value={organization.id}>
                  {organization.name}
                </option>
              ))}
            </select>
          )}
        </section>

        {organizationId !== null && (
          <>
            <section className="bg-white p-6 rounded-xl shadow-sm mb-8">
              <h3 className="text-xl font-bold mb-5">Add Team Member</h3>

              <form onSubmit={handleAddMember}
                className="grid grid-cols-1 md:grid-cols-3 gap-4">
                <input
                  type="email"
                  required
                  placeholder="Member email address"
                  value={email}
                  onChange={(event) => setEmail(event.target.value)}
                  className="border border-gray-300 rounded-lg px-4 py-3"
                />

                <select value={role}
                  onChange={(event) => setRole(event.target.value)}
                  className="border border-gray-300 rounded-lg px-4 py-3">
                  {roles.map((item) => (
                    <option key={item} value={item}>{item}</option>
                  ))}
                </select>

                <button type="submit" disabled={adding}
                  className="bg-blue-600 hover:bg-blue-700 text-white rounded-lg px-5 py-3 disabled:opacity-50">
                  {adding ? "Adding..." : "Add Member"}
                </button>
              </form>

              <p className="text-sm text-gray-500 mt-3">
                The person must already have a registered DevFlow account.
              </p>
            </section>

            <section className="bg-white p-6 rounded-xl shadow-sm">
              <div className="flex justify-between items-center mb-5">
                <h3 className="text-xl font-bold">Team Members</h3>
                <span className="bg-blue-100 text-blue-700 px-3 py-1 rounded-full text-sm font-medium">
                  {members.length} Members
                </span>
              </div>

              {members.length === 0 ? (
                <p className="text-gray-500 py-6 text-center">
                  No team members found.
                </p>
              ) : (
                <div className="overflow-x-auto">
                  <table className="w-full text-left">
                    <thead>
                      <tr className="border-b text-gray-500 text-sm">
                        <th className="py-3 pr-4">Name</th>
                        <th className="py-3 pr-4">Email</th>
                        <th className="py-3 pr-4">Role</th>
                        <th className="py-3">Joined</th>
                      </tr>
                    </thead>
                    <tbody>
                      {members.map((member) => (
                        <tr key={member.userId} className="border-b last:border-0">
                          <td className="py-4 pr-4 font-medium text-gray-800">
                            {member.fullName}
                          </td>
                          <td className="py-4 pr-4 text-gray-600">
                            {member.email}
                          </td>
                          <td className="py-4 pr-4">
                            <span className="bg-blue-50 text-blue-700 px-3 py-1 rounded-full text-xs font-semibold">
                              {member.role}
                            </span>
                          </td>
                          <td className="py-4 text-gray-500 text-sm">
                            {member.joinedAt
                              ? new Date(member.joinedAt).toLocaleDateString()
                              : "—"}
                          </td>
                        </tr>
                      ))}
                    </tbody>
                  </table>
                </div>
              )}
            </section>
          </>
        )}
      </main>
    </div>
  );
}

export default Team;


