import { useEffect, useState } from "react";

import Navbar from "../components/Navbar";
import Card from "../components/Card";
import Button from "../components/Button";
import Loader from "../components/Loader";
import StatusBadge from "../components/StatusBadge";
import actionItemService from "../services/actionItemService";
import meetingService from "../services/meetingService";

const STATUS_OPTIONS = ["PENDING", "IN_PROGRESS", "COMPLETED"];

function ActionItems() {
    const [meetings, setMeetings] = useState([]);
    const [items, setItems] = useState([]);
    const [statusFilter, setStatusFilter] = useState("");

    const [formData, setFormData] = useState({
        meetingId: "",
        task: "",
        assignedTo: "",
    });

    const [loading, setLoading] = useState(true);
    const [saving, setSaving] = useState(false);
    const [error, setError] = useState("");
    const [message, setMessage] = useState("");

    useEffect(() => {
        let cancelled = false;

        meetingService
            .getMeetings()
            .then((data) => {
                if (!cancelled) setMeetings(Array.isArray(data) ? data : []);
            })
            .catch(() => {});

        return () => {
            cancelled = true;
        };
    }, []);

    useEffect(() => {
        let cancelled = false;

        actionItemService
            .getActionItems({ status: statusFilter })
            .then((data) => {
                if (!cancelled) {
                    setItems(Array.isArray(data) ? data : []);
                    setError("");
                }
            })
            .catch((err) => {
                if (!cancelled) {
                    setError(err.response?.data?.message || "Unable to load action items.");
                }
            })
            .finally(() => {
                if (!cancelled) setLoading(false);
            });

        return () => {
            cancelled = true;
        };
    }, [statusFilter]);

    const handleFilterChange = (nextStatus) => {
        if (nextStatus === statusFilter) return;
        setLoading(true);
        setStatusFilter(nextStatus);
    };

    const handleCreate = async (e) => {
        e.preventDefault();
        if (saving) return;

        const meetingId = Number(formData.meetingId);
        const task = formData.task.trim();
        const assignedTo = formData.assignedTo.trim();

        if (!meetingId || !task || !assignedTo) {
            setError("Please select a meeting, enter a task, and assign a team member.");
            return;
        }

        setSaving(true);
        setError("");
        setMessage("");

        try {
            const created = await actionItemService.createActionItem({
                meetingId,
                task,
                assignedTo,
            });
            setFormData({ meetingId: "", task: "", assignedTo: "" });
            setMessage("Action item assigned successfully.");

            if (!statusFilter || statusFilter === created.status) {
                setItems((prev) => [created, ...prev]);
            }
        } catch (err) {
            setError(err.response?.data?.message || "Unable to assign action item.");
        } finally {
            setSaving(false);
        }
    };

    const handleStatusChange = async (id, newStatus) => {
        try {
            setError("");
            const updated = await actionItemService.updateStatus(id, newStatus);
            setItems((prev) => {
                if (statusFilter && statusFilter !== updated.status) {
                    return prev.filter((item) => item.id !== id);
                }
                return prev.map((item) => (item.id === id ? updated : item));
            });
        } catch (err) {
            setError(err.response?.data?.message || "Unable to update status.");
        }
    };

    const handleDelete = async (id) => {
        if (!window.confirm("Delete this action item?")) return;
        try {
            await actionItemService.deleteActionItem(id);
            setItems((prev) => prev.filter((item) => item.id !== id));
        } catch (err) {
            setError(err.response?.data?.message || "Unable to delete action item.");
        }
    };

    return (
        <div className="app-shell">
            <Navbar />

            <main className="page-container">
                <div className="page-header">
                    <div>
                        <h1 className="page-title">Action Items</h1>
                        <p className="page-subtitle">Assign tasks to team members and update progress inline.</p>
                    </div>
                </div>

                {error && <div className="alert alert-error" role="alert">{error}</div>}
                {message && <div className="alert alert-success" role="status">{message}</div>}

                <div className="split-grid">
                    <Card>
                        <h2 className="section-heading">Assign New Task</h2>
                        <form onSubmit={handleCreate}>
                            <div className="form-group">
                                <label className="form-label" htmlFor="aiMeeting">Meeting</label>
                                <select
                                    id="aiMeeting"
                                    className="select"
                                    value={formData.meetingId}
                                    onChange={(e) =>
                                        setFormData((p) => ({ ...p, meetingId: e.target.value }))
                                    }
                                    disabled={saving}
                                    required
                                >
                                    <option value="">-- Select a meeting --</option>
                                    {meetings.map((m) => (
                                        <option key={m.id} value={String(m.id)}>
                                            {m.title}
                                        </option>
                                    ))}
                                </select>
                            </div>

                            <div className="form-group">
                                <label className="form-label" htmlFor="aiTask">Task Description</label>
                                <textarea
                                    id="aiTask"
                                    className="textarea"
                                    rows={4}
                                    maxLength={2000}
                                    placeholder="Describe what needs to be done..."
                                    value={formData.task}
                                    onChange={(e) =>
                                        setFormData((p) => ({ ...p, task: e.target.value }))
                                    }
                                    disabled={saving}
                                    required
                                />
                            </div>

                            <div className="form-group">
                                <label className="form-label" htmlFor="aiOwner">Assigned To</label>
                                <input
                                    id="aiOwner"
                                    className="input"
                                    type="text"
                                    maxLength={200}
                                    placeholder="e.g., Alex Rivera"
                                    value={formData.assignedTo}
                                    onChange={(e) =>
                                        setFormData((p) => ({ ...p, assignedTo: e.target.value }))
                                    }
                                    disabled={saving}
                                    required
                                />
                            </div>

                            {saving ? (
                                <Loader text="Assigning task..." />
                            ) : (
                                <Button type="submit" style={{ width: "100%" }}>
                                    Assign Action Item
                                </Button>
                            )}
                        </form>
                    </Card>

                    <Card className="stack">
                        <div className="row-between">
                            <h2 className="section-heading" style={{ marginBottom: 0 }}>
                                Tasks ({items.length})
                            </h2>
                            <div className="row">
                                {["", ...STATUS_OPTIONS].map((st) => (
                                    <Button
                                        key={st || "ALL"}
                                        size="sm"
                                        variant={statusFilter === st ? "primary" : "secondary"}
                                        onClick={() => handleFilterChange(st)}
                                    >
                                        {st ? st.replaceAll("_", " ") : "All"}
                                    </Button>
                                ))}
                            </div>
                        </div>

                        {loading ? (
                            <Loader text="Loading tasks..." />
                        ) : items.length === 0 ? (
                            <p className="muted">No action items match this filter.</p>
                        ) : (
                            <div className="table-wrap">
                                <table className="table">
                                    <thead>
                                        <tr>
                                            <th>Task & Meeting</th>
                                            <th>Owner</th>
                                            <th>Status</th>
                                            <th></th>
                                        </tr>
                                    </thead>
                                    <tbody>
                                        {items.map((item) => (
                                            <tr key={item.id}>
                                                <td>
                                                    <div><strong>{item.task}</strong></div>
                                                    <div className="muted">{item.meetingTitle}</div>
                                                </td>
                                                <td>{item.assignedTo}</td>
                                                <td>
                                                    <div className="stack" style={{ gap: "6px" }}>
                                                        <StatusBadge status={item.status} />
                                                        <select
                                                            className="select"
                                                            style={{ padding: "5px 8px", fontSize: "0.82rem" }}
                                                            value={item.status}
                                                            onChange={(e) =>
                                                                handleStatusChange(item.id, e.target.value)
                                                            }
                                                            aria-label={`Change status for ${item.task}`}
                                                        >
                                                            {STATUS_OPTIONS.map((opt) => (
                                                                <option key={opt} value={opt}>
                                                                    {opt.replaceAll("_", " ")}
                                                                </option>
                                                            ))}
                                                        </select>
                                                    </div>
                                                </td>
                                                <td>
                                                    <Button
                                                        size="sm"
                                                        variant="danger"
                                                        onClick={() => handleDelete(item.id)}
                                                    >
                                                        Delete
                                                    </Button>
                                                </td>
                                            </tr>
                                        ))}
                                    </tbody>
                                </table>
                            </div>
                        )}
                    </Card>
                </div>
            </main>
        </div>
    );
}

export default ActionItems;