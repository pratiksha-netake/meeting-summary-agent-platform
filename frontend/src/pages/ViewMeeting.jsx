import { useEffect, useState } from "react";
import { useNavigate, useParams } from "react-router-dom";

import Navbar from "../components/Navbar";
import Card from "../components/Card";
import Button from "../components/Button";
import Loader from "../components/Loader";
import StatusBadge from "../components/StatusBadge";
import meetingService from "../services/meetingService";

function ViewMeeting() {
    const { id } = useParams();
    const navigate = useNavigate();

    const isValidId = Boolean(id && /^\d+$/.test(id));

    const [meeting, setMeeting] = useState(null);
    const [loading, setLoading] = useState(isValidId);
    const [downloading, setDownloading] = useState(false);
    const [error, setError] = useState(isValidId ? "" : "Invalid meeting ID.");

    useEffect(() => {
        if (!isValidId) return;

        let cancelled = false;

        meetingService
            .getMeeting(id)
            .then((data) => {
                if (!cancelled) {
                    setMeeting(data);
                    setError("");
                }
            })
            .catch((err) => {
                if (!cancelled) {
                    setError(err.response?.data?.message || "Unable to load meeting.");
                }
            })
            .finally(() => {
                if (!cancelled) setLoading(false);
            });

        return () => {
            cancelled = true;
        };
    }, [id, isValidId]);

    const handleDownload = async () => {
        if (!meeting || downloading) return;
        let url;
        try {
            setDownloading(true);
            const blob = await meetingService.downloadReport(meeting.id);
            url = window.URL.createObjectURL(blob);
            const link = document.createElement("a");
            link.href = url;
            link.download = `${meeting.title.replace(/[\\/:*?"<>|]/g, "_")}-report.pdf`;
            document.body.appendChild(link);
            link.click();
            document.body.removeChild(link);
        } catch (err) {
            setError(err.response?.data?.message || "Unable to download PDF.");
        } finally {
            if (url) setTimeout(() => window.URL.revokeObjectURL(url), 1000);
            setDownloading(false);
        }
    };

    return (
        <div className="app-shell">
            <Navbar />

            <main className="page-container">
                {loading ? (
                    <Card><Loader text="Loading meeting..." /></Card>
                ) : error ? (
                    <div className="alert alert-error" role="alert">{error}</div>
                ) : meeting ? (
                    <>
                        <div className="page-header">
                            <div>
                                <div className="row" style={{ marginBottom: "6px" }}>
                                    <StatusBadge status={meeting.type || "MANUAL"} />
                                    {meeting.fileType && <StatusBadge status={meeting.fileType} />}
                                    <span className="muted">
                                        {new Date(meeting.createdAt).toLocaleString()}
                                    </span>
                                </div>
                                <h1 className="page-title">{meeting.title}</h1>
                            </div>

                            <div className="row">
                                <Button onClick={() => navigate(`/summary?meetingId=${meeting.id}`)}>
                                    AI Summary →
                                </Button>
                                <Button variant="secondary" disabled={downloading} onClick={handleDownload}>
                                    {downloading ? "Exporting..." : "Download PDF"}
                                </Button>
                            </div>
                        </div>

                        <Card>
                            <h2 className="section-heading">Transcript / Notes</h2>
                            <p className="pre-text">{meeting.content}</p>
                        </Card>
                    </>
                ) : (
                    <Card><p className="muted">Meeting not found.</p></Card>
                )}
            </main>
        </div>
    );
}

export default ViewMeeting;