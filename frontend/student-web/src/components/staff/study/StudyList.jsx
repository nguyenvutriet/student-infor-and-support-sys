import { useEffect, useState } from 'react'
import { FiChevronLeft, FiChevronRight } from 'react-icons/fi'
import Card, { DataTable } from '../../commom/Card'
import { listStudyResourcePage, STATUS_LABEL, TYPE_LABEL, fmtDate } from '../../../api/staffStudyApi.js'

const PAGE_SIZE = 10

export default function StudyList({ onOpen, onCreate, onEdit }) {
  const [keyword, setKeyword] = useState('')
  const [typeFilter, setTypeFilter] = useState('ALL')
  const [statusFilter, setStatusFilter] = useState('ALL')
  const [page, setPage] = useState(1)
  const [retry, setRetry] = useState(0)
  const [state, setState] = useState({
    status: 'loading',
    items: [],
    totalElements: 0,
    totalPages: 0,
  })
  const queryKey = JSON.stringify([keyword, page, retry, statusFilter, typeFilter])
  const isLoading = state.queryKey !== queryKey

  useEffect(() => {
    let alive = true
    listStudyResourcePage({
      page,
      size: PAGE_SIZE,
      keyword,
      resourceType: typeFilter,
      status: statusFilter,
    })
      .then((result) => {
        if (!alive) return
        const totalPages = Math.max(1, result.totalPages)
        if (page > totalPages) {
          setPage(totalPages)
          return
        }
        setState({
          status: 'ok',
          items: result.content,
          totalElements: result.totalElements,
          totalPages,
          queryKey,
        })
      })
      .catch(() => alive && setState((current) => ({ ...current, status: 'error', queryKey })))
    return () => { alive = false }
  }, [keyword, page, queryKey, retry, statusFilter, typeFilter])

  const columns = [
    { key: 'title', title: 'Tiêu đề', render: (r) => <button type="button" className="doc-link" onClick={() => onOpen(r.id)}>{r.title}</button> },
    { key: 'resourceType', title: 'Loại', render: (r) => <span className={`doc-badge study-type--${(r.resourceType || '').toLowerCase()}`}>{TYPE_LABEL[r.resourceType] ?? r.resourceType}</span> },
    { key: 'files', title: 'Tập tin', render: (r) => r.files.length },
    { key: 'createAt', title: 'Ngày đăng', render: (r) => fmtDate(r.createAt) },
    { key: 'status', title: 'Trạng thái', render: (r) => <span className={`doc-badge doc-badge--${r.status.toLowerCase()}`}>{STATUS_LABEL[r.status]}</span> },
    { key: 'actions', title: 'Thao tác', render: (r) => <button type="button" className="ute-btn ute-btn--light" onClick={() => onEdit(r.id)}>Cập nhật</button> },
  ]

  return (
    <Card title="Tài liệu góc học tập" action={<button type="button" className="ute-btn" onClick={onCreate}>+ Đăng tải tài liệu</button>}>
      {isLoading && state.status !== 'ok' && <div className="doc-state">Đang tải...</div>}

        <div className="doc-filter">
          <div className="doc-filter__search">
            <input type="text" className="doc-input" placeholder="Tìm theo tiêu đề hoặc mô tả..." value={keyword} onChange={(e) => { setKeyword(e.target.value); setPage(1) }} />
          </div>
          <div className="doc-filter__status">
            <select className="doc-input" value={typeFilter} onChange={(e) => { setTypeFilter(e.target.value); setPage(1) }}>
              <option value="ALL">Tất cả loại</option>
              {Object.entries(TYPE_LABEL).map(([k, label]) => <option key={k} value={k}>{label}</option>)}
            </select>
          </div>
          <div className="doc-filter__status">
            <select className="doc-input" value={statusFilter} onChange={(e) => { setStatusFilter(e.target.value); setPage(1) }}>
              <option value="ALL">Tất cả trạng thái</option>
              <option value="VISIBLE">Hiển thị</option>
              <option value="HIDDEN">Ẩn</option>
            </select>
          </div>
          <button type="button" className="ute-btn ute-btn--light" onClick={() => { setKeyword(''); setTypeFilter('ALL'); setStatusFilter('ALL'); setPage(1) }}>Đặt lại</button>
        </div>

      {!isLoading && state.status === 'error' && (
        <div className="doc-state">
          <strong>Không thể tải danh sách tài liệu</strong>
          <button type="button" className="ute-btn" onClick={() => setRetry((value) => value + 1)}>Thử lại</button>
        </div>
      )}

      {!isLoading && state.status === 'ok' && state.totalElements === 0 && !keyword.trim() && typeFilter === 'ALL' && statusFilter === 'ALL' && (
        <div className="doc-state"><strong>Chưa có tài liệu nào được đăng tải</strong></div>
      )}

      {state.status === 'ok' && state.items.length > 0 && (
        <>
          <div aria-busy={isLoading}>
            <DataTable columns={columns} rows={state.items} />
          </div>
          <nav className="doc-pagination" aria-label="Phân trang tài liệu góc học tập" aria-busy={isLoading}>
            <span>
              Hiển thị {(page - 1) * PAGE_SIZE + 1}–{Math.min(page * PAGE_SIZE, state.totalElements)} trong {state.totalElements} tài liệu
            </span>
            <div className="doc-pagination__controls">
              <button type="button" onClick={() => setPage((current) => Math.max(1, current - 1))} disabled={isLoading || page <= 1} aria-label="Trang trước" title="Trang trước">
                <FiChevronLeft aria-hidden="true" />
              </button>
              <span aria-live="polite">Trang {page} / {state.totalPages}</span>
              <button type="button" onClick={() => setPage((current) => Math.min(state.totalPages, current + 1))} disabled={isLoading || page >= state.totalPages} aria-label="Trang sau" title="Trang sau">
                <FiChevronRight aria-hidden="true" />
              </button>
            </div>
          </nav>
        </>
      )}

      {!isLoading && state.status === 'ok' && state.totalElements === 0 && (keyword.trim() || typeFilter !== 'ALL' || statusFilter !== 'ALL') && (
        <div className="doc-state">
          <strong>Không tìm thấy tài liệu phù hợp</strong>
          <p>Thử thay đổi từ khóa hoặc bộ lọc.</p>
        </div>
      )}
    </Card>
  )
}