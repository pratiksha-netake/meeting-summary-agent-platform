import { useEffect, useState } from "react";
import { useNavigate } from "react-router-dom";

import Navbar from "../components/Navbar";
import Card from "../components/Card";
import Button from "../components/Button";
import Loader from "../components/Loader";
import dashboardStatisticsService from "../services/dashboardStatisticsService";
import { useAuth } from "../context/useAuth";

const QUICK_ACTIONS = [
    {
        title: "Upload Transcript",
        desc: "Drop TXT, PDF, or DOCX files to extract transcripts automatically.",
        cta: "Upload File",
        to: "/upload",
    },
    {
        title: "Manual Meeting Notes",
        desc: "Paste or write meeting notes directly into your workspace.",
        cta: "Create Notes",
        to: "/meeting",
    },
    {
        title: "AI Summary Engine",
        desc: "Generate structured Gemini summaries asynchronously via Kafka.",
        cta: "Open Summaries",
        to: "/summary",
    },
    {
        title: "Action Items Board",
        desc: "Assign tasks to team members, filter by status, and track progress.",
        cta: "Manage Tasks",
        to: "/actions",
    },
];

function Dashboard() {
    const { user } = useAuth();
    const navigate = useNavigate();

    const [stats, setStats] = useState(null);
    const [loading, setLoading] = useState(true);
    const [error, setError] = useState("");

    useEffect(() => {
        let cancelled = false;

        const loadStats = async () => {
            try {
                const data = await dashboardStatisticsService.getStatistics();
                if (!cancelled) setStats(data);
            } catch (err) {
                if (!cancelled) {
                    setError(err.response?.data?.message || "Unable to load dashboard metrics.");
                }
            } finally {
                if (!cancelled) setLoading(false);
            }
        };

        loadStats();
        return () => {
            cancelled = true;
        };
    }, []);

    return (
        <div className="app-shell">
            <Navbar />

            <main className="page-container">
                <div className="page-header">
                    <div>
                        <h1 className="page-title">
                            Welcome{user?.fullName ? `, ${user.fullName.split(" ")[0]}` : ""}
                        </h1>
                        <p className="page-subtitle">
                            Here is an overview of your meetings, AI summaries, and action items.
                        </p>
                    </div>
                    <div className="row">
                        <Button variant="secondary" onClick={() => navigate("/meeting")}>
                            + New Notes
                        </Button>
                        <Button onClick={() => navigate("/upload")}>
                            Upload Transcript
                        </Button>
                    </div>
                </div>

                {error && (
                    <div className="alert alert-error" role="alert">
                        {error}
                    </div>
                )}

                {loading ? (
                    <Card>
                        <Loader text="Loading workspace metrics..." />
                    </Card>
                ) : (
                    stats && (
                        <section className="stats-grid" aria-label="Workspace statistics">
                            <Card className="stat-card">
                                <span className="stat-label">Total Meetings</span>
                                <span className="stat-value">{stats.totalMeetings ?? 0}</span>
                            </Card>
                            <Card className="stat-card">
                                <span className="stat-label">AI Summaries</span>
                                <span className="stat-value">{stats.totalSummaries ?? 0}</span>
                            </Card>
                            <Card className="stat-card">
                                <span className="stat-label">Last 7 Days</span>
                                <span className="stat-value">{stats.recentMeetings ?? 0}</span>
                            </Card>
                            <Card className="stat-card">
                                <span className="stat-label">Pending Tasks</span>
                                <span className="stat-value">{stats.pendingActions ?? 0}</span>
                            </Card>
                            <Card className="stat-card">
                                <span className="stat-label">In Progress</span>
                                <span className="stat-value">{stats.inProgressActions ?? 0}</span>
                            </Card>
                            <Card className="stat-card">
                                <span className="stat-label">Completed Tasks</span>
                                <span className="stat-value">{stats.completedActions ?? 0}</span>
                            </Card>
                        </section>
                    )
                )}

                <section>
                    <h2 className="section-heading">Quick Actions</h2>
                    <div className="feature-grid">
                        {QUICK_ACTIONS.map((item) => (
                            <Card key={item.to} interactive className="stack">
                                <h3>{item.title}</h3>
                                <p className="muted">{item.desc}</p>
                                <div>
                                    <Button
                                        variant="secondary"
                                        size="sm"
                                        onClick={() => navigate(item.to)}
                                    >
                                        {item.cta} →
                                    </Button>
                                </div>
                            </Card>
                        ))}
                    </div>
                </section>
            </main>
        </div>
    );
}

export default Dashboard;