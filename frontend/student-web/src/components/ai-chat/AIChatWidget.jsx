
import { useEffect, useRef, useState } from "react";
import {
    Bot,
    X,
    Minus,
    Send,
    Sparkles,
    GraduationCap,
    BookOpen,
    Clock,
    Plus,
    History,
    FileText,
    MessageSquare,
    ThumbsUp,
    ThumbsDown
} from "lucide-react";

import {
    sendAIMessage,
    getAIConversations,
    getAIConversationMessages,
    submitAIFeedback
} from "../../api/aiChatApi";

import "../../styles/AIChatWidget.css";

const suggestions = [
    {
        icon: <GraduationCap size={16} />,
        text: "Quy chế đào tạo"
    },
    {
        icon: <BookOpen size={16} />,
        text: "Hướng dẫn đăng ký học phần"
    },
    {
        icon: <Clock size={16} />,
        text: "Thông tin học phí"
    }
];

export default function AIChatWidget() {
    const [isOpen, setIsOpen] = useState(false);
    const [message, setMessage] = useState("");
    const [conversations, setConversations] = useState([]);
    const [showHistory, setShowHistory] = useState(false);
    const [historyLoading, setHistoryLoading] = useState(false);
    const [feedbackTargetId, setFeedbackTargetId] = useState(null);
    const [feedbackReason, setFeedbackReason] = useState("");
    const [feedbackComment, setFeedbackComment] = useState("");
    const [feedbackSubmitting, setFeedbackSubmitting] = useState(false);

    const feedbackReasons = [
        { value: "INACCURATE", label: "Thông tin không chính xác" },
        { value: "INCOMPLETE", label: "Câu trả lời chưa đầy đủ" },
        { value: "IRRELEVANT", label: "Không đúng câu hỏi" },
        { value: "OUTDATED", label: "Thông tin đã lỗi thời" },
        { value: "OTHER", label: "Lý do khác" }
    ];

    // ID hội thoại hiện tại
    const [conversationId, setConversationId] = useState(null);

    const [messages, setMessages] = useState([
        {
            id: 1,
            role: "assistant",
            content:
                "Xin chào! 👋 Mình là Trợ lý AI UTE.\n\nMình có thể hỗ trợ bạn tra cứu quy chế đào tạo, học phí, đăng ký học phần và các thông tin dành cho sinh viên."
        }
    ]);

    const [loading, setLoading] = useState(false);
    const messageEndRef = useRef(null);

    useEffect(() => {
        messageEndRef.current?.scrollIntoView({
            behavior: "smooth"
        });
    }, [messages, loading]);

    // Gửi câu hỏi đến Backend
    const sendMessage = async (text = message) => {
        const content = text.trim();

        if (!content || loading) return;

        const userMessage = {
            id: Date.now(),
            role: "user",
            content
        };

        setMessages(prev => [...prev, userMessage]);
        setMessage("");
        setLoading(true);

        try {
            const data = await sendAIMessage(
                conversationId,
                content
            );

            setConversationId(data.conversationId);

            const assistantMessage = data.assistantMessage;

            if (!assistantMessage) {
                throw new Error("Không nhận được câu trả lời từ AI");
            }

            setMessages(prev => [
                ...prev,
                {
                    id: assistantMessage.messageId || Date.now() + 1,
                    messageId: assistantMessage.messageId || null,
                    role: "assistant",
                    content: assistantMessage.content,
                    sources: assistantMessage.sources || [],
                    createdAt: assistantMessage.createdAt,
                    feedbackSubmitted: assistantMessage.feedbackSubmitted ?? false,
                    feedbackRating: assistantMessage.feedbackRating ?? null
                }
            ]);

            // Cập nhật danh sách hội thoại sau khi gửi
            loadConversations();

        } catch (error) {
            console.error("AI Chat Error:", error);

            setMessages(prev => [
                ...prev,
                {
                    id: Date.now() + 1,
                    role: "assistant",
                    content:
                        error.response?.data?.message ||
                        error.response?.data?.error ||
                        "Xin lỗi, hiện tại mình chưa thể xử lý câu hỏi. Bạn vui lòng thử lại nhé."
                }
            ]);

        } finally {
            setLoading(false);
        }
    };


    const loadConversations = async () => {
        try {
            setHistoryLoading(true);

            const data = await getAIConversations();

            setConversations(data || []);

        } catch (error) {
            console.error("Lỗi tải lịch sử hội thoại:", error);
        } finally {
            setHistoryLoading(false);
        }
    };

    const openConversation = async (id) => {
        if (loading) return;

        try {
            setLoading(true);

            const data = await getAIConversationMessages(id);

            setConversationId(id);

            setMessages(
                (data || []).map(msg => ({
                    id: msg.messageId,
                    messageId: msg.messageId,
                    role: msg.senderType?.toUpperCase() === "USER"
                        ? "user"
                        : "assistant",
                    content: msg.content,
                    sources: msg.sources || [],
                    createdAt: msg.createdAt,
                    feedbackSubmitted: msg.feedbackSubmitted ?? false,
                    feedbackRating: msg.feedbackRating ?? null
                }))
            );

            setShowHistory(false);

        } catch (error) {
            console.error("Lỗi tải tin nhắn:", error);
        } finally {
            setLoading(false);
        }
    };

    // Gửi đánh giá tích cực hoặc tiêu cực
    const handleFeedback = async (msg, rating) => {
        if (!msg.messageId || feedbackSubmitting) return;

        // Nếu đã đánh giá thì không gửi lại
        if (msg.feedbackSubmitted) return;

        // Đánh giá tiêu cực: mở biểu mẫu chọn lý do
        if (rating === "NEGATIVE") {
            setFeedbackTargetId(msg.messageId);
            setFeedbackReason("");
            setFeedbackComment("");
            return;
        }

        // Đánh giá tích cực: gửi ngay
        await submitFeedback(msg.messageId, rating);
    };

    // Gửi feedback lên Backend
    const submitFeedback = async (messageId, rating, reason = null) => {
        try {
            setFeedbackSubmitting(true);

            await submitAIFeedback({
                messageId,
                rating,
                reason,
                comment: rating === "NEGATIVE"
                    ? feedbackComment.trim()
                    : null
            });

            // Cập nhật trạng thái ngay trên giao diện
            setMessages(prev =>
                prev.map(msg =>
                    msg.messgaeId === messageId
                        ? {
                            ...msg,
                            feedbackSubmitted: true,
                            feedbackRating: rating
                        }
                        : msg
                )
            );

            setFeedbackTargetId(null);
            setFeedbackReason("");
            setFeedbackComment("");

        } catch (error) {
            console.error("Lỗi gửi feedback:", error);

            alert(
                error.response?.data?.message ||
                "Không thể gửi đánh giá. Vui lòng thử lại!"
            );
        } finally {
            setFeedbackSubmitting(false);
        }
    };

    // Xác nhận gửi đánh giá tiêu cực
    const handleSubmitNegativeFeedback = async (messageId) => {
        if (!feedbackReason) {
            alert("Vui lòng chọn lý do đánh giá.");
            return;
        }

        await submitFeedback(
            messageId,
            "NEGATIVE",
            feedbackReason
        );
    };

    const handleSubmit = (e) => {
        e.preventDefault();
        sendMessage();
    };

    // Tạo cuộc trò chuyện mới
    const handleNewConversation = () => {
        if (loading) return;

        setConversationId(null);
        setShowHistory(false);

        setMessages([
            {
                id: Date.now(),
                role: "assistant",
                content:
                    "Xin chào! 👋 Mình là Trợ lý AI UTE.\n\nBạn cần mình hỗ trợ vấn đề gì hôm nay?"
            }
        ]);
    };

    return (
        <div className="ai-widget">

            {/* CHAT WINDOW */}
            {isOpen && (
                <div className="ai-chat-window">

                    {/* HEADER */}
                    <div className="ai-chat-header">

                        <div className="ai-header-profile">
                            <div className="ai-avatar">
                                <Bot size={23} />
                                <span className="ai-online-dot" />
                            </div>

                            <div>
                                <h3>Trợ lý AI UTE</h3>
                                <span>Luôn sẵn sàng hỗ trợ bạn</span>
                            </div>
                        </div>

                        <div className="ai-header-actions">

                            <button
                                onClick={handleNewConversation}
                                title="Cuộc trò chuyện mới"
                                disabled={loading}
                            >
                                <Sparkles size={18} />
                            </button>

                            <button
                                onClick={() => {
                                    if (!showHistory) {
                                        loadConversations();
                                    }

                                    setShowHistory(prev => !prev);
                                }}
                                title="Lịch sử hội thoại"
                            >
                                <History size={18} />
                            </button>

                            <button
                                onClick={() => setIsOpen(false)}
                                title="Đóng"
                            >
                                <X size={19} />
                            </button>

                        </div>
                    </div>

                    {/* CHAT BODY */}                   
                    <div className="ai-chat-body">

                        {showHistory ? (

                            /* LỊCH SỬ HỘI THOẠI */
                            <div className="ai-history">

                                <div className="ai-history-heading">
                                    <h4>Lịch sử trò chuyện</h4>
                                    <span>{conversations.length} cuộc hội thoại</span>
                                </div>

                                {historyLoading ? (
                                    <p className="ai-history-empty">
                                        Đang tải lịch sử...
                                    </p>
                                ) : conversations.length === 0 ? (
                                    <p className="ai-history-empty">
                                        Bạn chưa có cuộc hội thoại nào.
                                    </p>
                                ) : (
                                    conversations.map(item => (
                                        <button
                                            className={`ai-history-item ${
                                                conversationId === item.conversationId
                                                    ? "active"
                                                    : ""
                                            }`}
                                            key={item.conversationId}
                                            onClick={() => openConversation(item.conversationId)}
                                        >
                                            <MessageSquare size={17} />

                                            <div>
                                                <strong>
                                                    {item.title || "Cuộc trò chuyện mới"}
                                                </strong>

                                                <span>
                                                    {item.lastMessage || "Chưa có tin nhắn"}
                                                </span>

                                                <small>
                                                    {item.messageCount || 0} tin nhắn
                                                </small>
                                            </div>
                                        </button>
                                    ))
                                )}

                            </div>

                        ) : (

                            /* NỘI DUNG CHAT */
                            <>
                                <div className="ai-date-label">
                                    HÔM NAY
                                </div>

                                {messages.map(msg => (

                                    <div
                                        key={msg.id}
                                        className={`ai-message-row ${msg.role}`}
                                    >

                                        {msg.role === "assistant" && (
                                            <div className="ai-message-avatar">
                                                <Bot size={17} />
                                            </div>
                                        )}

                                        <div className="ai-message-wrapper">

                                            <div className="ai-message-content">
                                                {msg.content}
                                            </div>

                                            {msg.role === "assistant" && msg.messageId && (
                                                <div className="ai-feedback">

                                                    {msg.feedbackSubmitted ? (
                                                        <div className="ai-feedback-done">
                                                            <span>✓ Bạn đã đánh giá câu trả lời này</span>
                                                            {msg.feedbackRating === "POSITIVE" && (
                                                                <ThumbsUp size={15} />
                                                            )}
                                                            {msg.feedbackRating === "NEGATIVE" && (
                                                                <ThumbsDown size={15} />
                                                            )}
                                                        </div>
                                                    ) : (
                                                        <>
                                                            <div className="ai-feedback-actions">

                                                                <button
                                                                    type="button"
                                                                    title="Hữu ích"
                                                                    disabled={feedbackSubmitting}
                                                                    onClick={() => handleFeedback(msg, "POSITIVE")}
                                                                >
                                                                    <ThumbsUp size={16} />
                                                                </button>

                                                                <button
                                                                    type="button"
                                                                    title="Chưa hữu ích"
                                                                    disabled={feedbackSubmitting}
                                                                    onClick={() => handleFeedback(msg, "NEGATIVE")}
                                                                >
                                                                    <ThumbsDown size={16} />
                                                                </button>
                                                            </div>

                                                            {feedbackTargetId === msg.id && (
                                                                <div className="ai-feedback-form">
                                                                    <strong>Điều gì chưa tốt trong câu trả lời?</strong>

                                                                    <div className="ai-feedback-reasons">
                                                                        {feedbackReasons.map(reason => (
                                                                            <label key={reason.value}>
                                                                                <input
                                                                                    type="radio"
                                                                                    name={`feedback-${msg.id}`}
                                                                                    value={reason.value}
                                                                                    checked={feedbackReason === reason.value}
                                                                                    onChange={(e) =>
                                                                                        setFeedbackReason(e.target.value)
                                                                                    }
                                                                                />
                                                                                {reason.label}
                                                                            </label>
                                                                        ))}
                                                                    </div>

                                                                    <textarea
                                                                        placeholder="Góp ý thêm (không bắt buộc)..."
                                                                        value={feedbackComment}
                                                                        onChange={(e) =>
                                                                            setFeedbackComment(e.target.value)
                                                                        }
                                                                        maxLength={2000}
                                                                    />

                                                                    <div className="ai-feedback-form-actions">
                                                                        <button
                                                                            type="button"
                                                                            onClick={() => setFeedbackTargetId(null)}
                                                                            disabled={feedbackSubmitting}
                                                                        >
                                                                            Hủy
                                                                        </button>

                                                                        <button
                                                                            type="button"
                                                                            onClick={() =>
                                                                                handleSubmitNegativeFeedback(msg.messageId)
                                                                            }
                                                                            disabled={feedbackSubmitting}
                                                                        >
                                                                            {feedbackSubmitting
                                                                                ? "Đang gửi..."
                                                                                : "Gửi đánh giá"}
                                                                        </button>
                                                                    </div>
                                                                </div>
                                                            )}
                                                        </>
                                                    )}

                                                </div>
                                            )}

                                            
                                        {/* NGUỒN TÀI LIỆU RAG */}
                                        {msg.role === "assistant" && msg.sources?.length > 0 && (

                                            <div className="ai-sources">

                                                <div className="ai-sources-title">
                                                    <FileText size={15} />
                                                    <span>Tài liệu tham khảo</span>
                                                    <span className="ai-sources-count">
                                                        {new Set(msg.sources.map(s => s.documentId)).size}
                                                    </span>
                                                </div>

                                                {Object.values(
                                                    msg.sources.reduce((groups, source) => {
                                                        const key = source.documentId;

                                                        if (!groups[key]) {
                                                            groups[key] = {
                                                                documentId: source.documentId,
                                                                documentTitle: source.documentTitle,
                                                                category: source.category,
                                                                pages: []
                                                            };
                                                        }

                                                        if (
                                                            source.pageNumber != null &&
                                                            !groups[key].pages.includes(source.pageNumber)
                                                        ) {
                                                            groups[key].pages.push(source.pageNumber);
                                                        }

                                                        return groups;
                                                    }, {})
                                                ).map(source => (

                                                    <div
                                                        className="ai-source-item"
                                                        key={source.documentId}
                                                    >
                                                        <div className="ai-source-icon">
                                                            <FileText size={19} />
                                                        </div>

                                                        <div className="ai-source-info">

                                                            <strong>{source.documentTitle}</strong>

                                                            <span>
                                                                {source.category || "Tài liệu học tập"}
                                                            </span>

                                                            {source.pages.length > 0 && (
                                                                <span className="ai-source-pages">
                                                                    Trang: {source.pages.sort((a, b) => a - b).join(", ")}
                                                                </span>
                                                            )}

                                                        </div>

                                                    </div>

                                                ))}

                                            </div>
                                        )}


                                        </div>

                                    </div>

                                ))}

                                {messages.length === 1 && (
                                    <div className="ai-suggestions">
                                        <p>Bạn có thể hỏi mình về:</p>

                                        {suggestions.map((item, index) => (
                                            <button
                                                key={index}
                                                onClick={() => sendMessage(item.text)}
                                            >
                                                {item.icon}
                                                <span>{item.text}</span>
                                            </button>
                                        ))}
                                    </div>
                                )}

                                {loading && (
                                    <div className="ai-message-row assistant">
                                        <div className="ai-message-avatar">
                                            <Bot size={17} />
                                        </div>

                                        <div className="ai-typing">
                                            <span />
                                            <span />
                                            <span />
                                        </div>
                                    </div>
                                )}

                                <div ref={messageEndRef} />
                            </>

                        )}

                    </div>

                    {/* INPUT */}
                    <form
                        className="ai-chat-input"
                        onSubmit={handleSubmit}
                    >

                        <input
                            type="text"
                            placeholder="Nhập câu hỏi của bạn..."
                            value={message}
                            onChange={(e) => setMessage(e.target.value)}
                            disabled={loading}
                            maxLength={5000}
                        />

                        <button
                            type="submit"
                            disabled={!message.trim() || loading}
                        >
                            <Send size={19} />
                        </button>

                    </form>

                    <div className="ai-chat-footer">
                        <Sparkles size={12} />
                        Được hỗ trợ bởi AI UTE
                    </div>

                </div>
            )}

            {/* FLOATING BUTTON */}
            {!isOpen && (
                <button
                    className="ai-floating-button"
                    onClick={() => setIsOpen(true)}
                    aria-label="Mở trợ lý AI"
                >
                    <Bot size={29} />

                    <span className="ai-floating-badge">
                        AI
                    </span>
                </button>
            )}

        </div>
    );
}
