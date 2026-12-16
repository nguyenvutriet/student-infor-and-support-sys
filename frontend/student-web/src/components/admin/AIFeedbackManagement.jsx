
import { useEffect, useMemo, useState } from 'react'
import Card, { PageHead, SearchField } from '../commom/Card'
import { adminAIFeedbackApi } from '../../api/adminAIFeedbackApi'
import '../../styles/ai-feedback-management.css'

const RATING_LABEL = {
    POSITIVE: 'Tích cực',
    NEGATIVE: 'Tiêu cực',
}

const REASON_LABEL = {
    INACCURATE: 'Thông tin không chính xác',
    INCOMPLETE: 'Câu trả lời chưa đầy đủ',
    IRRELEVANT: 'Không liên quan',
    OUTDATED: 'Thông tin lỗi thời',
    NO_SOURCE: 'Không có nguồn tham khảo',
    OTHER: 'Lý do khác',
}

const STATUS_LABEL = {
    PENDING: 'Chờ xem xét',
    REVIEWED: 'Đã xem xét',
    RESOLVED: 'Đã giải quyết',
    REJECTED: 'Không xử lý',
}

function formatDate(value) {
    if (!value) return 'Chưa có'

    return new Date(value).toLocaleString('vi-VN', {
        hour: '2-digit',
        minute: '2-digit',
        day: '2-digit',
        month: '2-digit',
        year: 'numeric',
    })
}

function normalizeFeedback(item) {
    return {
        id: item.feedbackId ?? item.id,
        messageId: item.messageId ?? item.message?.messageId,
        userId: item.userId ?? item.user?.userId,
        userName: item.userName ?? item.user?.fullName ?? 'Không xác định',
        rating: item.rating,
        reason: item.reason,
        comment: item.comment,
        reviewStatus: item.reviewStatus ?? 'PENDING',
        createdAt: item.createdAt,
        questionContent: item.questionContent ?? '',
        messageContent:
            item.messageContent ?? item.message?.content ?? '',
        reviewer: item.reviewerName ?? item.reviewedBy?.fullName,
        reviewedAt: item.reviewedAt,
    }
}

export default function AIFeedbackManagement() {
    const [feedbacks, setFeedbacks] = useState([])
    const [loading, setLoading] = useState(true)
    const [error, setError] = useState('')
    const [notice, setNotice] = useState('')

    const [search, setSearch] = useState('')
    const [ratingFilter, setRatingFilter] = useState('ALL')
    const [statusFilter, setStatusFilter] = useState('ALL')

    const [selectedFeedback, setSelectedFeedback] = useState(null)
    const [reviewStatus, setReviewStatus] = useState('REVIEWED')
    const [saving, setSaving] = useState(false)

    async function loadFeedbacks() {
        try {
            const data = await adminAIFeedbackApi.list();

            const rows = Array.isArray(data)
                ? data
                : data?.content ?? data?.data ?? [];

            setFeedbacks(rows.map(normalizeFeedback));
            setError('');
        } catch (e) {
            setError(
                e.response?.data?.message ||
                e.message ||
                'Không thể tải danh sách phản hồi AI.'
            );
        } finally {
            setLoading(false);
        }
    }

    function handleRefresh() {
        setLoading(true);
        loadFeedbacks();
    }

    useEffect(() => {
        Promise.resolve().then(() => {
            loadFeedbacks();
        });
    }, []);

    const filteredFeedbacks = useMemo(() => {
        const keyword = search.trim().toLowerCase()

        return feedbacks.filter((item) => {
            const matchKeyword =
                !keyword ||
                [
                    item.userId,
                    item.userName,
                    item.comment,
                    item.messageContent,
                ].some((value) =>
                    String(value || '').toLowerCase().includes(keyword)
                )

            const matchRating =
                ratingFilter === 'ALL' ||
                item.rating === ratingFilter

            const matchStatus =
                statusFilter === 'ALL' ||
                item.reviewStatus === statusFilter

            return matchKeyword && matchRating && matchStatus
        })
    }, [feedbacks, search, ratingFilter, statusFilter])

    const stats = {
        total: feedbacks.length,
        positive: feedbacks.filter(
            item => item.rating === 'POSITIVE'
        ).length,
        negative: feedbacks.filter(
            item => item.rating === 'NEGATIVE'
        ).length,
        pending: feedbacks.filter(
            item => item.reviewStatus === 'PENDING'
        ).length,
    }

    function openDetail(item) {
        setSelectedFeedback(item)
        setReviewStatus(
            item.reviewStatus === 'PENDING'
                ? 'REVIEWED'
                : item.reviewStatus
        )
        setError('')
        setNotice('')
    }

    function closeDetail() {
        if (!saving) {
            setSelectedFeedback(null)
        }
    }

    async function handleReview() {
        if (!selectedFeedback) return

        setSaving(true)
        setError('')
        setNotice('')

        try {
            await adminAIFeedbackApi.review(selectedFeedback.id, {
                reviewStatus,
            })

            setNotice('Đã cập nhật trạng thái phản hồi.')

            setSelectedFeedback(null)
            await loadFeedbacks()
        } catch (e) {
            setError(
                e.response?.data?.message ||
                e.message ||
                'Không thể cập nhật phản hồi.'
            )
        } finally {
            setSaving(false)
        }
    }

    return (
        <div className="ai-feedback-page">
            <PageHead
                title="Quản lý phản hồi AI"
                subtitle="Theo dõi và xem xét đánh giá của sinh viên đối với câu trả lời từ trợ lý AI."
            />

            <section className="aif-stats">
                <div className="aif-stat">
                    <div className="aif-stat__top">
                        <span>Tổng phản hồi</span>
                        <span className="aif-stat__icon">01</span>
                    </div>
                    <strong>{stats.total}</strong>
                    <small>Tổng số đánh giá từ người dùng</small>
                </div>

                <div className="aif-stat aif-stat--positive">
                    <div className="aif-stat__top">
                        <span>Đánh giá tích cực</span>
                        <span className="aif-stat__icon">02</span>
                    </div>
                    <strong>{stats.positive}</strong>
                    <small>Câu trả lời được đánh giá tốt</small>
                </div>

                <div className="aif-stat aif-stat--negative">
                    <div className="aif-stat__top">
                        <span>Đánh giá tiêu cực</span>
                        <span className="aif-stat__icon">03</span>
                    </div>
                    <strong>{stats.negative}</strong>
                    <small>Câu trả lời cần được cải thiện</small>
                </div>

                <div className="aif-stat aif-stat--pending">
                    <div className="aif-stat__top">
                        <span>Chờ xem xét</span>
                        <span className="aif-stat__icon">04</span>
                    </div>
                    <strong>{stats.pending}</strong>
                    <small>Phản hồi chưa được xem xét</small>
                </div>
            </section>

            <Card title="Danh sách phản hồi">
                <div className="aif-toolbar">
                    <div className="aif-search">
                        <SearchField
                            placeholder="Tìm mã sinh viên, nội dung phản hồi..."
                            value={search}
                            onChange={setSearch}
                        />
                    </div>

                    <div className="aif-filters">
                        <select
                            className="aif-filter"
                            value={ratingFilter}
                            onChange={e => setRatingFilter(e.target.value)}
                        >
                            <option value="ALL">Tất cả đánh giá</option>
                            <option value="POSITIVE">Tích cực</option>
                            <option value="NEGATIVE">Tiêu cực</option>
                        </select>

                        <select
                            className="aif-filter"
                            value={statusFilter}
                            onChange={e => setStatusFilter(e.target.value)}
                        >
                            <option value="ALL">Tất cả trạng thái</option>
                            <option value="PENDING">Chờ xem xét</option>
                            <option value="REVIEWED">Đã xem xét</option>
                            <option value="RESOLVED">Đã giải quyết</option>
                            <option value="REJECTED">Không xử lý</option>
                        </select>

                        <button
                            type="button"
                            className="aif-refresh"
                            onClick={handleRefresh}
                            disabled={loading}
                        >
                            ↻ Làm mới
                        </button>
                    </div>
                </div>

                {notice && (
                    <div className="aif-message aif-message--success">
                        {notice}
                    </div>
                )}

                {error && !selectedFeedback && (
                    <div className="aif-message aif-message--error">
                        {error}
                    </div>
                )}

                {loading ? (
                    <div className="aif-loading">
                        <span className="aif-spinner" />
                        Đang tải danh sách phản hồi...
                    </div>
                ) : (
                    <>
                        <div className="ute-tablewrap aif-table-wrapper">
                            <table className="ute-table aif-table">
                                <thead>
                                    <tr>
                                        <th>Người đánh giá</th>
                                        <th>Đánh giá</th>
                                        <th>Lý do</th>
                                        <th>Thời gian</th>
                                        <th>Trạng thái</th>
                                        <th>Thao tác</th>
                                    </tr>
                                </thead>

                                <tbody>
                                    {filteredFeedbacks.map(item => (
                                        <tr key={item.id}>
                                            <td>
                                                <strong className="aif-user">
                                                    {item.userName}
                                                </strong>
                                                <small className="aif-user-id">
                                                    {item.userId}
                                                </small>
                                            </td>

                                            <td>
                                                <span className={`aif-rating aif-rating--${item.rating?.toLowerCase()}`}>
                                                    {item.rating === 'POSITIVE'
                                                        ? '👍 Tích cực'
                                                        : '👎 Tiêu cực'}
                                                </span>
                                            </td>

                                            <td>
                                                {REASON_LABEL[item.reason] ||
                                                    (item.reason ? item.reason : 'Không có')}
                                            </td>

                                            <td>{formatDate(item.createdAt)}</td>

                                            <td>
                                                <span className={`aif-status aif-status--${item.reviewStatus?.toLowerCase()}`}>
                                                    {STATUS_LABEL[item.reviewStatus] ||
                                                        item.reviewStatus}
                                                </span>
                                            </td>

                                            <td>
                                                <button
                                                    type="button"
                                                    className="aif-detail-button"
                                                    onClick={() => openDetail(item)}
                                                >
                                                    Xem chi tiết
                                                </button>
                                            </td>
                                        </tr>
                                    ))}

                                    {!filteredFeedbacks.length && (
                                        <tr>
                                            <td colSpan="6" className="aif-empty">
                                                <strong>Không tìm thấy phản hồi</strong>
                                                <span>
                                                    Thử thay đổi từ khóa hoặc bộ lọc.
                                                </span>
                                            </td>
                                        </tr>
                                    )}
                                </tbody>
                            </table>
                        </div>

                        <div className="aif-footer">
                            Hiển thị {filteredFeedbacks.length} / {feedbacks.length} phản hồi
                        </div>
                    </>
                )}
            </Card>

            {selectedFeedback && (
                <div
                    className="aif-modal-backdrop"
                    onMouseDown={e => {
                        if (e.target === e.currentTarget) closeDetail()
                    }}
                >
                    <div className="aif-modal">
                        <div className="aif-modal__head">
                            <div>
                                <span className="aif-eyebrow">
                                    KIỂM TRA CHẤT LƯỢNG AI
                                </span>
                                <h2>Chi tiết phản hồi</h2>
                                <p>
                                    Mã phản hồi #{selectedFeedback.id}
                                </p>
                            </div>

                            <button
                                type="button"
                                className="aif-close"
                                onClick={closeDetail}
                                disabled={saving}
                            >
                                ×
                            </button>
                        </div>

                        <div className="aif-detail-grid">
                            <div>
                                <label>Người đánh giá</label>
                                <p>{selectedFeedback.userName}</p>
                            </div>

                            <div>
                                <label>Mã sinh viên</label>
                                <p>{selectedFeedback.userId}</p>
                            </div>

                            <div>
                                <label>Mã tin nhắn AI</label>
                                <p>#{selectedFeedback.messageId ?? 'N/A'}</p>
                            </div>

                            <div>
                                <label>Thời gian đánh giá</label>
                                <p>{formatDate(selectedFeedback.createdAt)}</p>
                            </div>
                        </div>

                        {/* Câu hỏi của sinh viên */}
                        <div className="aif-detail-section">
                            <label>Câu hỏi của sinh viên</label>

                            <div className="aif-content">
                                {selectedFeedback.questionContent ||
                                    'Không tìm thấy câu hỏi của sinh viên.'}
                            </div>
                        </div>

                        <div className="aif-detail-section">
                            <label>Câu trả lời của AI</label>
                            <div className="aif-content">
                                {selectedFeedback.messageContent ||
                                    'Không có nội dung câu trả lời.'}
                            </div>
                        </div>

                        <div className="aif-detail-section">
                            <label>Đánh giá của sinh viên</label>
                            <span className={`aif-rating aif-rating--${selectedFeedback.rating?.toLowerCase()}`}>
                                {RATING_LABEL[selectedFeedback.rating]}
                            </span>
                        </div>

                        {selectedFeedback.reason && (
                            <div className="aif-detail-section">
                                <label>Lý do</label>
                                <p>
                                    {REASON_LABEL[selectedFeedback.reason] ||
                                        selectedFeedback.reason}
                                </p>
                            </div>
                        )}

                        <div className="aif-detail-section">
                            <label>Ý kiến bổ sung</label>
                            <div className="aif-content">
                                {selectedFeedback.comment || 'Sinh viên không để lại bình luận.'}
                            </div>
                        </div>

                        <div className="aif-review-section">
                            <label htmlFor="aif-review-status">
                                Trạng thái xử lý
                            </label>

                            <select
                                id="aif-review-status"
                                value={reviewStatus}
                                onChange={e => setReviewStatus(e.target.value)}
                            >
                                <option value="REVIEWED">Đã xem xét</option>
                                <option value="RESOLVED">Đã giải quyết</option>
                                <option value="REJECTED">Không xử lý</option>
                            </select>
                        </div>

                        {error && (
                            <div className="aif-message aif-message--error">
                                {error}
                            </div>
                        )}

                        <div className="aif-modal-actions">
                            <button
                                type="button"
                                className="ute-btn ute-btn--light"
                                onClick={closeDetail}
                                disabled={saving}
                            >
                                Đóng
                            </button>

                            <button
                                type="button"
                                className="ute-btn"
                                onClick={handleReview}
                                disabled={saving}
                            >
                                {saving ? 'Đang cập nhật...' : 'Lưu trạng thái'}
                            </button>
                        </div>
                    </div>
                </div>
            )}
        </div>
    )
}
