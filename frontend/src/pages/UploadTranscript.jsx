import { useRef, useState } from "react";
import { useNavigate } from "react-router-dom";

import Navbar from "../components/Navbar";
import Card from "../components/Card";
import Button from "../components/Button";
import Loader from "../components/Loader";
import meetingService from "../services/meetingService";

const ALLOWED_EXTENSIONS = [".txt", ".pdf", ".docx"];
const MAX_BYTES = 10 * 1024 * 1024;

function UploadTranscript() {
    const navigate = useNavigate();
    const inputRef = useRef(null);

    const [file, setFile] = useState(null);
    const [dragging, setDragging] = useState(false);
    const [loading, setLoading] = useState(false);
    const [error, setError] = useState("");
    const [uploadedMeeting, setUploadedMeeting] = useState(null);

    const validateAndSelect = (selectedFile) => {
        setError("");
        setUploadedMeeting(null);

        if (!selectedFile) {
            setFile(null);
            return;
        }

        const lowerName = selectedFile.name.toLowerCase();
        if (!ALLOWED_EXTENSIONS.some((ext) => lowerName.endsWith(ext))) {
            setFile(null);
            setError("Unsupported file type. Please choose a TXT, PDF, or DOCX file.");
            return;
        }
        if (selectedFile.size === 0) {
            setFile(null);
            setError("The selected file is empty.");
            return;
        }
        if (selectedFile.size > MAX_BYTES) {
            setFile(null);
            setError("File size must not exceed 10 MB.");
            return;
        }

        setFile(selectedFile);
    };

    const handleDrop = (e) => {
        e.preventDefault();
        setDragging(false);
        validateAndSelect(e.dataTransfer.files?.[0]);
    };

    const handleUpload = async (e) => {
        e.preventDefault();
        if (loading || !file) return;

        setLoading(true);
        setError("");
        setUploadedMeeting(null);

        try {
            const response = await meetingService.uploadTranscript(file);
            setUploadedMeeting(response);
            setFile(null);
            if (inputRef.current) inputRef.current.value = "";
        } catch (err) {
            setError(
                err.response?.data?.message ||
                    err.message ||
                    "Failed to upload transcript. Please try again."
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
                        <h1 className="page-title">Upload Meeting Transcript</h1>
                        <p className="page-subtitle">
                            Upload a TXT, PDF, or DOCX transcript (up to 10 MB) to extract text and generate an AI summary.
                        </p>
                    </div>
                </div>

                <Card>
                    {error && (
                        <div className="alert alert-error" role="alert">
                            {error}
                        </div>
                    )}

                    {uploadedMeeting && (
                        <div className="alert alert-success" role="status">
                            <strong>Uploaded:</strong> {uploadedMeeting.title}
                        </div>
                    )}

                    <form onSubmit={handleUpload}>
                        <div
                            className={`dropzone ${dragging ? "dropzone-active" : ""}`}
                            onClick={() => inputRef.current?.click()}
                            onDragOver={(e) => {
                                e.preventDefault();
                                setDragging(true);
                            }}
                            onDragLeave={() => setDragging(false)}
                            onDrop={handleDrop}
                            role="button"
                            tabIndex={0}
                            onKeyDown={(e) => {
                                if (e.key === "Enter" || e.key === " ") {
                                    inputRef.current?.click();
                                }
                            }}
                        >
                            <input
                                ref={inputRef}
                                type="file"
                                accept=".txt,.pdf,.docx"
                                onChange={(e) => validateAndSelect(e.target.files?.[0])}
                                disabled={loading}
                                style={{ display: "none" }}
                            />
                            <strong>
                                {file
                                    ? file.name
                                    : "Drop your transcript here, or click to browse"}
                            </strong>
                            <span className="muted">
                                {file
                                    ? `${(file.size / 1024).toFixed(1)} KB ready to upload`
                                    : "Supports .txt, .pdf, .docx — Max 10 MB"}
                            </span>
                        </div>

                        <div className="row">
                            {loading ? (
                                <Loader text="Extracting transcript and saving..." />
                            ) : (
                                <Button type="submit" disabled={!file}>
                                    Upload Transcript
                                </Button>
                            )}

                            {uploadedMeeting && (
                                <>
                                    <Button
                                        variant="secondary"
                                        onClick={() =>
                                            navigate(`/summary?meetingId=${uploadedMeeting.id}`)
                                        }
                                    >
                                        Generate AI Summary →
                                    </Button>
                                    <Button
                                        variant="secondary"
                                        onClick={() => navigate(`/meeting/${uploadedMeeting.id}`)}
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

export default UploadTranscript;