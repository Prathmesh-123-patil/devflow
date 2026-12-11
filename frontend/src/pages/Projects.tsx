
import { useEffect, useState } from "react";
import { useNavigate } from "react-router-dom";

import {
  createProject,
  deleteProject,
  getProjects,
  updateProject,
  type Project,
  type ProjectRequest,
} from "../api/projectApi";

import {
  createOrganization,
  getOrganizations,
  type Organization,
  type OrganizationRequest,
} from "../api/organizationApi";

function Projects() {
  const navigate = useNavigate();

  const [organizations, setOrganizations] = useState<Organization[]>([]);
  const [projects, setProjects] = useState<Project[]>([]);

  const [organizationId, setOrganizationId] = useState<number | "">("");

  const [loading, setLoading] = useState(true);
  const [saving, setSaving] = useState(false);
  const [error, setError] = useState("");

  const [showOrganizationForm, setShowOrganizationForm] = useState(false);
  const [showProjectForm, setShowProjectForm] = useState(false);

  const [editingProjectId, setEditingProjectId] = useState<number | null>(
    null
  );

  const [organizationForm, setOrganizationForm] =
    useState<OrganizationRequest>({
      name: "",
      description: "",
    });

  const emptyProject: ProjectRequest = {
    name: "",
    description: "",
    status: "ACTIVE",
    startDate: "",
    dueDate: "",
  };

  const [projectForm, setProjectForm] =
    useState<ProjectRequest>(emptyProject);

  useEffect(() => {
    loadOrganizations();
  }, []);

  useEffect(() => {
    if (organizationId !== "") {
      loadProjects(organizationId);
    } else {
      setProjects([]);
      setLoading(false);
    }
  }, [organizationId]);

  const loadOrganizations = async () => {
    try {
      setLoading(true);
      setError("");

      const data = await getOrganizations();
      setOrganizations(data);

      if (data.length > 0) {
        setOrganizationId(data[0].id);
      }
    } catch (err) {
      console.error("Failed to load organizations:", err);
      setError("Unable to load organizations.");
      setLoading(false);
    }
  };

  const loadProjects = async (id: number) => {
    try {
      setLoading(true);
      setError("");

      const data = await getProjects(id);
      setProjects(data);
    } catch (err) {
      console.error("Failed to load projects:", err);
      setError("Unable to load projects.");
    } finally {
      setLoading(false);
    }
  };

  const handleCreateOrganization = async (
    e: React.FormEvent<HTMLFormElement>
  ) => {
    e.preventDefault();

    try {
      setSaving(true);
      setError("");

      const created = await createOrganization(organizationForm);

      setOrganizations((previous) => [...previous, created]);
      setOrganizationId(created.id);

      setOrganizationForm({
        name: "",
        description: "",
      });

      setShowOrganizationForm(false);
    } catch (err) {
      console.error("Failed to create organization:", err);
      setError("Unable to create organization.");
    } finally {
      setSaving(false);
    }
  };

  const handleCreateProject = async (
    e: React.FormEvent<HTMLFormElement>
  ) => {
    e.preventDefault();

    if (organizationId === "") return;

    try {
      setSaving(true);
      setError("");

      if (editingProjectId !== null) {
        await updateProject(
          organizationId,
          editingProjectId,
          projectForm
        );
      } else {
        await createProject(organizationId, projectForm);
      }

      setProjectForm(emptyProject);
      setEditingProjectId(null);
      setShowProjectForm(false);

      await loadProjects(organizationId);
    } catch (err) {
      console.error("Failed to save project:", err);
      setError("Unable to save project. Please check the details.");
    } finally {
      setSaving(false);
    }
  };

  const handleEdit = (project: Project) => {
    setEditingProjectId(project.id);

    setProjectForm({
      name: project.name,
      description: project.description || "",
      status: project.status,
      startDate: project.startDate || "",
      dueDate: project.dueDate || "",
    });

    setShowProjectForm(true);
  };

  const handleDelete = async (projectId: number) => {
    if (organizationId === "") return;

    const confirmed = window.confirm(
      "Are you sure you want to delete this project?"
    );

    if (!confirmed) return;

    try {
      setError("");

      await deleteProject(organizationId, projectId);

      await loadProjects(organizationId);
    } catch (err) {
      console.error("Failed to delete project:", err);
      setError("Unable to delete project.");
    }
  };

  const handleCancelProjectForm = () => {
    setShowProjectForm(false);
    setEditingProjectId(null);
    setProjectForm(emptyProject);
  };

  return (
    <div className="min-h-screen bg-slate-950 px-6 py-8 text-white">
      <div className="mx-auto max-w-7xl">

        {/* Header */}
        <div className="mb-8 flex flex-wrap items-center justify-between gap-4">
          <div>
            <h1 className="text-3xl font-bold">Projects</h1>
            <p className="mt-2 text-slate-400">
              Manage your organizations and projects.
            </p>
          </div>

          <button
            onClick={() => setShowOrganizationForm(true)}
            className="rounded-lg bg-purple-600 px-5 py-3 font-medium hover:bg-purple-700"
          >
            + Create Organization
          </button>
        </div>

        {/* Error */}
        {error && (
          <div className="mb-5 rounded-lg border border-red-500/30 bg-red-500/10 p-4 text-red-400">
            {error}
          </div>
        )}

        {/* Organization Selection */}
        <div className="mb-8 rounded-xl border border-slate-800 bg-slate-900 p-6">
          <div className="flex flex-wrap items-center justify-between gap-4">
            <div>
              <h2 className="text-lg font-semibold">
                Select Organization
              </h2>
              <p className="mt-1 text-sm text-slate-400">
                Choose an organization to view its projects.
              </p>
            </div>

            <select
              value={organizationId}
              onChange={(e) =>
                setOrganizationId(
                  e.target.value ? Number(e.target.value) : ""
                )
              }
              className="min-w-60 rounded-lg border border-slate-700 bg-slate-800 px-4 py-3 text-white outline-none"
            >
              <option value="">Select organization</option>

              {organizations.map((organization) => (
                <option key={organization.id} value={organization.id}>
                  {organization.name}
                </option>
              ))}
            </select>
          </div>
        </div>

        {/* Organization Form */}
        {showOrganizationForm && (
          <div className="mb-8 rounded-xl border border-slate-800 bg-slate-900 p-6">
            <h2 className="mb-5 text-xl font-semibold">
              Create Organization
            </h2>

            <form onSubmit={handleCreateOrganization}>
              <div className="mb-4">
                <label className="mb-2 block text-sm text-slate-300">
                  Organization Name
                </label>

                <input
                  type="text"
                  required
                  maxLength={100}
                  value={organizationForm.name}
                  onChange={(e) =>
                    setOrganizationForm({
                      ...organizationForm,
                      name: e.target.value,
                    })
                  }
                  placeholder="Enter organization name"
                  className="w-full rounded-lg border border-slate-700 bg-slate-800 px-4 py-3 outline-none focus:border-purple-500"
                />
              </div>

              <div className="mb-5">
                <label className="mb-2 block text-sm text-slate-300">
                  Description
                </label>

                <textarea
                  value={organizationForm.description}
                  onChange={(e) =>
                    setOrganizationForm({
                      ...organizationForm,
                      description: e.target.value,
                    })
                  }
                  placeholder="Enter description"
                  rows={3}
                  className="w-full rounded-lg border border-slate-700 bg-slate-800 px-4 py-3 outline-none focus:border-purple-500"
                />
              </div>

              <div className="flex gap-3">
                <button
                  type="submit"
                  disabled={saving}
                  className="rounded-lg bg-purple-600 px-5 py-2 hover:bg-purple-700 disabled:opacity-50"
                >
                  {saving ? "Creating..." : "Create Organization"}
                </button>

                <button
                  type="button"
                  onClick={() => setShowOrganizationForm(false)}
                  className="rounded-lg bg-slate-700 px-5 py-2 hover:bg-slate-600"
                >
                  Cancel
                </button>
              </div>
            </form>
          </div>
        )}

        {/* Projects Header */}
        <div className="mb-6 flex flex-wrap items-center justify-between gap-4">
          <div>
            <h2 className="text-2xl font-semibold">Your Projects</h2>
            <p className="mt-1 text-sm text-slate-400">
              {projects.length} project(s)
            </p>
          </div>

          <button
            disabled={organizationId === ""}
            onClick={() => {
              setEditingProjectId(null);
              setProjectForm(emptyProject);
              setShowProjectForm(true);
            }}
            className="rounded-lg bg-blue-600 px-5 py-3 font-medium hover:bg-blue-700 disabled:cursor-not-allowed disabled:opacity-50"
          >
            + Create Project
          </button>
        </div>

        {/* Project Form */}
        {showProjectForm && (
          <div className="mb-8 rounded-xl border border-slate-800 bg-slate-900 p-6">
            <h2 className="mb-5 text-xl font-semibold">
              {editingProjectId !== null
                ? "Edit Project"
                : "Create Project"}
            </h2>

            <form onSubmit={handleCreateProject}>
              <div className="mb-4">
                <label className="mb-2 block text-sm text-slate-300">
                  Project Name
                </label>

                <input
                  type="text"
                  required
                  maxLength={150}
                  value={projectForm.name}
                  onChange={(e) =>
                    setProjectForm({
                      ...projectForm,
                      name: e.target.value,
                    })
                  }
                  placeholder="Enter project name"
                  className="w-full rounded-lg border border-slate-700 bg-slate-800 px-4 py-3 outline-none focus:border-blue-500"
                />
              </div>

              <div className="mb-4">
                <label className="mb-2 block text-sm text-slate-300">
                  Description
                </label>

                <textarea
                  value={projectForm.description}
                  onChange={(e) =>
                    setProjectForm({
                      ...projectForm,
                      description: e.target.value,
                    })
                  }
                  placeholder="Enter project description"
                  rows={3}
                  className="w-full rounded-lg border border-slate-700 bg-slate-800 px-4 py-3 outline-none focus:border-blue-500"
                />
              </div>

              <div className="mb-4 grid gap-4 md:grid-cols-3">
                <div>
                  <label className="mb-2 block text-sm text-slate-300">
                    Status
                  </label>

                  <select
                    value={projectForm.status}
                    onChange={(e) =>
                      setProjectForm({
                        ...projectForm,
                        status: e.target.value,
                      })
                    }
                    className="w-full rounded-lg border border-slate-700 bg-slate-800 px-4 py-3 outline-none"
                  >
                    <option value="ACTIVE">Active</option>
                    <option value="COMPLETED">Completed</option>
                    <option value="ON_HOLD">On Hold</option>
                  </select>
                </div>

                <div>
                  <label className="mb-2 block text-sm text-slate-300">
                    Start Date
                  </label>

                  <input
                    type="date"
                    value={projectForm.startDate}
                    onChange={(e) =>
                      setProjectForm({
                        ...projectForm,
                        startDate: e.target.value,
                      })
                    }
                    className="w-full rounded-lg border border-slate-700 bg-slate-800 px-4 py-3 text-white outline-none"
                  />
                </div>

                <div>
                  <label className="mb-2 block text-sm text-slate-300">
                    Due Date
                  </label>

                  <input
                    type="date"
                    value={projectForm.dueDate}
                    onChange={(e) =>
                      setProjectForm({
                        ...projectForm,
                        dueDate: e.target.value,
                      })
                    }
                    className="w-full rounded-lg border border-slate-700 bg-slate-800 px-4 py-3 text-white outline-none"
                  />
                </div>
              </div>

              <div className="flex flex-wrap gap-3">
                <button
                  type="submit"
                  disabled={saving}
                  className="rounded-lg bg-blue-600 px-5 py-2 hover:bg-blue-700 disabled:opacity-50"
                >
                  {saving
                    ? "Saving..."
                    : editingProjectId !== null
                      ? "Update Project"
                      : "Create Project"}
                </button>

                <button
                  type="button"
                  onClick={handleCancelProjectForm}
                  className="rounded-lg bg-slate-700 px-5 py-2 hover:bg-slate-600"
                >
                  Cancel
                </button>
              </div>
            </form>
          </div>
        )}

        {/* Project Cards */}
        {loading ? (
          <p className="py-10 text-center text-slate-400">
            Loading projects...
          </p>
        ) : organizationId === "" ? (
          <div className="rounded-xl border border-slate-800 bg-slate-900 p-10 text-center">
            <h3 className="text-lg font-semibold">
              No organization selected
            </h3>
            <p className="mt-2 text-slate-400">
              Create an organization to get started.
            </p>
          </div>
        ) : projects.length === 0 ? (
          <div className="rounded-xl border border-slate-800 bg-slate-900 p-10 text-center">
            <h3 className="text-lg font-semibold">
              No projects found
            </h3>
            <p className="mt-2 text-slate-400">
              Create your first project in this organization.
            </p>
          </div>
        ) : (
          <div className="grid gap-6 md:grid-cols-2 lg:grid-cols-3">
            {projects.map((project) => (
              <div
                key={project.id}
                className="rounded-xl border border-slate-800 bg-slate-900 p-6 transition hover:border-slate-600"
              >
                <div className="mb-4 flex items-start justify-between gap-3">
                  <h3 className="text-xl font-semibold">
                    {project.name}
                  </h3>

                  <span className="rounded-full bg-blue-500/10 px-3 py-1 text-xs text-blue-400">
                    {project.status}
                  </span>
                </div>

                <p className="mb-5 min-h-12 text-sm text-slate-400">
                  {project.description || "No description provided."}
                </p>

                <div className="space-y-2 text-sm text-slate-400">
                  <p>
                    <span className="text-slate-300">Start:</span>{" "}
                    {project.startDate || "Not set"}
                  </p>

                  <p>
                    <span className="text-slate-300">Due:</span>{" "}
                    {project.dueDate || "Not set"}
                  </p>
                </div>

                <div className="mt-6 flex flex-wrap gap-3 border-t border-slate-800 pt-4">
                  <button
                    onClick={() =>
                      navigate(
                        `/tasks?organizationId=${organizationId}&projectId=${project.id}`
                      )
                    }
                    className="rounded-lg bg-green-600/10 px-4 py-2 text-sm text-green-400 hover:bg-green-600/20"
                  >
                    Open Tasks
                  </button>

                  <button
                    onClick={() => handleEdit(project)}
                    className="rounded-lg bg-blue-600/10 px-4 py-2 text-sm text-blue-400 hover:bg-blue-600/20"
                  >
                    Edit
                  </button>

                  <button
                    onClick={() => handleDelete(project.id)}
                    className="rounded-lg bg-red-600/10 px-4 py-2 text-sm text-red-400 hover:bg-red-600/20"
                  >
                    Delete
                  </button>
                </div>
              </div>
            ))}
          </div>
        )}
      </div>
    </div>
  );
}

export default Projects;
