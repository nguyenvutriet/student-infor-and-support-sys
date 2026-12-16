
import api from "./api";

// Gửi câu hỏi đến AI
export const sendAIMessage = async (conversationId, message) => {
    const response = await api.post("/ai/chat", {
        conversationId,
        message,
    });

    return response.data;
};

// Lấy danh sách hội thoại
export const getAIConversations = async () => {
    const response = await api.get("/ai/conversations");
    return response.data;
};

// Lấy lịch sử tin nhắn
export const getAIConversationMessages = async (conversationId) => {
    const response = await api.get(
        `/ai/conversations/${conversationId}/messages`
    );

    return response.data;
};

export const submitAIFeedback = async (data) => {
    const response = await api.post("/ai/feedback", data);
    return response.data;
};