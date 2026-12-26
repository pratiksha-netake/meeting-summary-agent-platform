import { useState } from "react";
import { Link, useLocation, useNavigate } from "react-router-dom";

import Card from "../components/Card";
import Button from "../components/Button";
import Loader from "../components/Loader";
import authService from "../services/authService";
import { useAuth } from "../context/useAuth";

function Login() {
    const navigate = useNavigate();
    const location = useLocation();
    const { login } = useAuth();

    const [formData, setFormData] = useState({ email: "", password: "" });
    const [loading, setLoading] = useState(false);
    const [error, setError] = useState("");

    const handleChange = (e) => {
        setFormData((prev) => ({ ...prev, [e.target.name]: e.target.value }));
        if (error) setError("");
    };

    const handleSubmit = async (e) => {
        e.preventDefault();
        if (loading) return;

        const email = formData.email.trim();
        if (!email || !formData.password) {
            setError("Please enter your email and password.");
            return;
        }

        setLoading(true);
        setError("");

        try {
            const response = await authService.login({
                email,
                password: formData.password,
            });

            login(response);

            const from = location.state?.from;
            const redirectPath =
                typeof from === "string" && from.startsWith("/") && !from.startsWith("//")
                    ? from
                    : "/dashboard";

            navigate(redirectPath, { replace: true });
        } catch (err) {
            setError(
                err.response?.data?.message ||
                    (err.request
                        ? "Unable to reach the server. Please check if backend services are running."
                        : err.message || "Login failed.")
            );
        } finally {
            setLoading(false);
        }
    };

    return (
        <div className="auth-page">
            <Card className="auth-card">
                <div className="auth-brand">
                    <span className="brand-dot" />
                    <span>Meeting Summary AI</span>
                </div>

                <h1 className="auth-title">Welcome back</h1>
                <p className="auth-subtitle">Sign in to manage meetings, AI summaries, and action items.</p>

                {location.state?.message && (
                    <div className="alert alert-success" role="status">
                        {location.state.message}
                    </div>
                )}

                {error && (
                    <div className="alert alert-error" role="alert">
                        {error}
                    </div>
                )}

                <form onSubmit={handleSubmit}>
                    <div className="form-group">
                        <label className="form-label" htmlFor="email">Email</label>
                        <input
                            id="email"
                            className="input"
                            type="email"
                            name="email"
                            placeholder="you@company.com"
                            value={formData.email}
                            onChange={handleChange}
                            autoComplete="email"
                            disabled={loading}
                            required
                        />
                    </div>

                    <div className="form-group">
                        <label className="form-label" htmlFor="password">Password</label>
                        <input
                            id="password"
                            className="input"
                            type="password"
                            name="password"
                            placeholder="Enter your password"
                            value={formData.password}
                            onChange={handleChange}
                            autoComplete="current-password"
                            disabled={loading}
                            required
                        />
                    </div>

                    {loading ? (
                        <Loader text="Signing in..." />
                    ) : (
                        <Button type="submit" className="w-full" style={{ width: "100%" }}>
                            Sign In
                        </Button>
                    )}
                </form>

                <p className="auth-footer">
                    Don&apos;t have an account? <Link to="/register">Create one</Link>
                </p>
            </Card>
        </div>
    );
}

export default Login;