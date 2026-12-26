import { useState } from "react";
import { Link, useNavigate } from "react-router-dom";

import Card from "../components/Card";
import Button from "../components/Button";
import Loader from "../components/Loader";
import authService from "../services/authService";

function Register() {
    const navigate = useNavigate();

    const [formData, setFormData] = useState({
        fullName: "",
        email: "",
        password: "",
    });
    const [loading, setLoading] = useState(false);
    const [error, setError] = useState("");

    const handleChange = (e) => {
        setFormData((prev) => ({ ...prev, [e.target.name]: e.target.value }));
        if (error) setError("");
    };

    const handleSubmit = async (e) => {
        e.preventDefault();
        if (loading) return;

        const fullName = formData.fullName.trim();
        const email = formData.email.trim();

        if (!fullName) return setError("Full name is required.");
        if (!email) return setError("Email is required.");
        if (formData.password.length < 8) {
            return setError("Password must be at least 8 characters.");
        }

        setLoading(true);
        setError("");

        try {
            await authService.register({
                fullName,
                email,
                password: formData.password,
            });

            navigate("/login", {
                replace: true,
                state: { message: "Account created successfully. Please sign in." },
            });
        } catch (err) {
            const fieldErrors = err.response?.data?.fieldErrors;
            const firstFieldError = fieldErrors ? Object.values(fieldErrors)[0] : null;
            setError(
                firstFieldError ||
                    err.response?.data?.message ||
                    "Registration failed. Please check your details."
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

                <h1 className="auth-title">Create your account</h1>
                <p className="auth-subtitle">Start turning meeting transcripts into structured action plans.</p>

                {error && (
                    <div className="alert alert-error" role="alert">
                        {error}
                    </div>
                )}

                <form onSubmit={handleSubmit}>
                    <div className="form-group">
                        <label className="form-label" htmlFor="fullName">Full Name</label>
                        <input
                            id="fullName"
                            className="input"
                            type="text"
                            name="fullName"
                            placeholder="Jane Doe"
                            maxLength={150}
                            value={formData.fullName}
                            onChange={handleChange}
                            autoComplete="name"
                            disabled={loading}
                            required
                        />
                    </div>

                    <div className="form-group">
                        <label className="form-label" htmlFor="email">Email</label>
                        <input
                            id="email"
                            className="input"
                            type="email"
                            name="email"
                            placeholder="jane@company.com"
                            maxLength={254}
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
                            placeholder="Minimum 8 characters"
                            minLength={8}
                            value={formData.password}
                            onChange={handleChange}
                            autoComplete="new-password"
                            disabled={loading}
                            required
                        />
                    </div>

                    {loading ? (
                        <Loader text="Creating account..." />
                    ) : (
                        <Button type="submit" style={{ width: "100%" }}>
                            Create Account
                        </Button>
                    )}
                </form>

                <p className="auth-footer">
                    Already have an account? <Link to="/login">Sign in</Link>
                </p>
            </Card>
        </div>
    );
}

export default Register;