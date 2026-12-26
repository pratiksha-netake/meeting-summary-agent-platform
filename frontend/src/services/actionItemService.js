import API from "../api/axiosConfig";

const actionItemService = {
    getActionItems: async ({ status = "", meetingId = null } = {}) => {
        const params = {};
        if (status) params.status = status;
        if (meetingId) params.meetingId = meetingId;

        const response = await API.get("/api/action-items", { params });
        return response.data;
    },

    createActionItem: async (actionItemData) => {
        const response = await API.post("/api/action-items", actionItemData);
        return response.data;
    },

    updateStatus: async (id, status) => {
        const response = await API.patch(`/api/action-items/${id}/status`, null, {
            params: { status },
        });
        return response.data;
    },

    deleteActionItem: async (id) => {
        await API.delete(`/api/action-items/${id}`);
    },
};

export default actionItemService;