import { useState } from "react";
import { useNavigate } from "react-router-dom";

import Navbar from "../components/Navbar";
import Card from "../components/Card";
import Button from "../components/Button";
import Loader from "../components/Loader";
import meetingService from "../services/meetingService";

function Meeting() {
    const navigate = useNavigate();

    const [title, setTitle] = useState("");
    const [content, setContent] = useState("");
    const [loading, setLoading] = useState(false);
    const [error, setError] = useState("");
    const [savedMeeting, setSavedMeeting] = useState(null);

    const handleSubmit = async (e) => {
        e.preventDefault();
        if (loading) return;

        const cleanTitle = title.trim();
        const cleanContent = content.trim();

        if (!cleanTitle) return setError("Please enter a meeting title.");
        if (!cleanContent) return setError("Please enter meeting notes.");

        setLoading(true);
        setError("");
        setSavedMeeting(null);

        try {
            const response = await meetingService.createMeeting({
                title: cleanTitle,
                content: cleanContent,
            });
            setSavedMeeting(response);
            setTitle("");
            setContent("");
        } catch (err) {
            setError(
                err.response?.data?.message ||
                    err.message ||
                    "Failed to save meeting notes."
            );
        } finally {
            setLoading(false);
        }
    };

    return (
        <div className="app-shell">
            <Navbar />

            <main className="page-container">
                <div className="page-header">
                    <div>
                        <h1 className="page-title">New Meeting Notes</h1>
                        <p className="page-subtitle">
                            Paste or type meeting notes directly without uploading a file.
                        </p>
                    </div>
                </div>

                <Card>
                    {error && (
                        <div className="alert alert-error" role="alert">
                            {error}
                        </div>
                    )}

                    {savedMeeting && (
                        <div className="alert alert-success" role="status">
                            Meeting <strong>{savedMeeting.title}</strong> saved successfully.
                        </div>
                    )}

                    <form onSubmit={handleSubmit}>
                        <div className="form-group">
                            <label className="form-label" htmlFor="title">Meeting Title</label>
                            <input
                                id="title"
                                className="input"
                                type="text"
                                placeholder="e.g., Q4 Sprint Planning"
                                maxLength={200}
                                value={title}
                                onChange={(e) => {
                                    setTitle(e.target.value);
                                    if (error) setError("");
                                }}
                                disabled={loading}
                                required
                            />
                        </div>

                        <div className="form-group">
                            <label className="form-label" htmlFor="content">
                                Transcript / Notes ({content.length.toLocaleString()} chars)
                            </label>
                            <textarea
                                id="content"
                                className="textarea"
                                rows={10}
                                placeholder="Paste your meeting transcript or bullet notes here..."
                                value={content}
                                onChange={(e) => {
                                    setContent(e.target.value);
                                    if (error) setError("");
                                }}
                                disabled={loading}
                                required
                            />
                        </div>

                        <div className="row">
                            {loading ? (
                                <Loader text="Saving meeting notes..." />
                            ) : (
                                <Button type="submit">Save Meeting Notes</Button>
                            )}

                            {savedMeeting && (
                                <>
                                    <Button
                                        variant="secondary"
                                        onClick={() =>
                                            navigate(`/summary?meetingId=${savedMeeting.id}`)
                                        }
                                    >
                                        Generate AI Summary →
                                    </Button>
                                    <Button
                                        variant="secondary"
                                        onClick={() => navigate(`/meeting/${savedMeeting.id}`)}
                                    >
                                        View Meeting
                                    </Button>
                                </>
                            )}
                        </div>
                    </form>
                </Card>
            </main>
        </div>
    );
}

export default Meeting;