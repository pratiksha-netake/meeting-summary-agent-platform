import API from "../api/axiosConfig";

const meetingService = {
    createMeeting: async (meetingData) => {
        const response = await API.post("/api/meetings", meetingData);
        return response.data;
    },

    uploadTranscript: async (file) => {
        const formData = new FormData();
        formData.append("file", file);

        const response = await API.post("/api/meetings/upload", formData, {
            timeout: 60000,
        });
        return response.data;
    },

    getMeetings: async (keyword = "") => {
        const params = keyword?.trim() ? { keyword: keyword.trim() } : {};
        const response = await API.get("/api/meetings", { params });
        return response.data;
    },

    getMeeting: async (id) => {
        const response = await API.get(`/api/meetings/${id}`);
        return response.data;
    },

    deleteMeeting: async (id) => {
        await API.delete(`/api/meetings/${id}`);
    },

    downloadReport: async (id) => {
        const response = await API.get(`/api/meetings/${id}/download`, {
            responseType: "blob",
        });
        return response.data;
    },
};

export default meetingService;