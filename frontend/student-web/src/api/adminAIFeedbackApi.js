
import api from './api'

export const adminAIFeedbackApi = {
    list: async (params = {}) => {
        const response = await api.get('/admin/ai-feedbacks', { params })
        return response.data
    },

    review: async (id, data) => {
        const response = await api.patch(
            `/admin/ai-feedbacks/${id}/review`,
            data
        )
        return response.data
    },
}
