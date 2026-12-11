
import { useEffect, useState } from "react";
import type { FormEvent } from "react";
import { useSearchParams, useNavigate } from "react-router-dom";

import {
  getTasks,
  createTask,
  updateTask,
  deleteTask,
  getOrganizationMembers,
  searchTasks,
  getTaskComments,
  addTaskComment,
  updateTaskComment,
  deleteTaskComment,
  getTaskDependencies,
  getTaskDependents,
  addTaskDependency,
  removeTaskDependency,
  type Task,
  type TaskRequest,
  type TaskStatus,
  type TaskPriority,
  type OrganizationMember,
  type TaskSearchParams,
  type Label,
  type TaskComment,
  type TaskDependency,
} from "../api/taskApi";

import {
  getLabels,
  createLabel,
  updateLabel,
  deleteLabel,
} from "../api/labelApi";

import TaskAttachments from "../components/TaskAttachments";

const columns: { status: TaskStatus; title: string }[] = [
  { status: "TODO", title: "To Do" },
  { status: "IN_PROGRESS", title: "In Progress" },
  { status: "IN_REVIEW", title: "In Review" },
  { status: "DONE", title: "Done" },
  { status: "BLOCKED", title: "Blocked" },
];

const priorities: TaskPriority[] = ["LOW", "MEDIUM", "HIGH", "URGENT"];

const emptyTask: TaskRequest = {
  title: "",
  description: "",
  status: "TODO",
  priority: "MEDIUM",
  dueDate: null,
  assignedTo: null,
  labelIds: [],
};

const emptyLabel = {
  name: "",
  color: "#3B82F6",
};

function Tasks() {
  const [searchParams] = useSearchParams();
  const navigate = useNavigate();

  const organizationId = Number(searchParams.get("organizationId"));
  const projectId = Number(searchParams.get("projectId"));

  const [tasks, setTasks] = useState<Task[]>([]);
  const [allProjectTasks, setAllProjectTasks] = useState<Task[]>([]);
  const [members, setMembers] = useState<OrganizationMember[]>([]);
  const [labels, setLabels] = useState<Label[]>([]);

  const [loading, setLoading] = useState(true);
  const [saving, setSaving] = useState(false);
  const [error, setError] = useState("");

  const [showForm, setShowForm] = useState(false);
  const [editingTaskId, setEditingTaskId] = useState<number | null>(null);
  const [taskForm, setTaskForm] = useState<TaskRequest>(emptyTask);

  const [searchText, setSearchText] = useState("");
  const [filterStatus, setFilterStatus] = useState("");
  const [filterPriority, setFilterPriority] = useState("");
  const [filterAssignee, setFilterAssignee] = useState("");
  const [filterLabel, setFilterLabel] = useState("");
  const [filtersApplied, setFiltersApplied] = useState(false);

  const [showLabelForm, setShowLabelForm] = useState(false);
  const [editingLabelId, setEditingLabelId] = useState<number | null>(null);
  const [labelForm, setLabelForm] = useState(emptyLabel);
  const [savingLabel, setSavingLabel] = useState(false);

  // COMMENTS
  const [selectedTask, setSelectedTask] = useState<Task | null>(null);
  const [comments, setComments] = useState<TaskComment[]>([]);
  const [commentsLoading, setCommentsLoading] = useState(false);
  const [commentText, setCommentText] = useState("");
  const [editingCommentId, setEditingCommentId] = useState<number | null>(null);
  const [savingComment, setSavingComment] = useState(false);
  const [commentError, setCommentError] = useState("");

  // ATTACHMENTS
  const [attachmentTask, setAttachmentTask] = useState<Task | null>(null);

  // DEPENDENCIES
  const [dependencyTask, setDependencyTask] = useState<Task | null>(null);
  const [dependencies, setDependencies] = useState<TaskDependency[]>([]);
  const [dependents, setDependents] = useState<TaskDependency[]>([]);
  const [dependencyLoading, setDependencyLoading] = useState(false);
  const [dependencySaving, setDependencySaving] = useState(false);
  const [dependencyError, setDependencyError] = useState("");
  const [selectedPrerequisite, setSelectedPrerequisite] = useState("");

  const validIds =
    Number.isInteger(organizationId) &&
    organizationId > 0 &&
    Number.isInteger(projectId) &&
    projectId > 0;

  useEffect(() => {
    if (!validIds) {
      setLoading(false);
      return;
    }

    loadBoard();
  }, [organizationId, projectId]);

  const loadBoard = async () => {
    try {
      setLoading(true);
      setError("");

      const [taskData, memberData, labelData] = await Promise.all([
        getTasks(organizationId, projectId),
        getOrganizationMembers(organizationId),
        getLabels(organizationId, projectId),
      ]);

      setTasks(taskData);
      setAllProjectTasks(taskData);
      setMembers(memberData);
      setLabels(labelData);
      setFiltersApplied(false);
    } catch (err) {
      console.error("Failed to load task board:", err);
      setError("Unable to load tasks or labels. Please try again.");
    } finally {
      setLoading(false);
    }
  };

  const handleSearch = async (e?: FormEvent<HTMLFormElement>) => {
    e?.preventDefault();

    try {
      setLoading(true);
      setError("");

      const params: TaskSearchParams = {
        page: 0,
        size: 100,
        sortBy: "createdAt",
        direction: "desc",
      };

      if (searchText.trim()) params.search = searchText.trim();
      if (filterStatus) params.status = filterStatus as TaskStatus;
      if (filterPriority) params.priority = filterPriority as TaskPriority;

      if (filterAssignee === "unassigned") {
        params.unassigned = true;
      } else if (filterAssignee) {
        params.assigneeId = Number(filterAssignee);
      }

      if (filterLabel) params.labelId = Number(filterLabel);

      const result = await searchTasks(organizationId, projectId, params);
      const resultTasks = Array.isArray(result) ? result : result.content;

      setTasks(resultTasks ?? []);
      setFiltersApplied(true);
    } catch (err) {
      console.error("Failed to search tasks:", err);
      setError("Unable to search tasks. Please try again.");
    } finally {
      setLoading(false);
    }
  };

  const clearFilters = async () => {
    setSearchText("");
    setFilterStatus("");
    setFilterPriority("");
    setFilterAssignee("");
    setFilterLabel("");

    try {
      setLoading(true);
      setError("");

      const [taskData, memberData, labelData] = await Promise.all([
        getTasks(organizationId, projectId),
        getOrganizationMembers(organizationId),
        getLabels(organizationId, projectId),
      ]);

      setTasks(taskData);
      setAllProjectTasks(taskData);
      setMembers(memberData);
      setLabels(labelData);
      setFiltersApplied(false);
    } catch (err) {
      console.error("Failed to reset task filters:", err);
      setError("Unable to reload tasks.");
    } finally {
      setLoading(false);
    }
  };

  const openCreateForm = (status: TaskStatus) => {
    setEditingTaskId(null);
    setTaskForm({ ...emptyTask, status, labelIds: [] });
    setShowForm(true);
  };

  const openEditForm = (task: Task) => {
    setEditingTaskId(task.id);
    setTaskForm({
      title: task.title,
      description: task.description || "",
      status: task.status,
      priority: task.priority,
      dueDate: task.dueDate || null,
      assignedTo: task.assignedTo ?? null,
      labelIds: (task.labels || []).map((label) => label.id),
    });
    setShowForm(true);
  };

  const handleSaveTask = async (e: FormEvent<HTMLFormElement>) => {
    e.preventDefault();

    try {
      setSaving(true);
      setError("");

      const request: TaskRequest = {
        ...taskForm,
        title: taskForm.title.trim(),
        description: taskForm.description.trim(),
        dueDate: taskForm.dueDate || null,
        assignedTo: taskForm.assignedTo || null,
        labelIds: taskForm.labelIds ?? [],
      };

      if (editingTaskId !== null) {
        await updateTask(organizationId, projectId, editingTaskId, request);
      } else {
        await createTask(organizationId, projectId, request);
      }

      setShowForm(false);
      setEditingTaskId(null);
      setTaskForm(emptyTask);

      if (filtersApplied) {
        await loadBoard();
      } else {
        await loadBoard();
      }
    } catch (err) {
      console.error("Failed to save task:", err);
      setError("Unable to save task. Please check the details.");
    } finally {
      setSaving(false);
    }
  };

  const closeComments = () => {
    setSelectedTask(null);
    setComments([]);
    setCommentText("");
    setEditingCommentId(null);
    setCommentError("");
  };

  const handleDeleteTask = async (taskId: number) => {
    if (!window.confirm("Are you sure you want to delete this task?")) return;

    try {
      setError("");
      await deleteTask(organizationId, projectId, taskId);

      if (selectedTask?.id === taskId) closeComments();
      if (attachmentTask?.id === taskId) setAttachmentTask(null);
      if (dependencyTask?.id === taskId) closeDependencies();

      await loadBoard();
    } catch (err) {
      console.error("Failed to delete task:", err);
      setError("Unable to delete task.");
    }
  };

  const handleCancel = () => {
    setShowForm(false);
    setEditingTaskId(null);
    setTaskForm(emptyTask);
  };

  const toggleTaskLabel = (labelId: number) => {
    const currentIds = taskForm.labelIds ?? [];
    const updatedIds = currentIds.includes(labelId)
      ? currentIds.filter((id) => id !== labelId)
      : [...currentIds, labelId];

    setTaskForm({ ...taskForm, labelIds: updatedIds });
  };

  const openCreateLabelForm = () => {
    setEditingLabelId(null);
    setLabelForm(emptyLabel);
    setShowLabelForm(true);
  };

  const openEditLabelForm = (label: Label) => {
    setEditingLabelId(label.id);
    setLabelForm({ name: label.name, color: label.color });
    setShowLabelForm(true);
  };

  const handleSaveLabel = async (e: FormEvent<HTMLFormElement>) => {
    e.preventDefault();

    try {
      setSavingLabel(true);
      setError("");

      const request = {
        name: labelForm.name.trim(),
        color: labelForm.color,
      };

      if (!request.name) {
        setError("Label name is required.");
        return;
      }

      if (editingLabelId !== null) {
        await updateLabel(organizationId, projectId, editingLabelId, request);
      } else {
        await createLabel(organizationId, projectId, request);
      }

      const updatedLabels = await getLabels(organizationId, projectId);
      setLabels(updatedLabels);
      setShowLabelForm(false);
      setEditingLabelId(null);
      setLabelForm(emptyLabel);
    } catch (err) {
      console.error("Failed to save label:", err);
      setError("Unable to save label. Check whether its name already exists.");
    } finally {
      setSavingLabel(false);
    }
  };

  const handleDeleteLabel = async (labelId: number) => {
    if (
      !window.confirm(
        "Delete this label? It will also be removed from associated tasks."
      )
    ) {
      return;
    }

    try {
      setError("");
      await deleteLabel(organizationId, projectId, labelId);

      setLabels((current) => current.filter((label) => label.id !== labelId));
      setTaskForm((current) => ({
        ...current,
        labelIds: (current.labelIds ?? []).filter((id) => id !== labelId),
      }));

      if (filterLabel === String(labelId)) setFilterLabel("");

      await loadBoard();
    } catch (err) {
      console.error("Failed to delete label:", err);
      setError("Unable to delete label.");
    }
  };

  // COMMENTS
  const openComments = async (task: Task) => {
    setSelectedTask(task);
    setComments([]);
    setCommentText("");
    setEditingCommentId(null);
    setCommentError("");

    try {
      setCommentsLoading(true);
      const data = await getTaskComments(organizationId, projectId, task.id);
      setComments(data);
    } catch (err) {
      console.error("Failed to load comments:", err);
      setCommentError("Unable to load comments. Please try again.");
    } finally {
      setCommentsLoading(false);
    }
  };

  const handleSaveComment = async (e: FormEvent<HTMLFormElement>) => {
    e.preventDefault();

    if (!selectedTask || !commentText.trim()) {
      setCommentError("Please enter a comment.");
      return;
    }

    try {
      setSavingComment(true);
      setCommentError("");

      if (editingCommentId !== null) {
        const updated = await updateTaskComment(
          organizationId,
          projectId,
          selectedTask.id,
          editingCommentId,
          { content: commentText.trim() }
        );

        setComments((current) =>
          current.map((comment) =>
            comment.id === editingCommentId ? updated : comment
          )
        );
      } else {
        const created = await addTaskComment(
          organizationId,
          projectId,
          selectedTask.id,
          { content: commentText.trim() }
        );

        setComments((current) => [...current, created]);
      }

      setCommentText("");
      setEditingCommentId(null);
    } catch (err) {
      console.error("Failed to save comment:", err);
      setCommentError(
        "Unable to save comment. You may only edit your own comments."
      );
    } finally {
      setSavingComment(false);
    }
  };

  const startEditComment = (comment: TaskComment) => {
    setEditingCommentId(comment.id);
    setCommentText(comment.content);
    setCommentError("");
  };

  const handleDeleteComment = async (commentId: number) => {
    if (!selectedTask) return;

    if (!window.confirm("Are you sure you want to delete this comment?")) {
      return;
    }

    try {
      setCommentError("");

      await deleteTaskComment(
        organizationId,
        projectId,
        selectedTask.id,
        commentId
      );

      setComments((current) =>
        current.filter((comment) => comment.id !== commentId)
      );

      if (editingCommentId === commentId) {
        setEditingCommentId(null);
        setCommentText("");
      }
    } catch (err) {
      console.error("Failed to delete comment:", err);
      setCommentError(
        "Unable to delete comment. You may only delete your own comments."
      );
    }
  };

  // TASK DEPENDENCIES
  const loadDependencies = async (task: Task) => {
    const [prerequisites, taskDependents] = await Promise.all([
      getTaskDependencies(organizationId, projectId, task.id),
      getTaskDependents(organizationId, projectId, task.id),
    ]);

    setDependencies(prerequisites);
    setDependents(taskDependents);
  };

  const openDependencies = async (task: Task) => {
    setDependencyTask(task);
    setDependencies([]);
    setDependents([]);
    setDependencyError("");
    setSelectedPrerequisite("");

    try {
      setDependencyLoading(true);

      // Refresh the complete task list before opening the dropdown.
      const allTasks = await getTasks(organizationId, projectId);
      setAllProjectTasks(allTasks);

      await loadDependencies(task);
    } catch (err) {
      console.error("Failed to load dependencies:", err);
      setDependencyError("Unable to load task dependencies or project tasks.");
    } finally {
      setDependencyLoading(false);
    }
  };

  const closeDependencies = () => {
    setDependencyTask(null);
    setDependencies([]);
    setDependents([]);
    setDependencyError("");
    setSelectedPrerequisite("");
  };

  const handleAddDependency = async () => {
    if (!dependencyTask || !selectedPrerequisite) return;

    try {
      setDependencySaving(true);
      setDependencyError("");

      await addTaskDependency(
        organizationId,
        projectId,
        dependencyTask.id,
        Number(selectedPrerequisite)
      );

      setSelectedPrerequisite("");
      await loadDependencies(dependencyTask);
    } catch (err) {
      console.error("Failed to add dependency:", err);
      setDependencyError(
        "Unable to add dependency. Check for circular or duplicate dependencies."
      );
    } finally {
      setDependencySaving(false);
    }
  };

  const handleRemoveDependency = async (dependsOnTaskId: number) => {
    if (!dependencyTask) return;

    if (!window.confirm("Remove this task dependency?")) return;

    try {
      setDependencySaving(true);
      setDependencyError("");

      await removeTaskDependency(
        organizationId,
        projectId,
        dependencyTask.id,
        dependsOnTaskId
      );

      await loadDependencies(dependencyTask);
    } catch (err) {
      console.error("Failed to remove dependency:", err);
      setDependencyError("Unable to remove this dependency.");
    } finally {
      setDependencySaving(false);
    }
  };

  const getAvailablePrerequisites = () => {
    if (!dependencyTask) return [];

    return allProjectTasks.filter(
      (task) =>
        task.id !== dependencyTask.id &&
        !dependencies.some(
          (dependency) => dependency.dependsOnTaskId === task.id
        )
    );
  };

  const getPriorityColor = (priority: TaskPriority) => {
    switch (priority) {
      case "URGENT":
        return "bg-red-500/10 text-red-400";
      case "HIGH":
        return "bg-orange-500/10 text-orange-400";
      case "MEDIUM":
        return "bg-yellow-500/10 text-yellow-400";
      default:
        return "bg-green-500/10 text-green-400";
    }
  };

  const formatCommentDate = (date: string) =>
    new Date(date).toLocaleString();

  const today = new Date().toISOString().split("T")[0];

  if (!validIds) {
    return (
      <div className="min-h-screen bg-slate-950 p-8 text-white">
        <h1 className="text-2xl font-bold">Tasks</h1>
        <p className="mt-3 text-slate-400">
          Organization or project information is missing.
        </p>
        <button
          onClick={() => navigate("/projects")}
          className="mt-5 rounded-lg bg-blue-600 px-5 py-2"
        >
          Back to Projects
        </button>
      </div>
    );
  }

  return (
    <div className="min-h-screen bg-slate-950 p-6 text-white">
      <div className="mx-auto max-w-[1600px]">
        <div className="mb-8 flex flex-wrap items-center justify-between gap-4">
          <div>
            <button
              onClick={() => navigate("/projects")}
              className="mb-3 text-sm text-blue-400 hover:text-blue-300"
            >
              ← Back to Projects
            </button>
            <h1 className="text-3xl font-bold">Task Board</h1>
            <p className="mt-2 text-slate-400">
              Manage your project tasks using the Kanban board.
            </p>
          </div>

          <div className="flex flex-wrap gap-3">
            <button
              onClick={openCreateLabelForm}
              className="rounded-lg border border-slate-700 px-5 py-3 font-medium hover:bg-slate-800"
            >
              + Manage Labels
            </button>
            <button
              onClick={() => openCreateForm("TODO")}
              className="rounded-lg bg-blue-600 px-5 py-3 font-medium hover:bg-blue-700"
            >
              + Create Task
            </button>
          </div>
        </div>

        {error && (
          <div className="mb-5 rounded-lg border border-red-500/30 bg-red-500/10 p-4 text-red-400">
            {error}
          </div>
        )}

        {/* LABEL MANAGER */}
        <div className="mb-8 rounded-xl border border-slate-800 bg-slate-900 p-5">
          <div className="mb-4 flex flex-wrap items-center justify-between gap-3">
            <h2 className="text-lg font-semibold">Project Labels</h2>
            <button
              onClick={openCreateLabelForm}
              className="rounded-lg bg-blue-600 px-4 py-2 text-sm hover:bg-blue-700"
            >
              + Create Label
            </button>
          </div>

          {labels.length === 0 ? (
            <p className="text-sm text-slate-400">No labels created yet.</p>
          ) : (
            <div className="flex flex-wrap gap-3">
              {labels.map((label) => (
                <div
                  key={label.id}
                  className="flex items-center gap-2 rounded-lg border border-slate-700 bg-slate-950 px-3 py-2"
                >
                  <span
                    className="h-3 w-3 rounded-full"
                    style={{ backgroundColor: label.color }}
                  />
                  <span className="text-sm">{label.name}</span>
                  <button
                    onClick={() => openEditLabelForm(label)}
                    className="ml-2 text-xs text-blue-400 hover:text-blue-300"
                  >
                    Edit
                  </button>
                  <button
                    onClick={() => handleDeleteLabel(label.id)}
                    className="text-xs text-red-400 hover:text-red-300"
                  >
                    Delete
                  </button>
                </div>
              ))}
            </div>
          )}
        </div>

        {/* LABEL FORM */}
        {showLabelForm && (
          <div className="mb-8 rounded-xl border border-slate-800 bg-slate-900 p-6">
            <h2 className="mb-5 text-xl font-semibold">
              {editingLabelId !== null ? "Edit Label" : "Create Label"}
            </h2>
            <form onSubmit={handleSaveLabel}>
              <div className="mb-4">
                <label className="mb-2 block text-sm text-slate-300">
                  Label Name
                </label>
                <input
                  required
                  maxLength={50}
                  value={labelForm.name}
                  onChange={(e) =>
                    setLabelForm({ ...labelForm, name: e.target.value })
                  }
                  placeholder="Example: Bug, Feature, Backend"
                  className="w-full rounded-lg border border-slate-700 bg-slate-800 px-4 py-3"
                />
              </div>
              <div className="mb-5">
                <label className="mb-2 block text-sm text-slate-300">
                  Label Color
                </label>
                <input
                  type="color"
                  value={labelForm.color}
                  onChange={(e) =>
                    setLabelForm({ ...labelForm, color: e.target.value })
                  }
                  className="h-12 w-20 cursor-pointer rounded border border-slate-700 bg-slate-800"
                />
              </div>
              <div className="flex flex-wrap gap-3">
                <button
                  type="submit"
                  disabled={savingLabel}
                  className="rounded-lg bg-blue-600 px-5 py-2 hover:bg-blue-700 disabled:opacity-50"
                >
                  {savingLabel ? "Saving..." : "Save Label"}
                </button>
                <button
                  type="button"
                  onClick={() => setShowLabelForm(false)}
                  className="rounded-lg bg-slate-700 px-5 py-2 hover:bg-slate-600"
                >
                  Cancel
                </button>
              </div>
            </form>
          </div>
        )}

        {/* SEARCH AND FILTERS */}
        <form
          onSubmit={handleSearch}
          className="mb-8 rounded-xl border border-slate-800 bg-slate-900 p-5"
        >
          <h2 className="mb-4 text-lg font-semibold">
            Search and Filter Tasks
          </h2>
          <div className="grid gap-4 md:grid-cols-2 xl:grid-cols-5">
            <div>
              <label className="mb-2 block text-sm text-slate-300">
                Search by title
              </label>
              <input
                type="text"
                value={searchText}
                onChange={(e) => setSearchText(e.target.value)}
                placeholder="Enter task title..."
                className="w-full rounded-lg border border-slate-700 bg-slate-800 px-4 py-3 outline-none focus:border-blue-500"
              />
            </div>
            <div>
              <label className="mb-2 block text-sm text-slate-300">
                Filter by status
              </label>
              <select
                value={filterStatus}
                onChange={(e) => setFilterStatus(e.target.value)}
                className="w-full rounded-lg border border-slate-700 bg-slate-800 px-4 py-3"
              >
                <option value="">All Statuses</option>
                {columns.map((column) => (
                  <option key={column.status} value={column.status}>
                    {column.title}
                  </option>
                ))}
              </select>
            </div>
            <div>
              <label className="mb-2 block text-sm text-slate-300">
                Filter by priority
              </label>
              <select
                value={filterPriority}
                onChange={(e) => setFilterPriority(e.target.value)}
                className="w-full rounded-lg border border-slate-700 bg-slate-800 px-4 py-3"
              >
                <option value="">All Priorities</option>
                {priorities.map((priority) => (
                  <option key={priority} value={priority}>
                    {priority}
                  </option>
                ))}
              </select>
            </div>
            <div>
              <label className="mb-2 block text-sm text-slate-300">
                Filter by assigned member
              </label>
              <select
                value={filterAssignee}
                onChange={(e) => setFilterAssignee(e.target.value)}
                className="w-full rounded-lg border border-slate-700 bg-slate-800 px-4 py-3"
              >
                <option value="">All Members</option>
                <option value="unassigned">Unassigned</option>
                {members.map((member) => (
                  <option key={member.userId} value={member.userId}>
                    {member.fullName}
                  </option>
                ))}
              </select>
            </div>
            <div>
              <label className="mb-2 block text-sm text-slate-300">
                Filter by label
              </label>
              <select
                value={filterLabel}
                onChange={(e) => setFilterLabel(e.target.value)}
                className="w-full rounded-lg border border-slate-700 bg-slate-800 px-4 py-3"
              >
                <option value="">All Labels</option>
                {labels.map((label) => (
                  <option key={label.id} value={label.id}>
                    {label.name}
                  </option>
                ))}
              </select>
            </div>
          </div>
          <div className="mt-5 flex flex-wrap gap-3">
            <button
              type="submit"
              className="rounded-lg bg-blue-600 px-5 py-2 font-medium hover:bg-blue-700"
            >
              Search Tasks
            </button>
            <button
              type="button"
              onClick={clearFilters}
              className="rounded-lg bg-slate-700 px-5 py-2 hover:bg-slate-600"
            >
              Clear Filters
            </button>
          </div>
        </form>

        {/* TASK FORM */}
        {showForm && (
          <div className="mb-8 rounded-xl border border-slate-800 bg-slate-900 p-6">
            <h2 className="mb-5 text-xl font-semibold">
              {editingTaskId !== null ? "Edit Task" : "Create Task"}
            </h2>
            <form onSubmit={handleSaveTask}>
              <div className="mb-4">
                <label className="mb-2 block text-sm text-slate-300">
                  Task Title
                </label>
                <input
                  required
                  maxLength={150}
                  value={taskForm.title}
                  onChange={(e) =>
                    setTaskForm({ ...taskForm, title: e.target.value })
                  }
                  placeholder="Enter task title"
                  className="w-full rounded-lg border border-slate-700 bg-slate-800 px-4 py-3 outline-none focus:border-blue-500"
                />
              </div>
              <div className="mb-4">
                <label className="mb-2 block text-sm text-slate-300">
                  Description
                </label>
                <textarea
                  maxLength={2000}
                  rows={3}
                  value={taskForm.description}
                  onChange={(e) =>
                    setTaskForm({ ...taskForm, description: e.target.value })
                  }
                  placeholder="Describe this task"
                  className="w-full rounded-lg border border-slate-700 bg-slate-800 px-4 py-3 outline-none focus:border-blue-500"
                />
              </div>
              <div className="mb-4 grid gap-4 md:grid-cols-2">
                <div>
                  <label className="mb-2 block text-sm text-slate-300">
                    Status
                  </label>
                  <select
                    value={taskForm.status}
                    onChange={(e) =>
                      setTaskForm({
                        ...taskForm,
                        status: e.target.value as TaskStatus,
                      })
                    }
                    className="w-full rounded-lg border border-slate-700 bg-slate-800 px-4 py-3"
                  >
                    {columns.map((column) => (
                      <option key={column.status} value={column.status}>
                        {column.title}
                      </option>
                    ))}
                  </select>
                </div>
                <div>
                  <label className="mb-2 block text-sm text-slate-300">
                    Priority
                  </label>
                  <select
                    value={taskForm.priority}
                    onChange={(e) =>
                      setTaskForm({
                        ...taskForm,
                        priority: e.target.value as TaskPriority,
                      })
                    }
                    className="w-full rounded-lg border border-slate-700 bg-slate-800 px-4 py-3"
                  >
                    {priorities.map((priority) => (
                      <option key={priority} value={priority}>
                        {priority}
                      </option>
                    ))}
                  </select>
                </div>
              </div>
              <div className="mb-4 grid gap-4 md:grid-cols-2">
                <div>
                  <label className="mb-2 block text-sm text-slate-300">
                    Due Date
                  </label>
                  <input
                    type="date"
                    min={today}
                    value={taskForm.dueDate || ""}
                    onChange={(e) =>
                      setTaskForm({
                        ...taskForm,
                        dueDate: e.target.value || null,
                      })
                    }
                    className="w-full rounded-lg border border-slate-700 bg-slate-800 px-4 py-3 text-white"
                  />
                </div>
                <div>
                  <label className="mb-2 block text-sm text-slate-300">
                    Assign To
                  </label>
                  <select
                    value={taskForm.assignedTo ?? ""}
                    onChange={(e) =>
                      setTaskForm({
                        ...taskForm,
                        assignedTo: e.target.value
                          ? Number(e.target.value)
                          : null,
                      })
                    }
                    className="w-full rounded-lg border border-slate-700 bg-slate-800 px-4 py-3"
                  >
                    <option value="">Unassigned</option>
                    {members.map((member) => (
                      <option key={member.userId} value={member.userId}>
                        {member.fullName} ({member.email})
                      </option>
                    ))}
                  </select>
                </div>
              </div>

              <div className="mb-6">
                <label className="mb-3 block text-sm text-slate-300">
                  Select Labels
                </label>
                {labels.length === 0 ? (
                  <p className="text-sm text-slate-500">
                    No labels available. Create a project label first.
                  </p>
                ) : (
                  <div className="flex flex-wrap gap-3">
                    {labels.map((label) => {
                      const selected = (taskForm.labelIds ?? []).includes(
                        label.id
                      );

                      return (
                        <label
                          key={label.id}
                          className={`flex cursor-pointer items-center gap-2 rounded-lg border px-3 py-2 text-sm ${
                            selected
                              ? "border-blue-500 bg-blue-500/10"
                              : "border-slate-700 bg-slate-800"
                          }`}
                        >
                          <input
                            type="checkbox"
                            checked={selected}
                            onChange={() => toggleTaskLabel(label.id)}
                            className="accent-blue-500"
                          />
                          <span
                            className="h-3 w-3 rounded-full"
                            style={{ backgroundColor: label.color }}
                          />
                          {label.name}
                        </label>
                      );
                    })}
                  </div>
                )}
              </div>
              <div className="flex flex-wrap gap-3">
                <button
                  type="submit"
                  disabled={saving}
                  className="rounded-lg bg-blue-600 px-5 py-2 hover:bg-blue-700 disabled:opacity-50"
                >
                  {saving
                    ? "Saving..."
                    : editingTaskId !== null
                      ? "Update Task"
                      : "Create Task"}
                </button>
                <button
                  type="button"
                  onClick={handleCancel}
                  className="rounded-lg bg-slate-700 px-5 py-2 hover:bg-slate-600"
                >
                  Cancel
                </button>
              </div>
            </form>
          </div>
        )}

        {/* KANBAN BOARD */}
        {loading ? (
          <div className="py-16 text-center text-slate-400">
            Loading task board...
          </div>
        ) : (
          <>
            {filtersApplied && (
              <p className="mb-4 text-sm text-slate-400">
                Showing {tasks.length} matching task(s).
              </p>
            )}
            <div className="grid grid-cols-1 gap-5 md:grid-cols-2 xl:grid-cols-5">
              {columns.map((column) => {
                const columnTasks = tasks.filter(
                  (task) => task.status === column.status
                );

                return (
                  <div
                    key={column.status}
                    className="min-h-[350px] rounded-xl border border-slate-800 bg-slate-900 p-4"
                  >
                    <div className="mb-4 flex items-center justify-between">
                      <h2 className="font-semibold">{column.title}</h2>
                      <span className="rounded-full bg-slate-800 px-3 py-1 text-xs text-slate-300">
                        {columnTasks.length}
                      </span>
                    </div>
                    <button
                      onClick={() => openCreateForm(column.status)}
                      className="mb-4 w-full rounded-lg border border-dashed border-slate-700 py-2 text-sm text-slate-400 hover:border-blue-500 hover:text-blue-400"
                    >
                      + Add Task
                    </button>
                    <div className="space-y-3">
                      {columnTasks.map((task) => (
                        <div
                          key={task.id}
                          className="rounded-lg border border-slate-800 bg-slate-950 p-4"
                        >
                          <div className="mb-3 flex flex-wrap items-center justify-between gap-2">
                            <span
                              className={`rounded-full px-2 py-1 text-xs ${getPriorityColor(
                                task.priority
                              )}`}
                            >
                              {task.priority}
                            </span>
                          </div>
                          <h3 className="font-medium">{task.title}</h3>
                          {task.description && (
                            <p className="mt-2 text-sm text-slate-400">
                              {task.description}
                            </p>
                          )}
                          {task.labels && task.labels.length > 0 && (
                            <div className="mt-3 flex flex-wrap gap-2">
                              {task.labels.map((label) => (
                                <span
                                  key={label.id}
                                  className="rounded-full px-2 py-1 text-xs font-medium"
                                  style={{
                                    backgroundColor: `${label.color}25`,
                                    color: label.color,
                                    border: `1px solid ${label.color}60`,
                                  }}
                                >
                                  {label.name}
                                </span>
                              ))}
                            </div>
                          )}
                          <div className="mt-4 space-y-2 text-xs text-slate-400">
                            <p>
                              Assigned: {task.assignedToName || "Unassigned"}
                            </p>
                            <p>Due: {task.dueDate || "No due date"}</p>
                          </div>
                          <div className="mt-4 flex flex-wrap gap-2 border-t border-slate-800 pt-3">
                            <button
                              onClick={() => openEditForm(task)}
                              className="rounded-md bg-blue-500/10 px-3 py-2 text-xs text-blue-400 hover:bg-blue-500/20"
                            >
                              Edit
                            </button>
                            <button
                              onClick={() => handleDeleteTask(task.id)}
                              className="rounded-md bg-red-500/10 px-3 py-2 text-xs text-red-400 hover:bg-red-500/20"
                            >
                              Delete
                            </button>
                            <button
                              onClick={() => openComments(task)}
                              className="rounded-md bg-purple-500/10 px-3 py-2 text-xs text-purple-400 hover:bg-purple-500/20"
                            >
                              Comments
                            </button>
                            <button
                              onClick={() => setAttachmentTask(task)}
                              className="rounded-md bg-emerald-500/10 px-3 py-2 text-xs text-emerald-400 hover:bg-emerald-500/20"
                            >
                              Attachments
                            </button>
                            <button
                              onClick={() => openDependencies(task)}
                              className="rounded-md bg-amber-500/10 px-3 py-2 text-xs text-amber-300 hover:bg-amber-500/20"
                            >
                              Dependencies
                            </button>
                          </div>
                        </div>
                      ))}
                      {columnTasks.length === 0 && (
                        <p className="py-5 text-center text-xs text-slate-600">
                          No tasks here yet.
                        </p>
                      )}
                    </div>
                  </div>
                );
              })}
            </div>
          </>
        )}
      </div>

      {/* DEPENDENCIES MODAL */}
      {dependencyTask && (
        <div className="fixed inset-0 z-50 flex items-center justify-center bg-black/70 p-4">
          <div className="max-h-[90vh] w-full max-w-2xl overflow-y-auto rounded-2xl border border-slate-700 bg-slate-900 p-6 shadow-2xl">
            <div className="mb-5 flex items-start justify-between gap-4">
              <div>
                <h2 className="text-xl font-bold">Task Dependencies</h2>
                <p className="mt-1 text-sm text-slate-400">
                  {dependencyTask.title}
                </p>
              </div>
              <button
                onClick={closeDependencies}
                className="rounded-lg px-3 py-1 text-xl text-slate-400 hover:bg-slate-800 hover:text-white"
                aria-label="Close dependencies"
              >
                ×
              </button>
            </div>

            {dependencyError && (
              <div className="mb-4 rounded-lg border border-red-500/30 bg-red-500/10 p-3 text-sm text-red-400">
                {dependencyError}
              </div>
            )}

            {dependencyLoading ? (
              <p className="py-8 text-center text-slate-400">
                Loading dependencies...
              </p>
            ) : (
              <>
                <div className="mb-6 rounded-xl border border-slate-800 bg-slate-950 p-4">
                  <h3 className="mb-3 font-semibold">
                    Add prerequisite task
                  </h3>
                  <p className="mb-3 text-sm text-slate-400">
                    Select a task that must be completed before this task can
                    proceed.
                  </p>

                  <div className="flex flex-col gap-3 sm:flex-row">
                    <select
                      value={selectedPrerequisite}
                      onChange={(e) =>
                        setSelectedPrerequisite(e.target.value)
                      }
                      className="min-w-0 flex-1 rounded-lg border border-slate-700 bg-slate-800 px-4 py-3"
                    >
                      <option value="">
                        Select a prerequisite task
                      </option>

                      {getAvailablePrerequisites().map((task) => (
                        <option key={task.id} value={task.id}>
                          {task.title} ({task.status})
                        </option>
                      ))}
                    </select>

                    <button
                      onClick={handleAddDependency}
                      disabled={!selectedPrerequisite || dependencySaving}
                      className="rounded-lg bg-blue-600 px-5 py-3 font-medium hover:bg-blue-700 disabled:cursor-not-allowed disabled:opacity-50"
                    >
                      {dependencySaving ? "Adding..." : "Add Dependency"}
                    </button>
                  </div>

                  {getAvailablePrerequisites().length === 0 && (
                    <p className="mt-3 text-sm text-amber-400">
                      No available prerequisite tasks. Create another task in
                      this project first, or remove an existing dependency.
                    </p>
                  )}
                </div>

                <div className="mb-6">
                  <h3 className="mb-3 font-semibold">
                    Prerequisites ({dependencies.length})
                  </h3>

                  {dependencies.length === 0 ? (
                    <p className="rounded-lg border border-slate-800 bg-slate-950 p-4 text-sm text-slate-500">
                      No prerequisite tasks. This task has no dependencies.
                    </p>
                  ) : (
                    <div className="space-y-3">
                      {dependencies.map((dependency) => (
                        <div
                          key={dependency.dependencyId}
                          className="flex flex-wrap items-center justify-between gap-3 rounded-lg border border-slate-800 bg-slate-950 p-4"
                        >
                          <div>
                            <p className="font-medium">
                              {dependency.dependsOnTaskTitle}
                            </p>
                            <p className="mt-1 text-xs text-slate-400">
                              Status: {dependency.dependsOnTaskStatus}
                            </p>
                          </div>
                          <div className="flex items-center gap-3">
                            <span
                              className={`rounded-full px-2 py-1 text-xs ${
                                dependency.dependsOnTaskStatus === "DONE"
                                  ? "bg-green-500/10 text-green-400"
                                  : "bg-amber-500/10 text-amber-300"
                              }`}
                            >
                              {dependency.dependsOnTaskStatus}
                            </span>
                            <button
                              onClick={() =>
                                handleRemoveDependency(
                                  dependency.dependsOnTaskId
                                )
                              }
                              disabled={dependencySaving}
                              className="rounded-md bg-red-500/10 px-3 py-2 text-xs text-red-400 hover:bg-red-500/20 disabled:opacity-50"
                            >
                              Remove
                            </button>
                          </div>
                        </div>
                      ))}
                    </div>
                  )}
                </div>

                <div>
                  <h3 className="mb-3 font-semibold">
                    Tasks depending on this task ({dependents.length})
                  </h3>

                  {dependents.length === 0 ? (
                    <p className="rounded-lg border border-slate-800 bg-slate-950 p-4 text-sm text-slate-500">
                      No other tasks currently depend on this task.
                    </p>
                  ) : (
                    <div className="space-y-3">
                      {dependents.map((dependency) => (
                        <div
                          key={dependency.dependencyId}
                          className="rounded-lg border border-slate-800 bg-slate-950 p-4"
                        >
                          <p className="font-medium">
                            {dependency.taskTitle}
                          </p>
                          <p className="mt-1 text-xs text-slate-400">
                            This task requires {dependency.dependsOnTaskTitle}.
                          </p>
                        </div>
                      ))}
                    </div>
                  )}
                </div>
              </>
            )}

            <div className="mt-6 flex justify-end border-t border-slate-800 pt-4">
              <button
                onClick={closeDependencies}
                className="rounded-lg bg-slate-700 px-5 py-2 text-sm hover:bg-slate-600"
              >
                Close
              </button>
            </div>
          </div>
        </div>
      )}

      {/* COMMENTS MODAL */}
      {selectedTask && (
        <div className="fixed inset-0 z-50 flex items-center justify-center bg-black/70 p-4">
          <div className="max-h-[90vh] w-full max-w-2xl overflow-y-auto rounded-2xl border border-slate-700 bg-slate-900 p-6 shadow-2xl">
            <div className="mb-5 flex items-start justify-between gap-4">
              <div>
                <h2 className="text-xl font-bold">Task Comments</h2>
                <p className="mt-1 text-sm text-slate-400">
                  {selectedTask.title}
                </p>
              </div>
              <button
                onClick={closeComments}
                className="rounded-lg px-3 py-1 text-xl text-slate-400 hover:bg-slate-800 hover:text-white"
                aria-label="Close comments"
              >
                ×
              </button>
            </div>

            {commentError && (
              <div className="mb-4 rounded-lg border border-red-500/30 bg-red-500/10 p-3 text-sm text-red-400">
                {commentError}
              </div>
            )}

            <form onSubmit={handleSaveComment} className="mb-6">
              <label className="mb-2 block text-sm font-medium text-slate-300">
                {editingCommentId !== null
                  ? "Edit Comment"
                  : "Write a Comment"}
              </label>
              <textarea
                required
                maxLength={2000}
                rows={3}
                value={commentText}
                onChange={(e) => setCommentText(e.target.value)}
                placeholder="Share your thoughts about this task..."
                className="w-full resize-y rounded-lg border border-slate-700 bg-slate-950 px-4 py-3 outline-none focus:border-blue-500"
              />
              <div className="mt-2 flex flex-wrap items-center justify-between gap-3">
                <span className="text-xs text-slate-500">
                  {commentText.length}/2000 characters
                </span>
                <div className="flex gap-2">
                  {editingCommentId !== null && (
                    <button
                      type="button"
                      onClick={() => {
                        setEditingCommentId(null);
                        setCommentText("");
                        setCommentError("");
                      }}
                      className="rounded-lg bg-slate-700 px-4 py-2 text-sm hover:bg-slate-600"
                    >
                      Cancel Edit
                    </button>
                  )}
                  <button
                    type="submit"
                    disabled={savingComment || !commentText.trim()}
                    className="rounded-lg bg-blue-600 px-5 py-2 text-sm font-medium hover:bg-blue-700 disabled:cursor-not-allowed disabled:opacity-50"
                  >
                    {savingComment
                      ? "Saving..."
                      : editingCommentId !== null
                        ? "Update Comment"
                        : "Post Comment"}
                  </button>
                </div>
              </div>
            </form>

            <div className="border-t border-slate-800 pt-5">
              <h3 className="mb-4 font-semibold">
                Comments ({comments.length})
              </h3>
              {commentsLoading ? (
                <p className="py-8 text-center text-sm text-slate-400">
                  Loading comments...
                </p>
              ) : comments.length === 0 ? (
                <p className="py-8 text-center text-sm text-slate-500">
                  No comments yet. Be the first to comment!
                </p>
              ) : (
                <div className="space-y-4">
                  {comments.map((comment) => (
                    <div
                      key={comment.id}
                      className="rounded-xl border border-slate-800 bg-slate-950 p-4"
                    >
                      <div className="mb-3 flex flex-wrap items-start justify-between gap-3">
                        <div>
                          <p className="font-medium text-white">
                            {comment.userName}
                          </p>
                          <p className="mt-1 text-xs text-slate-500">
                            {formatCommentDate(comment.createdAt)}
                            {comment.updatedAt !== comment.createdAt && (
                              <span className="ml-2 text-slate-500">
                                (edited)
                              </span>
                            )}
                          </p>
                        </div>
                        <div className="flex gap-2">
                          <button
                            onClick={() => startEditComment(comment)}
                            className="rounded-md bg-blue-500/10 px-3 py-1.5 text-xs text-blue-400 hover:bg-blue-500/20"
                          >
                            Edit
                          </button>
                          <button
                            onClick={() => handleDeleteComment(comment.id)}
                            className="rounded-md bg-red-500/10 px-3 py-1.5 text-xs text-red-400 hover:bg-red-500/20"
                          >
                            Delete
                          </button>
                        </div>
                      </div>
                      <p className="whitespace-pre-wrap break-words text-sm leading-6 text-slate-300">
                        {comment.content}
                      </p>
                    </div>
                  ))}
                </div>
              )}
            </div>

            <div className="mt-6 flex justify-end border-t border-slate-800 pt-4">
              <button
                onClick={closeComments}
                className="rounded-lg bg-slate-700 px-5 py-2 text-sm hover:bg-slate-600"
              >
                Close
              </button>
            </div>
          </div>
        </div>
      )}

      {/* ATTACHMENTS MODAL */}
      {attachmentTask && (
        <div className="fixed inset-0 z-50 flex items-center justify-center bg-black/70 p-4">
          <div className="max-h-[90vh] w-full max-w-2xl overflow-y-auto rounded-2xl border border-slate-700 bg-slate-900 p-6 shadow-2xl">
            <div className="mb-5 flex items-start justify-between gap-4">
              <div>
                <h2 className="text-xl font-bold">Task Attachments</h2>
                <p className="mt-1 text-sm text-slate-400">
                  {attachmentTask.title}
                </p>
              </div>
              <button
                onClick={() => setAttachmentTask(null)}
                className="rounded-lg px-3 py-1 text-xl text-slate-400 hover:bg-slate-800 hover:text-white"
                aria-label="Close attachments"
              >
                ×
              </button>
            </div>

            <TaskAttachments
              organizationId={organizationId}
              projectId={projectId}
              taskId={attachmentTask.id}
            />

            <div className="mt-6 flex justify-end border-t border-slate-800 pt-4">
              <button
                onClick={() => setAttachmentTask(null)}
                className="rounded-lg bg-slate-700 px-5 py-2 text-sm hover:bg-slate-600"
              >
                Close
              </button>
            </div>
          </div>
        </div>
      )}
    </div>
  );
}

export default Tasks;
