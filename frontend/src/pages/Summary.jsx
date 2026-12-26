import { useEffect, useState } from "react";
import { useNavigate, useSearchParams } from "react-router-dom";

import Navbar from "../components/Navbar";
import Card from "../components/Card";
import Button from "../components/Button";
import Loader from "../components/Loader";
import StatusBadge from "../components/StatusBadge";
import meetingService from "../services/meetingService";
import summaryService from "../services/summaryService";

function Summary() {
    const navigate = useNavigate();
    const [searchParams, setSearchParams] = useSearchParams();

    const [meetings, setMeetings] = useState([]);
    const [selectedMeetingId, setSelectedMeetingId] = useState(
        searchParams.get("meetingId") || ""
    );

    const [summary, setSummary] = useState(null);
    const [loadingMeetings, setLoadingMeetings] = useState(true);
    const [loadingSummary, setLoadingSummary] = useState(
        Boolean(searchParams.get("meetingId"))
    );
    const [submitting, setSubmitting] = useState(false);
    const [downloading, setDownloading] = useState(false);
    const [error, setError] = useState("");

    // 1. Load user's meetings
    useEffect(() => {
        let cancelled = false;

        meetingService
            .getMeetings()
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

        return () => {
            cancelled = true;
        };
    }, []);

    // 2. Whenever selectedMeetingId changes, load existing summary (if any)
    useEffect(() => {
        if (!selectedMeetingId) return;

        let cancelled = false;

        summaryService
            .getSummaryByMeeting(selectedMeetingId)
            .then((data) => {
                if (!cancelled) {
                    setSummary(data);
                    setError("");
                }
            })
            .catch((err) => {
                if (!cancelled) {
                    if (err.response?.status === 404) {
                        setSummary(null);
                    } else {
                        setError(err.response?.data?.message || "Unable to load summary.");
                    }
                }
            })
            .finally(() => {
                if (!cancelled) setLoadingSummary(false);
            });

        return () => {
            cancelled = true;
        };
    }, [selectedMeetingId]);

    // 3. Poll every 2 seconds while Kafka job is PENDING
    useEffect(() => {
        if (!selectedMeetingId || summary?.status !== "PENDING") {
            return;
        }

        const intervalId = window.setInterval(() => {
            summaryService
                .getSummaryByMeeting(selectedMeetingId)
                .then((updated) => setSummary(updated))
                .catch(() => {
                    // Keep polling on transient network blip
                });
        }, 2000);

        return () => window.clearInterval(intervalId);
    }, [selectedMeetingId, summary?.status]);

    const handleMeetingChange = (e) => {
        const nextId = e.target.value;
        setSelectedMeetingId(nextId);
        setSummary(null);
        setError("");
        setLoadingSummary(Boolean(nextId));

        if (nextId) {
            setSearchParams({ meetingId: nextId });
        } else {
            setSearchParams({});
        }
    };

    const handleGenerate = async () => {
        if (!selectedMeetingId || submitting) return;
        setSubmitting(true);
        setError("");

        try {
            const queued = await summaryService.generateSummary(selectedMeetingId);
            setSummary(queued);
        } catch (err) {
            setError(err.response?.data?.message || "Unable to queue summary generation.");
        } finally {
            setSubmitting(false);
        }
    };

    const handleDownloadPdf = async () => {
        if (!summary?.id || summary.status !== "COMPLETED" || downloading) return;
        let url;
        try {
            setDownloading(true);
            const blob = await summaryService.downloadSummaryPDF(summary.id);
            url = window.URL.createObjectURL(blob);
            const link = document.createElement("a");
            link.href = url;
            const safeTitle = (summary.meetingTitle || "meeting").replace(/[\\/:*?"<>|]/g, "_");
            link.download = `${safeTitle}-summary.pdf`;
            document.body.appendChild(link);
            link.click();
            document.body.removeChild(link);
        } catch (err) {
            setError(err.response?.data?.message || "Unable to download summary PDF.");
        } finally {
            if (url) setTimeout(() => window.URL.revokeObjectURL(url), 1000);
            setDownloading(false);
        }
    };

    const isPending = summary?.status === "PENDING";

    return (
        <div className="app-shell">
            <Navbar />

            <main className="page-container">
                <div className="page-header">
                    <div>
                        <h1 className="page-title">AI Meeting Summary</h1>
                        <p className="page-subtitle">
                            Select a meeting to view or generate a structured Gemini summary via Kafka.
                        </p>
                    </div>
                    <Button variant="secondary" onClick={() => navigate("/upload")}>
                        + Upload Transcript
                    </Button>
                </div>

                <Card>
                    <div className="form-group">
                        <label className="form-label" htmlFor="meetingSelect">Select Meeting</label>
                        {loadingMeetings ? (
                            <Loader text="Loading meetings..." />
                        ) : (
                            <select
                                id="meetingSelect"
                                className="select"
                                value={selectedMeetingId}
                                onChange={handleMeetingChange}
                            >
                                <option value="">-- Choose a meeting --</option>
                                {meetings.map((m) => (
                                    <option key={m.id} value={String(m.id)}>
                                        {m.title} ({new Date(m.createdAt).toLocaleDateString()})
                                    </option>
                                ))}
                            </select>
                        )}
                    </div>

                    {error && <div className="alert alert-error" role="alert">{error}</div>}

                    <div className="row">
                        <Button
                            onClick={handleGenerate}
                            disabled={!selectedMeetingId || submitting || isPending}
                        >
                            {submitting
                                ? "Queuing..."
                                : isPending
                                  ? "Generating via Kafka..."
                                  : summary
                                    ? "Regenerate Summary"
                                    : "Generate AI Summary"}
                        </Button>

                        {summary?.status === "COMPLETED" && (
                            <Button
                                variant="secondary"
                                disabled={downloading}
                                onClick={handleDownloadPdf}
                            >
                                {downloading ? "Exporting..." : "Download PDF"}
                            </Button>
                        )}
                    </div>
                </Card>

                {loadingSummary && (
                    <Card><Loader text="Checking summary status..." /></Card>
                )}

                {!loadingSummary && summary && (
                    <Card className="stack">
                        <div className="row-between">
                            <div>
                                <h2>{summary.meetingTitle}</h2>
                                <span className="muted">
                                    Last updated: {new Date(summary.updatedAt).toLocaleString()}
                                </span>
                            </div>
                            <StatusBadge status={summary.status} />
                        </div>

                        {summary.status === "PENDING" && (
                            <div className="alert alert-info">
                                <Loader text="AI worker is processing your transcript via Kafka... This updates automatically." />
                            </div>
                        )}

                        {summary.status === "FAILED" && (
                            <div className="alert alert-error" role="alert">
                                {summary.errorMessage || "Summary generation failed. Please try again."}
                            </div>
                        )}

                        {summary.status === "COMPLETED" && (
                            <div className="stack">
                                <div className="summary-section">
                                    <h3>Executive Summary</h3>
                                    <p className="pre-text">{summary.summary}</p>
                                </div>
                                <div className="summary-section">
                                    <h3>Discussion Points</h3>
                                    <p className="pre-text">{summary.discussionPoints}</p>
                                </div>
                                <div className="summary-section">
                                    <h3>Decisions Made</h3>
                                    <p className="pre-text">{summary.decisions}</p>
                                </div>
                                <div className="summary-section">
                                    <h3>Action Items</h3>
                                    <p className="pre-text">{summary.actionItems}</p>
                                </div>
                            </div>
                        )}
                    </Card>
                )}
            </main>
        </div>
    );
}

export default Summary;