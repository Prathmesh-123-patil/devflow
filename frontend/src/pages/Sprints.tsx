
import { useEffect, useState } from "react";
import type { FormEvent } from "react";

import {
  getOrganizations,
  type Organization,
} from "../api/organizationApi";

import {
  getProjects,
  type Project,
} from "../api/projectApi";

import {
  getTasks,
  type Task,
} from "../api/taskApi";

import {
  getSprints,
  createSprint,
  updateSprint,
  startSprint,
  completeSprint,
  cancelSprint,
  assignTaskToSprint,
  removeTaskFromSprint,
  getSprintTasks,
  getSprintProgress,
  getSprintBurndown,
  type SprintRequest,
  type SprintResponse,
  type SprintStatus,
  type SprintTaskResponse,
  type SprintProgressResponse,
  type SprintBurndownResponse,
} from "../api/sprintApi";

interface BurndownChartProps {
  data: SprintBurndownResponse;
}

function BurndownChart({ data }: BurndownChartProps) {
  const points = data.dailyData || [];

  if (points.length === 0) {
    return (
      <p className="py-6 text-center text-sm text-slate-500">
        No historical burndown data available.
      </p>
    );
  }

  const width = 700;
  const height = 280;
  const left = 48;
  const right = 20;
  const top = 20;
  const bottom = 48;

  const chartWidth = width - left - right;
  const chartHeight = height - top - bottom;

  const maxTasks = Math.max(
    1,
    ...points.map((point) =>
      Math.max(point.remainingTasks, point.idealRemainingTasks)
    )
  );

  const x = (index: number) =>
    points.length === 1
      ? left + chartWidth / 2
      : left + (index / (points.length - 1)) * chartWidth;

  const y = (value: number) =>
    top + chartHeight - (value / maxTasks) * chartHeight;

  const actualLine = points
    .map((point, index) => `${x(index)},${y(point.remainingTasks)}`)
    .join(" ");

  const idealLine = points
    .map((point, index) => `${x(index)},${y(point.idealRemainingTasks)}`)
    .join(" ");

  const labelIndexes = Array.from(
    new Set([
      0,
      Math.floor((points.length - 1) / 2),
      points.length - 1,
    ])
  );

  return (
    <div className="mt-4">
      <div className="mb-4 flex flex-wrap gap-5 text-xs">
        <div className="flex items-center gap-2">
          <span className="h-1 w-6 rounded bg-purple-500" />
          <span className="text-slate-300">Actual remaining tasks</span>
        </div>

        <div className="flex items-center gap-2">
          <span className="w-6 border-t-2 border-dashed border-slate-400" />
          <span className="text-slate-300">Ideal remaining tasks</span>
        </div>
      </div>

      <div className="w-full overflow-hidden">
        <svg
          viewBox={`0 0 ${width} ${height}`}
          className="h-auto w-full"
          role="img"
          aria-label="Sprint burndown chart comparing actual and ideal remaining tasks"
        >
          {Array.from({ length: 5 }, (_, index) => {
            const value = (maxTasks * index) / 4;
            const position = y(value);

            return (
              <g key={index}>
                <line
                  x1={left}
                  y1={position}
                  x2={width - right}
                  y2={position}
                  stroke="#334155"
                  strokeDasharray="4 4"
                />

                <text
                  x={left - 10}
                  y={position + 4}
                  fill="#94a3b8"
                  fontSize="11"
                  textAnchor="end"
                >
                  {Math.round(value)}
                </text>
              </g>
            );
          })}

          <polyline
            points={idealLine}
            fill="none"
            stroke="#94a3b8"
            strokeWidth="2"
            strokeDasharray="7 5"
          />

          <polyline
            points={actualLine}
            fill="none"
            stroke="#a78bfa"
            strokeWidth="3"
            strokeLinejoin="round"
            strokeLinecap="round"
          />

          {points.map((point, index) => (
            <g key={`${point.date}-${index}`}>
              <circle
                cx={x(index)}
                cy={y(point.remainingTasks)}
                r="4"
                fill="#a78bfa"
                stroke="#1e1b4b"
                strokeWidth="2"
              >
                <title>
                  {point.date}: {point.remainingTasks} remaining tasks
                </title>
              </circle>
            </g>
          ))}

          {labelIndexes.map((index) => (
            <text
              key={index}
              x={x(index)}
              y={height - 15}
              fill="#94a3b8"
              fontSize="11"
              textAnchor="middle"
            >
              {points[index].date}
            </text>
          ))}
        </svg>
      </div>

      <div className="mt-3 grid grid-cols-2 gap-3">
        <div className="rounded-lg bg-slate-800 p-3">
          <p className="text-xs text-slate-400">Initial tasks</p>
          <p className="mt-1 text-xl font-bold text-white">
            {data.initialTasks}
          </p>
        </div>

        <div className="rounded-lg bg-slate-800 p-3">
          <p className="text-xs text-slate-400">Remaining today</p>
          <p className="mt-1 text-xl font-bold text-purple-400">
            {points[points.length - 1].remainingTasks}
          </p>
        </div>
      </div>
    </div>
  );
}

function Sprints() {
  const [organizations, setOrganizations] = useState<Organization[]>([]);
  const [projects, setProjects] = useState<Project[]>([]);
  const [sprints, setSprints] = useState<SprintResponse[]>([]);
  const [projectTasks, setProjectTasks] = useState<Task[]>([]);

  const [organizationId, setOrganizationId] = useState<number | "">("");
  const [projectId, setProjectId] = useState<number | "">("");

  const [sprintTasks, setSprintTasks] = useState<
    Record<number, SprintTaskResponse[]>
  >({});

  const [sprintProgress, setSprintProgress] = useState<
    Record<number, SprintProgressResponse>
  >({});

  const [burndownData, setBurndownData] = useState<
    Record<number, SprintBurndownResponse>
  >({});

  const [burndownLoading, setBurndownLoading] = useState<number | null>(null);

  const [selectedTaskIds, setSelectedTaskIds] = useState<
    Record<number, number | "">
  >({});

  const [loading, setLoading] = useState(true);
  const [saving, setSaving] = useState(false);
  const [taskActionLoading, setTaskActionLoading] = useState<number | null>(null);

  const [error, setError] = useState("");
  const [success, setSuccess] = useState("");

  const [showForm, setShowForm] = useState(false);
  const [editingSprintId, setEditingSprintId] = useState<number | null>(null);

  const emptySprint: SprintRequest = {
    name: "",
    goal: "",
    startDate: "",
    endDate: "",
  };

  const [sprintForm, setSprintForm] = useState<SprintRequest>(emptySprint);

  useEffect(() => {
    loadOrganizations();
  }, []);

  useEffect(() => {
    if (organizationId !== "") {
      loadProjects(organizationId);
    } else {
      setProjects([]);
      setProjectId("");
      setSprints([]);
      setProjectTasks([]);
      setLoading(false);
    }
  }, [organizationId]);

  useEffect(() => {
    if (projectId !== "") {
      loadSprints();
    } else {
      setSprints([]);
      setSprintTasks({});
      setSprintProgress({});
      setBurndownData({});
      setProjectTasks([]);
    }
  }, [projectId]);

  const loadOrganizations = async () => {
    try {
      setLoading(true);
      setError("");

      const data = await getOrganizations();
      setOrganizations(data);

      if (data.length > 0) {
        setOrganizationId(data[0].id);
      } else {
        setLoading(false);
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

      setProjectId(data.length > 0 ? data[0].id : "");

      if (data.length === 0) {
        setSprints([]);
        setProjectTasks([]);
        setLoading(false);
      }
    } catch (err) {
      console.error("Failed to load projects:", err);
      setError("Unable to load projects.");
      setLoading(false);
    }
  };

  const loadSprints = async () => {
    if (organizationId === "" || projectId === "") return;

    try {
      setLoading(true);
      setError("");

      const [sprintData, taskData] = await Promise.all([
        getSprints(organizationId, projectId),
        getTasks(organizationId, projectId),
      ]);

      setSprints(sprintData);
      setProjectTasks(taskData);

      const taskResults = await Promise.all(
        sprintData.map(async (sprint) => {
          const [tasks, progress] = await Promise.all([
            getSprintTasks(organizationId, projectId, sprint.id),
            getSprintProgress(organizationId, projectId, sprint.id),
          ]);

          return {
            sprintId: sprint.id,
            tasks,
            progress,
          };
        })
      );

      const tasksMap: Record<number, SprintTaskResponse[]> = {};
      const progressMap: Record<number, SprintProgressResponse> = {};

      taskResults.forEach((result) => {
        tasksMap[result.sprintId] = result.tasks;
        progressMap[result.sprintId] = result.progress;
      });

      setSprintTasks(tasksMap);
      setSprintProgress(progressMap);
    } catch (err) {
      console.error("Failed to load sprints:", err);
      setError("Unable to load sprints or sprint task information.");
    } finally {
      setLoading(false);
    }
  };

  const loadBurndown = async (sprintId: number) => {
    if (organizationId === "" || projectId === "") return;

    try {
      setBurndownLoading(sprintId);
      setError("");

      const data = await getSprintBurndown(
        organizationId,
        projectId,
        sprintId
      );

      setBurndownData((previous) => ({
        ...previous,
        [sprintId]: data,
      }));
    } catch (err) {
      console.error("Failed to load burndown:", err);
      setError("Unable to load sprint burndown chart.");
    } finally {
      setBurndownLoading(null);
    }
  };

  const handleSaveSprint = async (e: FormEvent<HTMLFormElement>) => {
    e.preventDefault();

    if (organizationId === "" || projectId === "") return;

    if (sprintForm.endDate < sprintForm.startDate) {
      setError("End date cannot be before start date.");
      return;
    }

    try {
      setSaving(true);
      setError("");
      setSuccess("");

      if (editingSprintId !== null) {
        await updateSprint(
          organizationId,
          projectId,
          editingSprintId,
          sprintForm
        );

        setSuccess("Sprint updated successfully.");
      } else {
        await createSprint(organizationId, projectId, sprintForm);
        setSuccess("Sprint created successfully.");
      }

      setSprintForm(emptySprint);
      setEditingSprintId(null);
      setShowForm(false);

      await loadSprints();
    } catch (err) {
      console.error("Failed to save sprint:", err);
      setError("Unable to save sprint. Please check the details.");
    } finally {
      setSaving(false);
    }
  };

  const handleEdit = (sprint: SprintResponse) => {
    setEditingSprintId(sprint.id);

    setSprintForm({
      name: sprint.name,
      goal: sprint.goal || "",
      startDate: sprint.startDate,
      endDate: sprint.endDate,
    });

    setShowForm(true);
    setError("");
    setSuccess("");
  };

  const handleStatusAction = async (
    sprintId: number,
    action: "start" | "complete" | "cancel"
  ) => {
    if (organizationId === "" || projectId === "") return;

    const confirmed = window.confirm(
      `Are you sure you want to ${action} this sprint?`
    );

    if (!confirmed) return;

    try {
      setError("");
      setSuccess("");

      if (action === "start") {
        await startSprint(organizationId, projectId, sprintId);
      } else if (action === "complete") {
        await completeSprint(organizationId, projectId, sprintId);
      } else {
        await cancelSprint(organizationId, projectId, sprintId);
      }

      setSuccess(`Sprint ${action}ed successfully.`);
      await loadSprints();
    } catch (err) {
      console.error(`Failed to ${action} sprint:`, err);
      setError(`Unable to ${action} sprint.`);
    }
  };

  const handleAssignTask = async (sprintId: number) => {
    if (
      organizationId === "" ||
      projectId === "" ||
      !selectedTaskIds[sprintId]
    ) {
      setError("Please select a task first.");
      return;
    }

    const taskId = selectedTaskIds[sprintId] as number;

    try {
      setTaskActionLoading(sprintId);
      setError("");
      setSuccess("");

      await assignTaskToSprint(
        organizationId,
        projectId,
        sprintId,
        taskId
      );

      setSelectedTaskIds((previous) => ({
        ...previous,
        [sprintId]: "",
      }));

      setSuccess("Task assigned to sprint successfully.");
      setBurndownData((previous) => {
        const updated = { ...previous };
        delete updated[sprintId];
        return updated;
      });

      await loadSprints();
    } catch (err) {
      console.error("Failed to assign task:", err);
      setError("Unable to assign task to sprint.");
    } finally {
      setTaskActionLoading(null);
    }
  };

  const handleRemoveTask = async (sprintId: number, taskId: number) => {
    if (organizationId === "" || projectId === "") return;

    const confirmed = window.confirm(
      "Are you sure you want to remove this task from the sprint?"
    );

    if (!confirmed) return;

    try {
      setTaskActionLoading(sprintId);
      setError("");
      setSuccess("");

      await removeTaskFromSprint(
        organizationId,
        projectId,
        sprintId,
        taskId
      );

      setSuccess("Task removed from sprint successfully.");

      setBurndownData((previous) => {
        const updated = { ...previous };
        delete updated[sprintId];
        return updated;
      });

      await loadSprints();
    } catch (err) {
      console.error("Failed to remove task:", err);
      setError("Unable to remove task from sprint.");
    } finally {
      setTaskActionLoading(null);
    }
  };

  const handleCancelForm = () => {
    setShowForm(false);
    setEditingSprintId(null);
    setSprintForm(emptySprint);
  };

  const getStatusStyle = (status: SprintStatus) => {
    switch (status) {
      case "PLANNED":
        return "bg-yellow-500/10 text-yellow-400";
      case "ACTIVE":
        return "bg-green-500/10 text-green-400";
      case "COMPLETED":
        return "bg-blue-500/10 text-blue-400";
      case "CANCELLED":
        return "bg-red-500/10 text-red-400";
      default:
        return "bg-slate-500/10 text-slate-400";
    }
  };

  const getTaskStatusStyle = (status: string) => {
    switch (status) {
      case "DONE":
        return "bg-green-500/10 text-green-400";
      case "IN_PROGRESS":
        return "bg-blue-500/10 text-blue-400";
      case "IN_REVIEW":
        return "bg-purple-500/10 text-purple-400";
      case "BLOCKED":
        return "bg-red-500/10 text-red-400";
      default:
        return "bg-yellow-500/10 text-yellow-400";
    }
  };

  const getActionButtons = (sprint: SprintResponse) => {
    if (sprint.status === "PLANNED") {
      return (
        <>
          <button
            onClick={() => handleStatusAction(sprint.id, "start")}
            className="rounded-lg bg-green-600/10 px-4 py-2 text-sm text-green-400 hover:bg-green-600/20"
          >
            Start
          </button>

          <button
            onClick={() => handleEdit(sprint)}
            className="rounded-lg bg-blue-600/10 px-4 py-2 text-sm text-blue-400 hover:bg-blue-600/20"
          >
            Edit
          </button>

          <button
            onClick={() => handleStatusAction(sprint.id, "cancel")}
            className="rounded-lg bg-red-600/10 px-4 py-2 text-sm text-red-400 hover:bg-red-600/20"
          >
            Cancel
          </button>
        </>
      );
    }

    if (sprint.status === "ACTIVE") {
      return (
        <button
          onClick={() => handleStatusAction(sprint.id, "complete")}
          className="rounded-lg bg-blue-600/10 px-4 py-2 text-sm text-blue-400 hover:bg-blue-600/20"
        >
          Complete Sprint
        </button>
      );
    }

    return null;
  };

  const getAssignedTaskIds = () =>
    Object.values(sprintTasks)
      .flat()
      .map((task) => task.id);

  return (
    <div className="min-h-screen bg-slate-950 px-6 py-8 text-white">
      <div className="mx-auto max-w-7xl">
        <div className="mb-8 flex flex-wrap items-center justify-between gap-4">
          <div>
            <h1 className="text-3xl font-bold">Sprint Management</h1>
            <p className="mt-2 text-slate-400">
              Plan, manage and track your project sprints.
            </p>
          </div>

          <button
            disabled={projectId === ""}
            onClick={() => {
              setEditingSprintId(null);
              setSprintForm(emptySprint);
              setShowForm(true);
              setError("");
              setSuccess("");
            }}
            className="rounded-lg bg-purple-600 px-5 py-3 font-medium hover:bg-purple-700 disabled:cursor-not-allowed disabled:opacity-50"
          >
            + Create Sprint
          </button>
        </div>

        {error && (
          <div className="mb-5 rounded-lg border border-red-500/30 bg-red-500/10 p-4 text-red-400">
            {error}
          </div>
        )}

        {success && (
          <div className="mb-5 rounded-lg border border-green-500/30 bg-green-500/10 p-4 text-green-400">
            {success}
          </div>
        )}

        <div className="mb-8 grid gap-5 rounded-xl border border-slate-800 bg-slate-900 p-6 md:grid-cols-2">
          <div>
            <label className="mb-2 block text-sm text-slate-300">
              Select Organization
            </label>

            <select
              value={organizationId}
              onChange={(e) =>
                setOrganizationId(
                  e.target.value ? Number(e.target.value) : ""
                )
              }
              className="w-full rounded-lg border border-slate-700 bg-slate-800 px-4 py-3 text-white outline-none"
            >
              <option value="">Select organization</option>

              {organizations.map((organization) => (
                <option key={organization.id} value={organization.id}>
                  {organization.name}
                </option>
              ))}
            </select>
          </div>

          <div>
            <label className="mb-2 block text-sm text-slate-300">
              Select Project
            </label>

            <select
              value={projectId}
              onChange={(e) =>
                setProjectId(
                  e.target.value ? Number(e.target.value) : ""
                )
              }
              disabled={organizationId === ""}
              className="w-full rounded-lg border border-slate-700 bg-slate-800 px-4 py-3 text-white outline-none disabled:opacity-50"
            >
              <option value="">Select project</option>

              {projects.map((project) => (
                <option key={project.id} value={project.id}>
                  {project.name}
                </option>
              ))}
            </select>
          </div>
        </div>

        {showForm && (
          <div className="mb-8 rounded-xl border border-slate-800 bg-slate-900 p-6">
            <h2 className="mb-5 text-xl font-semibold">
              {editingSprintId !== null ? "Edit Sprint" : "Create Sprint"}
            </h2>

            <form onSubmit={handleSaveSprint}>
              <div className="mb-4">
                <label className="mb-2 block text-sm text-slate-300">
                  Sprint Name
                </label>

                <input
                  type="text"
                  required
                  maxLength={150}
                  value={sprintForm.name}
                  onChange={(e) =>
                    setSprintForm({
                      ...sprintForm,
                      name: e.target.value,
                    })
                  }
                  placeholder="Example: Sprint 1"
                  className="w-full rounded-lg border border-slate-700 bg-slate-800 px-4 py-3 outline-none focus:border-purple-500"
                />
              </div>

              <div className="mb-4">
                <label className="mb-2 block text-sm text-slate-300">
                  Sprint Goal
                </label>

                <textarea
                  maxLength={1000}
                  rows={3}
                  value={sprintForm.goal || ""}
                  onChange={(e) =>
                    setSprintForm({
                      ...sprintForm,
                      goal: e.target.value,
                    })
                  }
                  placeholder="What should this sprint achieve?"
                  className="w-full rounded-lg border border-slate-700 bg-slate-800 px-4 py-3 outline-none focus:border-purple-500"
                />
              </div>

              <div className="mb-5 grid gap-4 md:grid-cols-2">
                <div>
                  <label className="mb-2 block text-sm text-slate-300">
                    Start Date
                  </label>

                  <input
                    type="date"
                    required
                    min={new Date().toLocaleDateString("en-CA")}
                    value={sprintForm.startDate}
                    onChange={(e) =>
                      setSprintForm({
                        ...sprintForm,
                        startDate: e.target.value,
                      })
                    }
                    className="w-full rounded-lg border border-slate-700 bg-slate-800 px-4 py-3 text-white outline-none"
                  />
                </div>

                <div>
                  <label className="mb-2 block text-sm text-slate-300">
                    End Date
                  </label>

                  <input
                    type="date"
                    required
                    min={
                      sprintForm.startDate ||
                      new Date().toLocaleDateString("en-CA")
                    }
                    value={sprintForm.endDate}
                    onChange={(e) =>
                      setSprintForm({
                        ...sprintForm,
                        endDate: e.target.value,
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
                  className="rounded-lg bg-purple-600 px-5 py-2 hover:bg-purple-700 disabled:opacity-50"
                >
                  {saving
                    ? "Saving..."
                    : editingSprintId !== null
                      ? "Update Sprint"
                      : "Create Sprint"}
                </button>

                <button
                  type="button"
                  onClick={handleCancelForm}
                  className="rounded-lg bg-slate-700 px-5 py-2 hover:bg-slate-600"
                >
                  Cancel
                </button>
              </div>
            </form>
          </div>
        )}

        <div className="mb-6 flex flex-wrap items-center justify-between gap-4">
          <div>
            <h2 className="text-2xl font-semibold">Your Sprints</h2>
            <p className="mt-1 text-sm text-slate-400">
              {sprints.length} sprint(s)
            </p>
          </div>

          <button
            onClick={loadSprints}
            disabled={projectId === "" || loading}
            className="rounded-lg bg-slate-800 px-4 py-2 text-sm hover:bg-slate-700 disabled:opacity-50"
          >
            Refresh
          </button>
        </div>

        {loading ? (
          <p className="py-10 text-center text-slate-400">
            Loading sprints...
          </p>
        ) : organizationId === "" ? (
          <div className="rounded-xl border border-slate-800 bg-slate-900 p-10 text-center">
            <h3 className="text-lg font-semibold">
              No organization selected
            </h3>
            <p className="mt-2 text-slate-400">
              Select an organization to view its projects and sprints.
            </p>
          </div>
        ) : projectId === "" ? (
          <div className="rounded-xl border border-slate-800 bg-slate-900 p-10 text-center">
            <h3 className="text-lg font-semibold">No project selected</h3>
            <p className="mt-2 text-slate-400">
              Create or select a project to manage its sprints.
            </p>
          </div>
        ) : sprints.length === 0 ? (
          <div className="rounded-xl border border-slate-800 bg-slate-900 p-10 text-center">
            <h3 className="text-lg font-semibold">No sprints found</h3>
            <p className="mt-2 text-slate-400">
              Create your first sprint for this project.
            </p>
          </div>
        ) : (
          <div className="grid gap-6 md:grid-cols-2">
            {sprints.map((sprint) => {
              const tasks = sprintTasks[sprint.id] || [];
              const progress = sprintProgress[sprint.id];

              const assignedTaskIds = getAssignedTaskIds();

              const availableTasks = projectTasks.filter(
                (task) => !assignedTaskIds.includes(task.id)
              );

              const burndown = burndownData[sprint.id];

              return (
                <div
                  key={sprint.id}
                  className="rounded-xl border border-slate-800 bg-slate-900 p-6 transition hover:border-slate-600"
                >
                  <div className="mb-4 flex items-start justify-between gap-3">
                    <h3 className="text-xl font-semibold">
                      {sprint.name}
                    </h3>

                    <span
                      className={`rounded-full px-3 py-1 text-xs ${getStatusStyle(
                        sprint.status
                      )}`}
                    >
                      {sprint.status}
                    </span>
                  </div>

                  <p className="mb-5 min-h-12 text-sm text-slate-400">
                    {sprint.goal || "No sprint goal provided."}
                  </p>

                  <div className="space-y-2 text-sm text-slate-400">
                    <p>
                      <span className="text-slate-300">Start:</span>{" "}
                      {sprint.startDate}
                    </p>

                    <p>
                      <span className="text-slate-300">End:</span>{" "}
                      {sprint.endDate}
                    </p>

                    <p>
                      <span className="text-slate-300">Sprint ID:</span>{" "}
                      {sprint.id}
                    </p>
                  </div>

                  {/* SPRINT PROGRESS */}
                  <div className="mt-6 rounded-lg border border-slate-800 bg-slate-950 p-4">
                    <div className="mb-3 flex items-center justify-between">
                      <h4 className="font-semibold">Sprint Progress</h4>

                      <span className="text-sm font-semibold text-purple-400">
                        {progress?.completionPercentage ?? 0}%
                      </span>
                    </div>

                    <div className="h-2 overflow-hidden rounded-full bg-slate-800">
                      <div
                        className="h-full rounded-full bg-purple-500 transition-all"
                        style={{
                          width: `${Math.min(
                            100,
                            Math.max(
                              0,
                              progress?.completionPercentage ?? 0
                            )
                          )}%`,
                        }}
                      />
                    </div>

                    <div className="mt-3 grid grid-cols-2 gap-3 text-xs sm:grid-cols-4">
                      <div>
                        <p className="text-slate-500">Total</p>
                        <p className="mt-1 text-lg font-semibold">
                          {progress?.totalTasks ?? tasks.length}
                        </p>
                      </div>

                      <div>
                        <p className="text-slate-500">Completed</p>
                        <p className="mt-1 text-lg font-semibold text-green-400">
                          {progress?.completedTasks ?? 0}
                        </p>
                      </div>

                      <div>
                        <p className="text-slate-500">In Progress</p>
                        <p className="mt-1 text-lg font-semibold text-blue-400">
                          {progress?.inProgressTasks ?? 0}
                        </p>
                      </div>

                      <div>
                        <p className="text-slate-500">To Do</p>
                        <p className="mt-1 text-lg font-semibold text-yellow-400">
                          {progress?.todoTasks ?? 0}
                        </p>
                      </div>
                    </div>
                  </div>

                  {/* BURNDOWN CHART */}
                  <div className="mt-6 rounded-lg border border-slate-800 bg-slate-950 p-4">
                    <div className="flex flex-wrap items-center justify-between gap-3">
                      <div>
                        <h4 className="font-semibold">Sprint Burndown</h4>
                        <p className="mt-1 text-xs text-slate-500">
                          Actual versus ideal remaining tasks
                        </p>
                      </div>

                      <button
                        onClick={() => loadBurndown(sprint.id)}
                        disabled={burndownLoading === sprint.id}
                        className="rounded-lg bg-purple-600/10 px-3 py-2 text-xs text-purple-300 hover:bg-purple-600/20 disabled:opacity-50"
                      >
                        {burndownLoading === sprint.id
                          ? "Loading..."
                          : burndown
                            ? "Refresh Chart"
                            : "Load Chart"}
                      </button>
                    </div>

                    {burndown && (
                      <BurndownChart data={burndown} />
                    )}
                  </div>

                  {/* ASSIGNED TASKS */}
                  <div className="mt-6">
                    <div className="mb-3 flex items-center justify-between">
                      <h4 className="font-semibold">Sprint Tasks</h4>
                      <span className="text-xs text-slate-400">
                        {tasks.length} task(s)
                      </span>
                    </div>

                    {tasks.length === 0 ? (
                      <p className="rounded-lg bg-slate-950 p-4 text-sm text-slate-500">
                        No tasks assigned to this sprint yet.
                      </p>
                    ) : (
                      <div className="space-y-3">
                        {tasks.map((task) => (
                          <div
                            key={task.id}
                            className="rounded-lg border border-slate-800 bg-slate-950 p-3"
                          >
                            <div className="flex flex-wrap items-start justify-between gap-3">
                              <div className="min-w-0 flex-1">
                                <p className="font-medium text-white">
                                  {task.title}
                                </p>

                                <p className="mt-1 text-xs text-slate-500">
                                  Task #{task.id}
                                </p>

                                <div className="mt-2 flex flex-wrap gap-2">
                                  <span
                                    className={`rounded-full px-2 py-1 text-xs ${getTaskStatusStyle(
                                      task.status
                                    )}`}
                                  >
                                    {task.status.replace("_", " ")}
                                  </span>

                                  <span className="rounded-full bg-slate-800 px-2 py-1 text-xs text-slate-300">
                                    {task.priority}
                                  </span>
                                </div>
                              </div>

                              <button
                                onClick={() =>
                                  handleRemoveTask(sprint.id, task.id)
                                }
                                disabled={taskActionLoading === sprint.id}
                                className="rounded-lg bg-red-600/10 px-3 py-2 text-xs text-red-400 hover:bg-red-600/20 disabled:opacity-50"
                              >
                                Remove
                              </button>
                            </div>
                          </div>
                        ))}
                      </div>
                    )}
                  </div>

                  {/* ASSIGN TASK */}
                  {sprint.status !== "COMPLETED" &&
                    sprint.status !== "CANCELLED" && (
                      <div className="mt-5 rounded-lg border border-slate-800 bg-slate-950 p-4">
                        <h4 className="mb-3 font-semibold">
                          Assign Existing Task
                        </h4>

                        <select
                          value={selectedTaskIds[sprint.id] ?? ""}
                          onChange={(e) =>
                            setSelectedTaskIds((previous) => ({
                              ...previous,
                              [sprint.id]: e.target.value
                                ? Number(e.target.value)
                                : "",
                            }))
                          }
                          className="mb-3 w-full rounded-lg border border-slate-700 bg-slate-800 px-3 py-3 text-sm text-white outline-none"
                        >
                          <option value="">Select a project task</option>

                          {availableTasks.map((task) => (
                            <option key={task.id} value={task.id}>
                              {task.title} (#{task.id})
                            </option>
                          ))}
                        </select>

                        <button
                          onClick={() => handleAssignTask(sprint.id)}
                          disabled={
                            !selectedTaskIds[sprint.id] ||
                            taskActionLoading === sprint.id
                          }
                          className="w-full rounded-lg bg-purple-600 px-4 py-2 text-sm font-medium hover:bg-purple-700 disabled:cursor-not-allowed disabled:opacity-50"
                        >
                          {taskActionLoading === sprint.id
                            ? "Processing..."
                            : "+ Assign Task"}
                        </button>

                        {availableTasks.length === 0 && (
                          <p className="mt-2 text-xs text-slate-500">
                            No unassigned project tasks available.
                          </p>
                        )}
                      </div>
                    )}

                  <div className="mt-6 flex flex-wrap gap-3 border-t border-slate-800 pt-4">
                    {getActionButtons(sprint)}
                  </div>
                </div>
              );
            })}
          </div>
        )}
      </div>
    </div>
  );
}

export default Sprints;
