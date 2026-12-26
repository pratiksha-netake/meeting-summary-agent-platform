import API from "../api/axiosConfig";

const dashboardStatisticsService = {
    getStatistics: async () => {
        const response = await API.get("/api/dashboard/statistics");
        return response.data;
    },
};

export default dashboardStatisticsService;