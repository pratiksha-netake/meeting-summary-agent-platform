import API from "../api/axiosConfig";

const summaryService = {
    generateSummary: async (meetingId) => {
        const response = await API.post(`/api/summaries/generate/${meetingId}`);
        return response.data;
    },

    getSummaryByMeeting: async (meetingId) => {
        const response = await API.get(`/api/summaries/meeting/${meetingId}`);
        return response.data;
    },

    getSummaryHistory: async () => {
        const response = await API.get("/api/summaries/history");
        return response.data;
    },

    downloadSummaryPDF: async (summaryId) => {
        const response = await API.get(`/api/summaries/download/${summaryId}`, {
            responseType: "blob",
        });
        return response.data;
    },
};

export default summaryService;