import { NavLink, useNavigate } from "react-router-dom";
import { useAuth } from "../context/useAuth";
import Button from "./Button";

const NAV_ITEMS = [
    { to: "/dashboard", label: "Dashboard" },
    { to: "/upload", label: "Upload" },
    { to: "/meeting", label: "New Notes" },
    { to: "/history", label: "Meetings" },
    { to: "/summary", label: "AI Summary" },
    { to: "/actions", label: "Action Items" },
];

function Navbar() {
    const { user, logout } = useAuth();
    const navigate = useNavigate();

    const handleLogout = async () => {
        await logout();
        navigate("/login", { replace: true });
    };

    return (
        <header className="topbar">
            <NavLink to="/dashboard" className="topbar-brand">
                <span className="brand-dot" />
                <span>Meeting Summary AI</span>
            </NavLink>

            <nav className="topbar-nav" aria-label="Main navigation">
                {NAV_ITEMS.map((item) => (
                    <NavLink
                        key={item.to}
                        to={item.to}
                        className={({ isActive }) =>
                            `nav-link ${isActive ? "nav-link-active" : ""}`.trim()
                        }
                    >
                        {item.label}
                    </NavLink>
                ))}
            </nav>

            <div className="topbar-user">
                {user && (
                    <span className="user-pill">
                        {user.fullName || user.email}
                    </span>
                )}
                <Button variant="secondary" size="sm" onClick={handleLogout}>
                    Logout
                </Button>
            </div>
        </header>
    );
}

export default Navbar;