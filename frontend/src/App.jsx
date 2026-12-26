import { BrowserRouter, Navigate, Route, Routes } from "react-router-dom";

import ProtectedRoute from "./components/ProtectedRoute";
import Login from "./pages/Login";
import Register from "./pages/Register";
import Dashboard from "./pages/Dashboard";
import UploadTranscript from "./pages/UploadTranscript";
import Meeting from "./pages/Meeting";
import MeetingHistory from "./pages/MeetingHistory";
import ViewMeeting from "./pages/ViewMeeting";
import Summary from "./pages/Summary";
import ActionItems from "./pages/ActionItems";

function App() {
    return (
        <BrowserRouter>
            <Routes>
                <Route path="/login" element={<Login />} />
                <Route path="/register" element={<Register />} />

                <Route
                    path="/dashboard"
                    element={<ProtectedRoute><Dashboard /></ProtectedRoute>}
                />
                <Route
                    path="/upload"
                    element={<ProtectedRoute><UploadTranscript /></ProtectedRoute>}
                />
                <Route
                    path="/meeting"
                    element={<ProtectedRoute><Meeting /></ProtectedRoute>}
                />
                <Route
                    path="/meeting/:id"
                    element={<ProtectedRoute><ViewMeeting /></ProtectedRoute>}
                />
                <Route
                    path="/history"
                    element={<ProtectedRoute><MeetingHistory /></ProtectedRoute>}
                />
                <Route
                    path="/summary"
                    element={<ProtectedRoute><Summary /></ProtectedRoute>}
                />
                <Route
                    path="/actions"
                    element={<ProtectedRoute><ActionItems /></ProtectedRoute>}
                />
                <Route path="/statistics" element={<Navigate to="/dashboard" replace />} />

                <Route path="/" element={<Navigate to="/dashboard" replace />} />
                <Route path="*" element={<Navigate to="/dashboard" replace />} />
            </Routes>
        </BrowserRouter>
    );
}

export default App;