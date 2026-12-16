
import api from "./api";

export const adminAIDocumentApi = {
    // Lấy tất cả tài liệu
    getAll: async () => {
        const response = await api.get("/ai/documents");
        return response.data;
    },

    // Lọc tài liệu theo trạng thái
    getByStatus: async (status) => {
        const response = await api.get(`/ai/documents/status/${status}`);
        return response.data;
    },

    // Xem chi tiết tài liệu
    getDetail: async (documentId) => {
        const response = await api.get(`/ai/documents/${documentId}`);
        return response.data;
    },

    // Phê duyệt tài liệu
    approve: async (documentId) => {
        const response = await api.post(
            `/ai/documents/${documentId}/approve`
        );
        return response.data;
    },

    // Từ chối tài liệu
    reject: async (documentId) => {
        const response = await api.post(
            `/ai/documents/${documentId}/reject`
        );
        return response.data;
    },

    // Lưu trữ tài liệu
    archive: async (documentId) => {
        const response = await api.post(
            `/ai/documents/${documentId}/archive`
        );
        return response.data;
    },

    // Upload tài liệu
    upload: async (file, data) => {
        const formData = new FormData();

        formData.append("file", file);
        formData.append(
            "data",
            new Blob([JSON.stringify(data)], {
                type: "application/json"
            })
        );

        const response = await api.post("/ai/documents", formData);
        return response.data;
    }
};
