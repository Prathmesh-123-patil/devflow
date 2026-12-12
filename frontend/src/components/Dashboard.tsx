
import { useEffect, useState } from "react";
import { useNavigate } from "react-router-dom";

import api from "../api/axios";
import NotificationBell from "./NotificationBell";

import { getOrganizations } from "../api/organizationApi";
import { getProjects } from "../api/projectApi";

import type { Organization } from "../api/organizationApi";
import type { Project } from "../api/projectApi";

type ProjectReport = {
  project: Project;
  organizationId: number;
};

type ExportFormat = "csv" | "excel" | "pdf";

function Dashboard() {
  const navigate = useNavigate();

  const [projects, setProjects] = useState<Project[]>([]);
  const [projectReports, setProjectReports] = useState<ProjectReport[]>([]);
  const [loading, setLoading] = useState(true);
  const [error, setError] = useState("");
  const [exporting, setExporting] = useState<string | null>(null);
  const [exportError, setExportError] = useState("");

  useEffect(() => {
    const loadDashboardData = async () => {
      try {
        setLoading(true);
        setError("");

        const organizations: Organization[] = await getOrganizations();

        const projectResults = await Promise.all(
          organizations.map(async (organization) => {
            const organizationProjects = await getProjects(organization.id);

            return organizationProjects.map((project) => ({
              project,
              organizationId: organization.id,
            }));
          })
        );

        const reports = projectResults.flat();

        setProjectReports(reports);
        setProjects(reports.map((item) => item.project));
      } catch (err: unknown) {
        const message =
          (err as { response?: { data?: { message?: string } } }).response
            ?.data?.message;

        setError(message || "Unable to load dashboard statistics.");
      } finally {
        setLoading(false);
      }
    };

    loadDashboardData();
  }, []);

  const totalProjects = projects.length;

  const activeProjects = projects.filter(
    (project) => project.status === "ACTIVE"
  ).length;

  const totalTasks = 0;
  const completedTasks = 0;

  const handleLogout = () => {
    localStorage.removeItem("accessToken");
    localStorage.removeItem("user");
    window.dispatchEvent(new Event("devflow-auth-changed"));

    navigate("/", { replace: true });
  };

  const handleMyTasks = () => {
    if (loading) return;

    if (projectReports.length === 0) {
      navigate("/projects");
      return;
    }

    const firstProject = projectReports[0];

    navigate(
      `/tasks?organizationId=${firstProject.organizationId}&projectId=${firstProject.project.id}`
    );
  };

  const handleExport = async (
    organizationId: number,
    projectId: number,
    format: ExportFormat
  ) => {
    const exportKey = `${projectId}-${format}`;

    try {
      setExporting(exportKey);
      setExportError("");

      const response = await api.get(
        `/organizations/${organizationId}/projects/${projectId}/reports/${format}`,
        {
          responseType: "blob",
        }
      );

      const mimeTypes: Record<ExportFormat, string> = {
        csv: "text/csv",
        excel:
          "application/vnd.openxmlformats-officedocument.spreadsheetml.sheet",
        pdf: "application/pdf",
      };

      const extensions: Record<ExportFormat, string> = {
        csv: "csv",
        excel: "xlsx",
        pdf: "pdf",
      };

      const blob = new Blob([response.data], {
        type: mimeTypes[format],
      });

      const downloadUrl = window.URL.createObjectURL(blob);
      const link = document.createElement("a");

      link.href = downloadUrl;
      link.download = `devflow-project-${projectId}-report.${extensions[format]}`;

      document.body.appendChild(link);
      link.click();
      link.remove();

      window.URL.revokeObjectURL(downloadUrl);
    } catch (err) {
      console.error("Report export failed:", err);
      setExportError(
        `Unable to export ${format.toUpperCase()} report. Please verify the backend export endpoint.`
      );
    } finally {
      setExporting(null);
    }
  };

  return (
    <div className="min-h-screen bg-gray-100 flex">
      {/* Sidebar */}
      <aside className="hidden md:flex w-64 bg-gray-900 text-white flex-col p-6">
        <h1 className="text-2xl font-bold mb-10">DevFlow</h1>

        <nav className="space-y-3">
          <button
            onClick={() => navigate("/dashboard")}
            className="w-full text-left px-4 py-3 rounded-lg bg-blue-600"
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
            onClick={handleMyTasks}
            disabled={loading}
            className="w-full text-left px-4 py-3 rounded-lg hover:bg-gray-700 disabled:opacity-50"
          >
            My Tasks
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
            className="w-full text-left px-4 py-3 rounded-lg hover:bg-gray-700"
          >
            Settings
          </button>
        </nav>

        <div className="mt-auto">
          <button
            onClick={handleLogout}
            className="w-full bg-red-600 hover:bg-red-700 px-4 py-3 rounded-lg"
          >
            Logout
          </button>
        </div>
      </aside>

      {/* Main Content */}
      <main className="flex-1 p-6 md:p-10">
        {/* Header */}
        <div className="flex flex-col sm:flex-row justify-between sm:items-center gap-4 mb-8">
          <div>
            <h2 className="text-3xl font-bold text-gray-800">
              Dashboard
            </h2>

            <p className="text-gray-500 mt-2">
              Welcome to your DevFlow workspace.
            </p>
          </div>

          <NotificationBell />
          <button
            onClick={handleLogout}
            className="md:hidden bg-red-600 hover:bg-red-700 text-white px-5 py-2 rounded-lg"
          >
            Logout
          </button>
        </div>

        {/* Error */}
        {error && (
          <div className="mb-6 rounded-lg bg-red-100 border border-red-300 p-4 text-red-700">
            {error}
          </div>
        )}

        {/* Statistics */}
        <div className="grid grid-cols-1 sm:grid-cols-2 lg:grid-cols-4 gap-6 mb-8">
          <div className="bg-white p-6 rounded-xl shadow-sm">
            <p className="text-gray-500">Total Projects</p>
            <h3 className="text-3xl font-bold mt-3">
              {loading ? "..." : totalProjects}
            </h3>
          </div>

          <div className="bg-white p-6 rounded-xl shadow-sm">
            <p className="text-gray-500">Active Projects</p>
            <h3 className="text-3xl font-bold mt-3 text-green-600">
              {loading ? "..." : activeProjects}
            </h3>
          </div>

          <div className="bg-white p-6 rounded-xl shadow-sm">
            <p className="text-gray-500">Total Tasks</p>
            <h3 className="text-3xl font-bold mt-3">{totalTasks}</h3>
            <p className="text-xs text-gray-400 mt-2">
              Tasks statistics not connected yet
            </p>
          </div>

          <div className="bg-white p-6 rounded-xl shadow-sm">
            <p className="text-gray-500">Completed Tasks</p>
            <h3 className="text-3xl font-bold mt-3 text-blue-600">
              {completedTasks}
            </h3>
            <p className="text-xs text-gray-400 mt-2">
              Tasks statistics not connected yet
            </p>
          </div>
        </div>

        {/* Projects Section */}
        <div className="bg-white p-8 rounded-xl shadow-sm mb-8">
          <h3 className="text-xl font-bold text-gray-800 mb-3">
            My Projects
          </h3>

          <p className="text-gray-500 mb-6">
            You currently have {loading ? "..." : totalProjects} projects
            and {loading ? "..." : activeProjects} active projects.
          </p>

          <button
            onClick={() => navigate("/projects")}
            className="bg-blue-600 hover:bg-blue-700 text-white px-6 py-3 rounded-lg font-medium"
          >
            View My Projects
          </button>
        </div>

        {/* Reports and Export */}
        <div className="bg-white p-8 rounded-xl shadow-sm">
          <div className="mb-6">
            <h3 className="text-xl font-bold text-gray-800">
              Reports and Export
            </h3>

            <p className="mt-2 text-gray-500">
              Download project reports in CSV, Excel or PDF format.
            </p>
          </div>

          {exportError && (
            <div className="mb-5 rounded-lg border border-red-300 bg-red-50 p-3 text-sm text-red-700">
              {exportError}
            </div>
          )}

          {loading ? (
            <p className="text-gray-500">Loading projects...</p>
          ) : projectReports.length === 0 ? (
            <p className="rounded-lg bg-gray-50 p-5 text-gray-500">
              No projects available for report export.
            </p>
          ) : (
            <div className="space-y-4">
              {projectReports.map(({ project, organizationId }) => (
                <div
                  key={`${organizationId}-${project.id}`}
                  className="flex flex-col gap-4 rounded-lg border border-gray-200 p-5 lg:flex-row lg:items-center lg:justify-between"
                >
                  <div>
                    <h4 className="font-semibold text-gray-800">
                      {project.name}
                    </h4>

                    <p className="mt-1 text-sm text-gray-500">
                      Project ID: {project.id}
                    </p>
                  </div>

                  <div className="flex flex-wrap gap-2">
                    <button
                      onClick={() =>
                        handleExport(organizationId, project.id, "csv")
                      }
                      disabled={exporting !== null}
                      className="rounded-lg bg-green-600 px-4 py-2 text-sm font-medium text-white hover:bg-green-700 disabled:opacity-50"
                    >
                      {exporting === `${project.id}-csv`
                        ? "Downloading..."
                        : "CSV"}
                    </button>

                    <button
                      onClick={() =>
                        handleExport(organizationId, project.id, "excel")
                      }
                      disabled={exporting !== null}
                      className="rounded-lg bg-blue-600 px-4 py-2 text-sm font-medium text-white hover:bg-blue-700 disabled:opacity-50"
                    >
                      {exporting === `${project.id}-excel`
                        ? "Downloading..."
                        : "Excel"}
                    </button>

                    <button
                      onClick={() =>
                        handleExport(organizationId, project.id, "pdf")
                      }
                      disabled={exporting !== null}
                      className="rounded-lg bg-red-600 px-4 py-2 text-sm font-medium text-white hover:bg-red-700 disabled:opacity-50"
                    >
                      {exporting === `${project.id}-pdf`
                        ? "Downloading..."
                        : "PDF"}
                    </button>
                  </div>
                </div>
              ))}
            </div>
          )}
        </div>
      </main>
    </div>
  );
}

export default Dashboard;



