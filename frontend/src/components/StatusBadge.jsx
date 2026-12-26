const STATUS_CLASS = {
    PENDING: "badge-pending",
    IN_PROGRESS: "badge-in-progress",
    COMPLETED: "badge-completed",
    FAILED: "badge-failed",
};

function StatusBadge({ status }) {
    const normalized = String(status || "").toUpperCase();
    const variant = STATUS_CLASS[normalized] || "badge-neutral";
    const label = normalized.replaceAll("_", " ") || "UNKNOWN";

    return <span className={`badge ${variant}`}>{label}</span>;
}

export default StatusBadge;