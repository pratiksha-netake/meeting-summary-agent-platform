import { useEffect, useState } from "react";
import { useNavigate } from "react-router-dom";

import Navbar from "../components/Navbar";
import Card from "../components/Card";
import Button from "../components/Button";
import Loader from "../components/Loader";
import StatusBadge from "../components/StatusBadge";
import meetingService from "../services/meetingService";
import summaryService from "../services/summaryService";

const formatDate = (value) => {
    if (!value) return "N/A";
    const d = new Date(value);
    return Number.isNaN(d.getTime()) ? "N/A" : d.toLocaleString();
};

function MeetingHistory() {
    const navigate = useNavigate();

    const [meetings, setMeetings] = useState([]);
    const [summaries, setSummaries] = useState([]);
    const [keyword, setKeyword] = useState("");

    const [loadingMeetings, setLoadingMeetings] = useState(true);
    const [loadingSummaries, setLoadingSummaries] = useState(true);
    const [downloadingId, setDownloadingId] = useState(null);
    const [error, setError] = useState("");

    useEffect(() => {
        let cancelled = false;

        meetingService
            .getMeetings("")
            .then((data) => {
                if (!cancelled) setMeetings(Array.isArray(data) ? data : []);
            })
            .catch((err) => {
                if (!cancelled) {
                    setError(err.response?.data?.message || "Unable to load meetings.");
                }
            })
            .finally(() => {
                if (!cancelled) setLoadingMeetings(false);
            });

        summaryService
            .getSummaryHistory()
            .then((data) => {
                if (!cancelled) setSummaries(Array.isArray(data) ? data : []);
            })
            .catch(() => {})
            .finally(() => {
                if (!cancelled) setLoadingSummaries(false);
            });

        return () => {
            cancelled = true;
        };
    }, []);

    const searchMeetings = async (query) => {
        try {
            setLoadingMeetings(true);
            setError("");
            const data = await meetingService.getMeetings(query);
            setMeetings(Array.isArray(data) ? data : []);
        } catch (err) {
            setError(err.response?.data?.message || "Unable to load meetings.");
        } finally {
            setLoadingMeetings(false);
        }
    };

    const handleSearch = (e) => {
        e.preventDefault();
        searchMeetings(keyword);
    };

    const handleClear = () => {
        setKeyword("");
        searchMeetings("");
    };

    const handleDelete = async (id, title) => {
        if (!window.confirm(`Delete "${title}" and its summary/action items?`)) return;
        try {
            await meetingService.deleteMeeting(id);
            setMeetings((prev) => prev.filter((m) => m.id !== id));
            setSummaries((prev) => prev.filter((s) => s.meetingId !== id));
        } catch (err) {
            setError(err.response?.data?.message || "Unable to delete meeting.");
        }
    };

    const handleDownloadPdf = async (id, title) => {
        if (downloadingId !== null) return;
        let url;
        try {
            setDownloadingId(id);
            const blob = await meetingService.downloadReport(id);
            url = window.URL.createObjectURL(blob);
            const link = document.createElement("a");
            link.href = url;
            link.download = `${(title || "meeting").replace(/[\\/:*?"<>|]/g, "_")}-report.pdf`;
            document.body.appendChild(link);
            link.click();
            document.body.removeChild(link);
        } catch (err) {
            setError(err.response?.data?.message || "Unable to download PDF.");
        } finally {
            if (url) setTimeout(() => window.URL.revokeObjectURL(url), 1000);
            setDownloadingId(null);
        }
    };

    return (
        <div className="app-shell">
            <Navbar />

            <main className="page-container">
                <div className="page-header">
                    <div>
                        <h1 className="page-title">Meetings & Summaries</h1>
                        <p className="page-subtitle">Search, inspect, export PDFs, or jump straight to AI summaries.</p>
                    </div>
                    <div className="row">
                        <Button variant="secondary" onClick={() => navigate("/meeting")}>+ New Notes</Button>
                        <Button onClick={() => navigate("/upload")}>Upload Transcript</Button>
                    </div>
                </div>

                <Card>
                    <form className="row" onSubmit={handleSearch}>
                        <input
                            className="input"
                            style={{ flex: 1, minWidth: "220px" }}
                            type="text"
                            placeholder="Search meetings by title..."
                            value={keyword}
                            onChange={(e) => setKeyword(e.target.value)}
                        />
                        <Button type="submit" disabled={loadingMeetings}>Search</Button>
                        {keyword && (
                            <Button variant="secondary" onClick={handleClear}>Clear</Button>
                        )}
                    </form>
                </Card>

                {error && <div className="alert alert-error" role="alert">{error}</div>}

                <section className="stack">
                    <h2 className="section-heading">Your Meetings ({meetings.length})</h2>
                    {loadingMeetings ? (
                        <Card><Loader text="Loading meetings..." /></Card>
                    ) : meetings.length === 0 ? (
                        <Card><p className="muted">No meetings found. Upload a transcript or add notes to get started.</p></Card>
                    ) : (
                        <Card className="table-wrap">
                            <table className="table">
                                <thead>
                                    <tr>
                                        <th>Title</th>
                                        <th>Type</th>
                                        <th>Created</th>
                                        <th>Actions</th>
                                    </tr>
                                </thead>
                                <tbody>
                                    {meetings.map((m) => (
                                        <tr key={m.id}>
                                            <td><strong>{m.title}</strong></td>
                                            <td><StatusBadge status={m.type || "MANUAL"} /></td>
                                            <td className="muted">{formatDate(m.createdAt)}</td>
                                            <td>
                                                <div className="row">
                                                    <Button size="sm" variant="secondary" onClick={() => navigate(`/meeting/${m.id}`)}>
                                                        View
                                                    </Button>
                                                    <Button size="sm" onClick={() => navigate(`/summary?meetingId=${m.id}`)}>
                                                        Summary
                                                    </Button>
                                                    <Button
                                                        size="sm"
                                                        variant="secondary"
                                                        disabled={downloadingId !== null}
                                                        onClick={() => handleDownloadPdf(m.id, m.title)}
                                                    >
                                                        {downloadingId === m.id ? "..." : "PDF"}
                                                    </Button>
                                                    <Button
                                                        size="sm"
                                                        variant="danger"
                                                        onClick={() => handleDelete(m.id, m.title)}
                                                    >
                                                        Delete
                                                    </Button>
                                                </div>
                                            </td>
                                        </tr>
                                    ))}
                                </tbody>
                            </table>
                        </Card>
                    )}
                </section>

                <section className="stack">
                    <h2 className="section-heading">Generated AI Summaries ({summaries.length})</h2>
                    {loadingSummaries ? (
                        <Card><Loader text="Loading summaries..." /></Card>
                    ) : summaries.length === 0 ? (
                        <Card><p className="muted">No AI summaries generated yet.</p></Card>
                    ) : (
                        <div className="feature-grid">
                            {summaries.map((s) => (
                                <Card key={s.id} interactive className="stack">
                                    <div className="row-between">
                                        <strong>{s.meetingTitle}</strong>
                                        <StatusBadge status={s.status} />
                                    </div>
                                    <p className="muted">Updated: {formatDate(s.updatedAt)}</p>
                                    <div>
                                        <Button
                                            size="sm"
                                            variant="secondary"
                                            onClick={() => navigate(`/summary?meetingId=${s.meetingId}`)}
                                        >
                                            Open Summary →
                                        </Button>
                                    </div>
                                </Card>
                            ))}
                        </div>
                    )}
                </section>
            </main>
        </div>
    );
}

export default MeetingHistory;