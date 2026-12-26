import axios from "axios";

const BASE_URL = import.meta.env.VITE_API_BASE_URL || "http://localhost:8083";

const API = axios.create({
    baseURL: BASE_URL,
    timeout: 30000,
    headers: {
        Accept: "application/json",
    },
});

let refreshPromise = null;

const clearAuthStorage = () => {
    localStorage.removeItem("accessToken");
    localStorage.removeItem("refreshToken");
    localStorage.removeItem("user");
    window.dispatchEvent(new Event("auth:logout"));
};

const isAuthEndpoint = (url = "") =>
    url.includes("/auth/login") ||
    url.includes("/auth/register") ||
    url.includes("/auth/refresh") ||
    url.includes("/auth/logout");

// Attach access token on every request
API.interceptors.request.use(
    (config) => {
        const token = localStorage.getItem("accessToken");
        if (token) {
            config.headers.Authorization = `Bearer ${token}`;
        }
        return config;
    },
    (error) => Promise.reject(error)
);

// Silently refresh expired access tokens on 401
API.interceptors.response.use(
    (response) => response,
    async (error) => {
        const originalRequest = error.config;

        if (
            error.response?.status === 401 &&
            originalRequest &&
            !originalRequest._retry &&
            !isAuthEndpoint(originalRequest.url)
        ) {
            const refreshToken = localStorage.getItem("refreshToken");
            if (!refreshToken) {
                clearAuthStorage();
                if (window.location.pathname !== "/login") {
                    window.location.replace("/login");
                }
                return Promise.reject(error);
            }

            originalRequest._retry = true;

            try {
                if (!refreshPromise) {
                    refreshPromise = axios
                        .post(`${BASE_URL}/auth/refresh`, { refreshToken })
                        .then((res) => res.data)
                        .finally(() => {
                            refreshPromise = null;
                        });
                }

                const data = await refreshPromise;

                localStorage.setItem("accessToken", data.accessToken);
                localStorage.setItem("refreshToken", data.refreshToken);
                localStorage.setItem(
                    "user",
                    JSON.stringify({
                        userId: data.userId,
                        fullName: data.fullName,
                        email: data.email,
                    })
                );
                window.dispatchEvent(new Event("auth:updated"));

                originalRequest.headers.Authorization = `Bearer ${data.accessToken}`;
                return API(originalRequest);
            } catch (refreshError) {
                clearAuthStorage();
                if (window.location.pathname !== "/login") {
                    window.location.replace("/login");
                }
                return Promise.reject(refreshError);
            }
        }

        return Promise.reject(error);
    }
);

export default API;