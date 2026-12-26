import {
    createContext,
    useCallback,
    useEffect,
    useMemo,
    useState,
} from "react";
import API from "../api/axiosConfig";

const AuthContext = createContext(null);

const readStoredUser = () => {
    const token = localStorage.getItem("accessToken");
    const savedUser = localStorage.getItem("user");

    if (!token || !savedUser) {
        return null;
    }

    try {
        return JSON.parse(savedUser);
    } catch {
        localStorage.removeItem("user");
        return null;
    }
};

export const AuthProvider = ({ children }) => {
    const [accessToken, setAccessToken] = useState(() =>
        localStorage.getItem("accessToken")
    );
    const [user, setUser] = useState(readStoredUser);

    // Keep React state in sync with silent token refresh or forced logout
    useEffect(() => {
        const handleUpdated = () => {
            setAccessToken(localStorage.getItem("accessToken"));
            setUser(readStoredUser());
        };
        const handleLogout = () => {
            setAccessToken(null);
            setUser(null);
        };

        window.addEventListener("auth:updated", handleUpdated);
        window.addEventListener("auth:logout", handleLogout);
        return () => {
            window.removeEventListener("auth:updated", handleUpdated);
            window.removeEventListener("auth:logout", handleLogout);
        };
    }, []);

    const login = useCallback((authResponse) => {
        if (!authResponse?.accessToken || !authResponse?.refreshToken) {
            throw new Error("Invalid authentication response from server.");
        }

        const profile = {
            userId: authResponse.userId,
            fullName: authResponse.fullName,
            email: authResponse.email,
        };

        localStorage.setItem("accessToken", authResponse.accessToken);
        localStorage.setItem("refreshToken", authResponse.refreshToken);
        localStorage.setItem("user", JSON.stringify(profile));

        setAccessToken(authResponse.accessToken);
        setUser(profile);
    }, []);

    const logout = useCallback(async () => {
        const refreshToken = localStorage.getItem("refreshToken");

        localStorage.removeItem("accessToken");
        localStorage.removeItem("refreshToken");
        localStorage.removeItem("user");
        setAccessToken(null);
        setUser(null);

        if (refreshToken) {
            try {
                await API.post("/auth/logout", { refreshToken });
            } catch {
                // Best-effort revocation; local session is already cleared
            }
        }
    }, []);

    const value = useMemo(
        () => ({
            user,
            token: accessToken,
            login,
            logout,
            isAuthenticated: Boolean(accessToken),
        }),
        [user, accessToken, login, logout]
    );

    return (
        <AuthContext.Provider value={value}>
            {children}
        </AuthContext.Provider>
    );
};

export default AuthContext;