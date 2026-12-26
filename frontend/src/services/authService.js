import API from "../api/axiosConfig";

const authService = {
    register: async (userData) => {
        const response = await API.post("/auth/register", userData);
        return response.data;
    },

    login: async (credentials) => {
        const response = await API.post("/auth/login", credentials);
        return response.data;
    },

    getProfile: async () => {
        const response = await API.get("/auth/me");
        return response.data;
    },
};

export default authService;