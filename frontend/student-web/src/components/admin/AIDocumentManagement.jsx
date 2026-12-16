
import { useEffect, useMemo, useState } from "react";
import Card, { PageHead, SearchField } from "../commom/Card";
import { adminAIDocumentApi } from "../../api/adminAIDocumentApi";
import "../../styles/ai-document-management.css";

const PAGE_SIZE = 8;

const STATUS_LABEL = {
    PENDING: "Chờ duyệt",
    PROCESSING: "Đang xử lý",
    APPROVED: "Đã duyệt",
    REJECTED: "Đã từ chối",
    FAILED: "Thất bại",
    ARCHIVED: "Đã lưu trữ",
};

const STATUS_CLASS = {
    PENDING: "ad-status--pending",
    PROCESSING: "ad-status--processing",
    APPROVED: "ad-status--approved",
    REJECTED: "ad-status--rejected",
    FAILED: "ad-status--failed",
    ARCHIVED: "ad-status--archived",
};

const formatDate = (value) => {
    if (!value) return "Chưa có";

    const date = new Date(value);

    if (Number.isNaN(date.getTime())) return "Chưa có";

    return date.toLocaleString("vi-VN", {
        day: "2-digit",
        month: "2-digit",
        year: "numeric",
        hour: "2-digit",
        minute: "2-digit",
    });
};

const formatFileSize = (size) => {
    if (!size) return "";

    if (size < 1024 * 1024) {
        return `${(size / 1024).toFixed(1)} KB`;
    }

    return `${(size / (1024 * 1024)).toFixed(2)} MB`;
};

export default function AIDocumentManagement() {
    const [documents, setDocuments] = useState([]);

    const [keyword, setKeyword] = useState("");
    const [statusFilter, setStatusFilter] = useState("ALL");
    const [categoryFilter, setCategoryFilter] = useState("ALL");

    const [currentPage, setCurrentPage] = useState(1);

    const [loading, setLoading] = useState(true);
    const [uploading, setUploading] = useState(false);
    const [processingId, setProcessingId] = useState(null);

    const [error, setError] = useState("");
    const [notice, setNotice] = useState("");

    const [selectedDocument, setSelectedDocument] = useState(null);
    const [showUploadModal, setShowUploadModal] = useState(false);

    const [uploadForm, setUploadForm] = useState({
        title: "",
        category: "",
        description: "",
        file: null,
    });

    // =========================================
    // LOAD DATA
    // =========================================

    const fetchDocuments = async () => {
        try {
            const data = await adminAIDocumentApi.getAll();

            setDocuments(Array.isArray(data) ? data : []);
            setError("");
        } catch (err) {
            console.error("Lỗi tải tài liệu AI:", err);

            setError(
                err.response?.data?.message ||
                "Không thể tải danh sách tài liệu."
            );
        } finally {
            setLoading(false);
        }
    };

    const handleRefresh = () => {
        setLoading(true);
        fetchDocuments();
    };

    useEffect(() => {
        Promise.resolve().then(() => {
            fetchDocuments();
        });
    }, []);

    // =========================================
    // STATISTICS
    // =========================================

    const statistics = useMemo(() => ({
        total: documents.length,

        pending: documents.filter(
            (doc) => doc.status === "PENDING"
        ).length,

        processing: documents.filter(
            (doc) => doc.status === "PROCESSING"
        ).length,

        approved: documents.filter(
            (doc) => doc.status === "APPROVED"
        ).length,

        rejected: documents.filter(
            (doc) => doc.status === "REJECTED"
        ).length,

        failed: documents.filter(
            (doc) => doc.status === "FAILED"
        ).length,

        archived: documents.filter(
            (doc) => doc.status === "ARCHIVED"
        ).length,
    }), [documents]);

    // =========================================
    // CATEGORY FILTER
    // =========================================

    const categories = useMemo(() => {
        return [
            ...new Set(
                documents
                    .map((doc) => doc.category)
                    .filter(Boolean)
            ),
        ];
    }, [documents]);

    // =========================================
    // SEARCH + FILTER
    // =========================================

    const filteredDocuments = useMemo(() => {
        const searchValue = keyword.trim().toLowerCase();

        return documents.filter((doc) => {
            const matchesSearch =
                !searchValue ||
                [
                    doc.documentId,
                    doc.title,
                    doc.fileName,
                    doc.category,
                    doc.uploadedByName,
                    doc.description,
                ].some((value) =>
                    String(value ?? "")
                        .toLowerCase()
                        .includes(searchValue)
                );

            const matchesStatus =
                statusFilter === "ALL" ||
                doc.status === statusFilter;

            const matchesCategory =
                categoryFilter === "ALL" ||
                doc.category === categoryFilter;

            return (
                matchesSearch &&
                matchesStatus &&
                matchesCategory
            );
        }).sort((a, b) => {
            const dateA = new Date(a.createdAt || 0).getTime();
            const dateB = new Date(b.createdAt || 0).getTime();

            return dateB - dateA;
        });
    }, [
        documents,
        keyword,
        statusFilter,
        categoryFilter,
    ]);

    // =========================================
    // PAGINATION
    // =========================================

    const totalPages = Math.max(
        1,
        Math.ceil(filteredDocuments.length / PAGE_SIZE)
    );

    const currentPageSafe = Math.min(
        currentPage,
        totalPages
    );

    const paginatedDocuments = filteredDocuments.slice(
        (currentPageSafe - 1) * PAGE_SIZE,
        currentPageSafe * PAGE_SIZE
    );

    // =========================================
    // DETAIL
    // =========================================

    const openDetail = async (document) => {
        try {
            setError("");

            const detail = await adminAIDocumentApi.getDetail(
                document.documentId
            );

            setSelectedDocument(detail);
        } catch (err) {
            console.error("Lỗi tải chi tiết tài liệu:", err);

            setError(
                err.response?.data?.message ||
                "Không thể tải chi tiết tài liệu."
            );
        }
    };

    const closeDetail = () => {
        if (processingId !== null) return;

        setSelectedDocument(null);
    };

    // =========================================
    // APPROVE DOCUMENT
    // =========================================

    const handleApprove = async (document) => {
        const confirmed = window.confirm(
            `Bạn có chắc muốn phê duyệt tài liệu "${document.title}"?`
        );

        if (!confirmed) return;

        try {
            setProcessingId(document.documentId);
            setError("");
            setNotice("");

            await adminAIDocumentApi.approve(
                document.documentId
            );

            setSelectedDocument(null);

            setNotice("Đã gửi yêu cầu phê duyệt tài liệu.");

            await fetchDocuments();
        } catch (err) {
            console.error("Lỗi phê duyệt tài liệu:", err);

            setError(
                err.response?.data?.message ||
                "Không thể phê duyệt tài liệu."
            );
        } finally {
            setProcessingId(null);
        }
    };

    // =========================================
    // REJECT DOCUMENT
    // =========================================

    const handleReject = async (document) => {
        const confirmed = window.confirm(
            `Bạn có chắc muốn từ chối tài liệu "${document.title}"?`
        );

        if (!confirmed) return;

        try {
            setProcessingId(document.documentId);
            setError("");
            setNotice("");

            await adminAIDocumentApi.reject(
                document.documentId
            );

            setSelectedDocument(null);

            setNotice("Đã từ chối tài liệu.");

            await fetchDocuments();
        } catch (err) {
            console.error("Lỗi từ chối tài liệu:", err);

            setError(
                err.response?.data?.message ||
                "Không thể từ chối tài liệu."
            );
        } finally {
            setProcessingId(null);
        }
    };

    // =========================================
    // ARCHIVE DOCUMENT
    // =========================================

    const handleArchive = async (document) => {
        const confirmed = window.confirm(
            `Bạn có chắc muốn lưu trữ tài liệu "${document.title}"?`
        );

        if (!confirmed) return;

        try {
            setProcessingId(document.documentId);
            setError("");
            setNotice("");

            await adminAIDocumentApi.archive(document.documentId);

            setSelectedDocument(null);

            setNotice("Đã lưu trữ tài liệu thành công.");

            await fetchDocuments();

        } catch (err) {
            console.error("Lỗi lưu trữ tài liệu:", err);

            setError(
                err.response?.data?.message ||
                "Không thể lưu trữ tài liệu."
            );
        } finally {
            setProcessingId(null);
        }
    };

    // =========================================
    // UPLOAD DOCUMENT
    // =========================================

    const resetUploadForm = () => {
        setUploadForm({
            title: "",
            category: "",
            description: "",
            file: null,
        });
    };

    const handleUpload = async (event) => {
        event.preventDefault();

        if (!uploadForm.file) {
            setError("Vui lòng chọn file tài liệu.");
            return;
        }

        if (!uploadForm.title.trim()) {
            setError("Vui lòng nhập tiêu đề tài liệu.");
            return;
        }

        if (!uploadForm.category.trim()) {
            setError("Vui lòng nhập danh mục tài liệu.");
            return;
        }

        try {
            setUploading(true);
            setError("");
            setNotice("");

            const request = {
                title: uploadForm.title.trim(),
                category: uploadForm.category.trim(),
                description: uploadForm.description.trim(),
            };

            await adminAIDocumentApi.upload(
                uploadForm.file,
                request
            );

            setShowUploadModal(false);

            resetUploadForm();

            setNotice(
                "Tải tài liệu lên thành công. Tài liệu đang chờ duyệt."
            );

            await fetchDocuments();
        } catch (err) {
            console.error("Lỗi tải tài liệu:", err);

            setError(
                err.response?.data?.message ||
                "Không thể tải tài liệu lên."
            );
        } finally {
            setUploading(false);
        }
    };

    // =========================================
    // RENDER STATUS
    // =========================================

    const renderStatus = (status) => {
        return (
            <span className={`ad-status ${STATUS_CLASS[status] || ""}`}>
                <span className="ad-status__dot" />

                {STATUS_LABEL[status] || status || "Không xác định"}
            </span>
        );
    };

    // =========================================
    // RENDER
    // =========================================

    return (
        <div className="ai-document-page">

            {/* PAGE HEADER */}
            <PageHead
                title="Quản lý tài liệu AI"
                subtitle="Quản lý tài liệu kiến thức được sử dụng trong hệ thống chatbot AI."
            />

            {/* STATISTICS */}
            <section className="ad-stats">

                <div className="ad-stat">
                    <div className="ad-stat__top">
                        <span>Tổng tài liệu</span>
                        <span className="ad-stat__symbol">01</span>
                    </div>

                    <strong>{statistics.total}</strong>

                    <small>Tất cả tài liệu trong hệ thống</small>
                </div>

                <div className="ad-stat ad-stat--pending">
                    <div className="ad-stat__top">
                        <span>Chờ duyệt</span>
                        <span className="ad-stat__symbol">02</span>
                    </div>

                    <strong>{statistics.pending}</strong>

                    <small>Đang chờ ADMIN phê duyệt</small>
                </div>

                <div className="ad-stat ad-stat--processing">
                    <div className="ad-stat__top">
                        <span>Đang xử lý</span>
                        <span className="ad-stat__symbol">03</span>
                    </div>

                    <strong>{statistics.processing}</strong>

                    <small>Đang trích xuất dữ liệu</small>
                </div>

                <div className="ad-stat ad-stat--approved">
                    <div className="ad-stat__top">
                        <span>Đã duyệt</span>
                        <span className="ad-stat__symbol">04</span>
                    </div>

                    <strong>{statistics.approved}</strong>

                    <small>Đã đưa vào kho tri thức AI</small>
                </div>

            </section>

            {/* DOCUMENT LIST */}
            <Card
                title="Danh sách tài liệu"
                action={
                    <div className="ad-card-actions">

                        <button
                            type="button"
                            className="ute-btn ute-btn--light"
                            onClick={handleRefresh}
                            disabled={loading}
                        >
                            ↻ Làm mới
                        </button>

                        <button
                            type="button"
                            className="ute-btn"
                            onClick={() => {
                                setError("");
                                setShowUploadModal(true);
                            }}
                        >
                            + Tải tài liệu lên
                        </button>

                    </div>
                }
            >

                {/* TOOLBAR */}
                <div className="ad-toolbar">

                    <div className="ad-toolbar__search">
                        <SearchField
                            value={keyword}
                            onChange={(value) => {
                                setKeyword(value);
                                setCurrentPage(1);
                            }}
                            placeholder="Tìm tên tài liệu, danh mục, người tải lên..."
                        />
                    </div>

                    <div className="ad-toolbar__filters">

                        <select
                            className="ad-filter"
                            value={statusFilter}
                            onChange={(e) => {
                                setStatusFilter(e.target.value);
                                setCurrentPage(1);
                            }}
                        >
                            <option value="ALL">
                                Tất cả trạng thái
                            </option>

                            <option value="PENDING">
                                Chờ duyệt
                            </option>

                            <option value="PROCESSING">
                                Đang xử lý
                            </option>

                            <option value="APPROVED">
                                Đã duyệt
                            </option>

                            <option value="REJECTED">
                                Đã từ chối
                            </option>

                            <option value="FAILED">
                                Thất bại
                            </option>

                            <option value="ARCHIVED">
                                Đã lưu trữ
                            </option>
                        </select>

                        <select
                            className="ad-filter"
                            value={categoryFilter}
                            onChange={(e) =>{
                                setCategoryFilter(e.target.value);
                                setCurrentPage(1);
                            }}
                        >
                            <option value="ALL">
                                Tất cả danh mục
                            </option>

                            {categories.map((category) => (
                                <option
                                    key={category}
                                    value={category}
                                >
                                    {category}
                                </option>
                            ))}
                        </select>

                    </div>
                </div>

                {/* NOTIFICATION */}
                {notice && (
                    <div className="ad-message ad-message--success">
                        {notice}
                    </div>
                )}

                {error && (
                    <div className="ad-message ad-message--error">
                        {error}
                    </div>
                )}

                {/* TABLE */}
                {loading ? (
                    <div className="ad-loading">
                        Đang tải danh sách tài liệu...
                    </div>
                ) : (
                    <>

                        <div className="ute-tablewrap">
                            <table className="ute-table ad-table">

                                <colgroup>
                                    <col style={{ width: "8%" }} />
                                    <col style={{ width: "23%" }} />
                                    <col style={{ width: "12%" }} />
                                    <col style={{ width: "15%" }} />
                                    <col style={{ width: "15%" }} />
                                    <col style={{ width: "8%" }} />
                                    <col style={{ width: "11%" }} />
                                    <col style={{ width: "8%" }} />
                                </colgroup>

                                <thead>
                                    <tr>
                                        <th>Mã tài liệu</th>
                                        <th>Tài liệu</th>
                                        <th>Danh mục</th>
                                        <th>Người tải lên</th>
                                        <th>Ngày tải</th>
                                        <th>Chunks</th>
                                        <th>Trạng thái</th>
                                        <th>Thao tác</th>
                                    </tr>
                                </thead>

                                <tbody>

                                    {paginatedDocuments.map((doc) => (
                                        <tr key={doc.documentId}>

                                            <td>
                                                <strong className="ad-document-id">
                                                    #{doc.documentId}
                                                </strong>
                                            </td>

                                            <td>
                                                <div className="ad-document-name">

                                                    <strong title={doc.title}>
                                                        {doc.title || "Chưa có tiêu đề"}
                                                    </strong>

                                                    <small title={doc.fileName}>
                                                        {doc.fileName || "Không có tên file"}
                                                    </small>

                                                </div>
                                            </td>

                                            <td>
                                                <span className="ad-category">
                                                    {doc.category || "Chưa phân loại"}
                                                </span>
                                            </td>

                                            <td>
                                                {doc.uploadedByName || "Không xác định"}
                                            </td>

                                            <td>
                                                {formatDate(doc.createdAt)}
                                            </td>

                                            <td>
                                                <strong className="ad-chunk-count">
                                                    {doc.chunkCount ?? 0}
                                                </strong>
                                            </td>

                                            <td>
                                                {renderStatus(doc.status)}
                                            </td>

                                            <td>
                                                <button
                                                    type="button"
                                                    className="ad-link"
                                                    onClick={() => openDetail(doc)}
                                                >
                                                    Chi tiết
                                                </button>
                                            </td>

                                        </tr>
                                    ))}

                                    {paginatedDocuments.length === 0 && (
                                        <tr>
                                            <td colSpan="8" className="ad-empty">
                                                <strong>
                                                    Không tìm thấy tài liệu
                                                </strong>

                                                <span>
                                                    Thử thay đổi từ khóa hoặc bộ lọc.
                                                </span>
                                            </td>
                                        </tr>
                                    )}

                                </tbody>
                            </table>
                        </div>

                        {/* Phân trang */}
                        {filteredDocuments.length > 0 && (
                            <div className="cr-pagination">
                                <span>
                                    Hiển thị{" "}
                                    {(currentPageSafe - 1) * PAGE_SIZE + 1}
                                    {" - "}
                                    {Math.min(
                                        currentPageSafe * PAGE_SIZE,
                                        filteredDocuments.length
                                    )}
                                    {" / "}
                                    {filteredDocuments.length} tài liệu
                                </span>

                                <div className="cr-pagination__controls">
                                    <button
                                        type="button"
                                        disabled={currentPageSafe <= 1}
                                        onClick={() =>
                                            setCurrentPage((p) => Math.max(1, p - 1))
                                        }
                                    >
                                        Trước
                                    </button>

                                    <strong>
                                        {currentPageSafe} / {totalPages}
                                    </strong>

                                    <button
                                        type="button"
                                        disabled={currentPageSafe >= totalPages}
                                        onClick={() =>
                                            setCurrentPage((p) =>
                                                Math.min(totalPages, p + 1)
                                            )
                                        }
                                    >
                                        Sau
                                    </button>
                                </div>
                            </div>
                        )}

                    </>
                )}

            </Card>
            
            {/* DOCUMENT DETAIL MODAL */}
            {selectedDocument && (
                <div
                    className="cr-modal-backdrop"
                    onMouseDown={(e) => {
                        if (e.target === e.currentTarget && processingId === null) {
                            closeDetail();
                        }
                    }}
                >
                    <div className="cr-modal">
                        <div className="cr-modal-head">
                            <div>
                                <span className="cr-modal-eyebrow">
                                    KHO TRI THỨC AI
                                </span>

                                <h2>Chi tiết tài liệu</h2>

                                <p>
                                    Thông tin tài liệu được quản lý trong hệ thống chatbot AI.
                                </p>
                            </div>

                            <button
                                type="button"
                                className="cr-modal-close"
                                onClick={closeDetail}
                                disabled={processingId !== null}
                            >
                                ×
                            </button>
                        </div>

                        <div className="cr-detail">
                            <div className="cr-detail-item">
                                <label>Mã tài liệu</label>
                                <p>#{selectedDocument.documentId}</p>
                            </div>

                            <div className="cr-detail-item">
                                <label>Danh mục</label>
                                <p>{selectedDocument.category || "Chưa phân loại"}</p>
                            </div>

                            <div className="cr-detail-item cr-detail-item--full">
                                <label>Tiêu đề tài liệu</label>
                                <p>{selectedDocument.title || "Không có"}</p>
                            </div>

                            <div className="cr-detail-item cr-detail-item--full">
                                <label>Tên file</label>
                                <p>{selectedDocument.fileName || "Không có"}</p>
                            </div>

                            <div className="cr-detail-item">
                                <label>Loại file</label>
                                <p>{selectedDocument.fileType || "Không rõ"}</p>
                            </div>

                            <div className="cr-detail-item">
                                <label>Phiên bản</label>
                                <p>{selectedDocument.version ?? 1}</p>
                            </div>

                            <div className="cr-detail-item">
                                <label>Người tải lên</label>
                                <p>{selectedDocument.uploadedByName || "Không xác định"}</p>
                            </div>

                            <div className="cr-detail-item">
                                <label>Ngày tải lên</label>
                                <p>{formatDate(selectedDocument.createdAt)}</p>
                            </div>

                            <div className="cr-detail-item">
                                <label>Số lượng chunks</label>
                                <p>{selectedDocument.chunkCount ?? 0}</p>
                            </div>

                            <div className="cr-detail-item">
                                <label>Trạng thái</label>
                                <p>{renderStatus(selectedDocument.status)}</p>
                            </div>

                            <div className="cr-detail-item">
                                <label>Người duyệt</label>
                                <p>{selectedDocument.approvedByName || "Chưa duyệt"}</p>
                            </div>

                            <div className="cr-detail-item">
                                <label>Thời gian duyệt</label>
                                <p>{formatDate(selectedDocument.approvedAt)}</p>
                            </div>

                            <div className="cr-detail-item cr-detail-item--full">
                                <label>Mô tả tài liệu</label>
                                <div className="cr-detail-content">
                                    {selectedDocument.description || "Không có mô tả."}
                                </div>
                            </div>

                            {selectedDocument.fileUrl && (
                                <div className="cr-detail-item cr-detail-item--full">
                                    <label>Tài liệu đính kèm</label>

                                    <a
                                        href={selectedDocument.fileUrl}
                                        target="_blank"
                                        rel="noreferrer"
                                        className="ad-link"
                                    >
                                        ↗ Mở tài liệu
                                    </a>
                                </div>
                            )}
                        </div>

                        <div className="cr-modal-actions">
                            <button
                                type="button"
                                className="ute-btn ute-btn--light"
                                onClick={closeDetail}
                                disabled={processingId !== null}
                            >
                                Đóng
                            </button>

                            {selectedDocument.status === "PENDING" && (
                                <>
                                    <button
                                        type="button"
                                        className="ute-btn ute-btn--light"
                                        disabled={processingId !== null}
                                        onClick={() => handleReject(selectedDocument)}
                                    >
                                        Từ chối
                                    </button>

                                    <button
                                        type="button"
                                        className="ute-btn"
                                        disabled={processingId !== null}
                                        onClick={() => handleApprove(selectedDocument)}
                                    >
                                        {processingId !== null
                                            ? "Đang xử lý..."
                                            : "Phê duyệt"}
                                    </button>
                                </>
                            )}

                            {selectedDocument.status === "APPROVED" && (
                                <button
                                    type="button"
                                    className="ute-btn ute-btn--light"
                                    disabled={processingId !== null}
                                    onClick={() => handleArchive(selectedDocument)}
                                >
                                    {processingId !== null
                                        ? "Đang xử lý..."
                                        : "Lưu trữ tài liệu"}
                                </button>
                            )}
                        </div>
                    </div>
                </div>
            )}
            
            {/* UPLOAD DOCUMENT MODAL */}
            {showUploadModal && (
                <div
                    className="cr-modal-backdrop"
                    onMouseDown={(e) => {
                        if (e.target === e.currentTarget && !uploading) {
                            setShowUploadModal(false);
                        }
                    }}
                >
                    <form
                        className="cr-modal cr-upload-modal"
                        onSubmit={handleUpload}
                    >
                        <div className="cr-modal-head">
                            <div>
                                <span className="cr-modal-eyebrow">
                                    KHO TRI THỨC AI
                                </span>

                                <h2>Tải tài liệu lên</h2>

                                <p>
                                    Thêm tài liệu kiến thức vào hệ thống chatbot AI.
                                    Tài liệu mới sẽ được đưa vào danh sách chờ duyệt.
                                </p>
                            </div>

                            <button
                                type="button"
                                className="cr-modal-close"
                                onClick={() => {
                                    setShowUploadModal(false);
                                    resetUploadForm();
                                }}
                                disabled={uploading}
                            >
                                ×
                            </button>
                        </div>

                        <div className="cr-detail">
                            <div className="cr-detail-item cr-detail-item--full">
                                <label htmlFor="ad-title">
                                    Tiêu đề tài liệu <b>*</b>
                                </label>

                                <input
                                    id="ad-title"
                                    type="text"
                                    value={uploadForm.title}
                                    onChange={(e) =>
                                        setUploadForm({
                                            ...uploadForm,
                                            title: e.target.value,
                                        })
                                    }
                                    placeholder="Nhập tiêu đề tài liệu"
                                    required
                                />
                            </div>

                            <div className="cr-detail-item cr-detail-item--full">
                                <label htmlFor="ad-category">
                                    Danh mục <b>*</b>
                                </label>

                                <input
                                    id="ad-category"
                                    type="text"
                                    value={uploadForm.category}
                                    onChange={(e) =>
                                        setUploadForm({
                                            ...uploadForm,
                                            category: e.target.value,
                                        })
                                    }
                                    placeholder="Ví dụ: Quy chế đào tạo"
                                    required
                                />
                            </div>

                            <div className="cr-detail-item cr-detail-item--full">
                                <label htmlFor="ad-description">
                                    Mô tả tài liệu
                                </label>

                                <textarea
                                    id="ad-description"
                                    rows={4}
                                    value={uploadForm.description}
                                    onChange={(e) =>
                                        setUploadForm({
                                            ...uploadForm,
                                            description: e.target.value,
                                        })
                                    }
                                    placeholder="Mô tả nội dung tài liệu..."
                                />
                            </div>

                            <div className="cr-detail-item cr-detail-item--full">
                                <label htmlFor="ad-file">
                                    File tài liệu <b>*</b>
                                </label>

                                <input
                                    id="ad-file"
                                    type="file"
                                    accept=".pdf,.docx,.jpg,.jpeg,.png"
                                    onChange={(e) =>
                                        setUploadForm({
                                            ...uploadForm,
                                            file: e.target.files?.[0] || null,
                                        })
                                    }
                                    required
                                />

                                {uploadForm.file && (
                                    <small>
                                        {uploadForm.file.name}
                                        {" · "}
                                        {formatFileSize(uploadForm.file.size)}
                                    </small>
                                )}
                            </div>
                        </div>

                        <div className="cr-modal-actions">
                            <button
                                type="button"
                                className="ute-btn ute-btn--light"
                                disabled={uploading}
                                onClick={() => {
                                    setShowUploadModal(false);
                                    resetUploadForm();
                                }}
                            >
                                Hủy
                            </button>

                            <button
                                type="submit"
                                className="ute-btn"
                                disabled={uploading}
                            >
                                {uploading
                                    ? "Đang tải lên..."
                                    : "Tải tài liệu lên"}
                            </button>
                        </div>
                    </form>
                </div>
            )}


        </div>
    );
}
