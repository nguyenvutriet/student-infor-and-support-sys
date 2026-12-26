import { useEffect, useState } from 'react'
import { FiChevronLeft, FiChevronRight } from 'react-icons/fi'
import Card, { DataTable } from '../../commom/Card'
import ValidityBadge from './ValidityBadge'
import { listDocumentPage, STATUS_LABEL, VALIDITY_LABEL, fmtDate } from '../../../api/staffDocumentApi.js'

const PAGE_SIZE = 10

export default function DocumentList({ onOpen, onCreate, onEdit }) {
  const [keyword, setKeyword] = useState('')
  const [statusFilter, setStatusFilter] = useState('ALL')
  const [validityFilter, setValidityFilter] = useState('ALL')
  const [page, setPage] = useState(1)
  const [retry, setRetry] = useState(0)
  const [state, setState] = useState({
    status: 'loading',
    docs: [],
    totalElements: 0,
    totalPages: 0,
  })
  const queryKey = JSON.stringify([keyword, page, retry, statusFilter, validityFilter])
  const isLoading = state.queryKey !== queryKey

  useEffect(() => {
    let active = true

    listDocumentPage({
      page,
      size: PAGE_SIZE,
      keyword,
      status: statusFilter,
      validity: validityFilter,
    })
        .then((result) => {
          if (!active) return
          const totalPages = Math.max(1, result.totalPages)
          if (page > totalPages) {
            setPage(totalPages)
            return
          }
          setState({
            status: 'ok',
            docs: result.content,
            totalElements: result.totalElements,
            totalPages,
            queryKey,
          })
        })
        .catch(() => {
          if (active) setState((current) => ({ ...current, status: 'error', queryKey }))
        })

    return () => {
      active = false
    }
  }, [keyword, page, queryKey, retry, statusFilter, validityFilter])

  const columns = [
    { key: 'docNumber', title: 'Số hiệu' },
    { key: 'title', title: 'Tiêu đề', render: (d) => <button type="button" className="doc-link" onClick={() => onOpen(d.id)}>{d.title}</button> },
    { key: 'createAt', title: 'Ngày đăng', render: (d) => fmtDate(d.createAt) },
    { key: 'validity', title: 'Hiệu lực', render: (d) => <ValidityBadge validity={d.validity} /> },
    { key: 'status', title: 'Trạng thái', render: (d) => <span className={`doc-badge doc-badge--${d.status.toLowerCase()}`}>{STATUS_LABEL[d.status]}</span> },
    { key: 'actions', title: 'Thao tác', render: (d) => <button type="button" className="ute-btn ute-btn--light" onClick={() => onEdit(d.id)}>Cập nhật</button> },
  ]

  return (
      <Card title="Danh sách văn bản của đơn vị" action={<button type="button" className="ute-btn" onClick={onCreate}>+ Đăng tải văn bản</button>}>
        {isLoading && state.status !== 'ok' && <div className="doc-state">Đang tải...</div>}
            <div className="doc-filter">
              <div className="doc-filter__search">
                <input
                    type="text"
                    className="doc-input"
                    placeholder="Tìm theo số hiệu hoặc tiêu đề văn bản..."
                    value={keyword}
                    onChange={(e) => {
                      setKeyword(e.target.value)
                      setPage(1)
                    }}
                />
              </div>

              <div className="doc-filter__status">
                <select
                    className="doc-input"
                    value={statusFilter}
                    onChange={(e) => {
                      setStatusFilter(e.target.value)
                      setPage(1)
                    }}
                >
                  <option value="ALL">Tất cả trạng thái</option>
                  <option value="VISIBLE">Hiển thị</option>
                  <option value="HIDDEN">Ẩn</option>
                </select>
              </div>

              <div className="doc-filter__status">
                <select
                    className="doc-input"
                    value={validityFilter}
                    onChange={(e) => {
                      setValidityFilter(e.target.value)
                      setPage(1)
                    }}
                >
                  <option value="ALL">Tất cả hiệu lực</option>
                  {Object.entries(VALIDITY_LABEL).map(([k, label]) => <option key={k} value={k}>{label}</option>)}
                </select>
              </div>

              <button
                  type="button"
                  className="ute-btn ute-btn--light"
                  onClick={() => {
                    setKeyword('')
                    setStatusFilter('ALL')
                    setValidityFilter('ALL')
                    setPage(1)
                  }}
              >
                Đặt lại
              </button>
            </div>

        {!isLoading && state.status === 'error' && (
            <div className="doc-state">
              <strong>Không thể tải danh sách văn bản</strong>
              <button type="button" className="ute-btn" onClick={() => setRetry((value) => value + 1)}>Thử lại</button>
            </div>
        )}

        {!isLoading && state.status === 'ok' && state.totalElements === 0 && !keyword.trim() && statusFilter === 'ALL' && validityFilter === 'ALL' && (
            <div className="doc-state"><strong>Chưa có văn bản nào được đăng tải</strong></div>
        )}

        {state.status === 'ok' && state.docs.length > 0 && (
            <>
              <div aria-busy={isLoading}>
                <DataTable columns={columns} rows={state.docs} />
              </div>
              <nav className="doc-pagination" aria-label="Phân trang văn bản" aria-busy={isLoading}>
                <span>
                  Hiển thị {(page - 1) * PAGE_SIZE + 1}–{Math.min(page * PAGE_SIZE, state.totalElements)} trong {state.totalElements} văn bản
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

        {!isLoading && state.status === 'ok' &&
            state.totalElements === 0 &&
            (keyword.trim() || statusFilter !== 'ALL' || validityFilter !== 'ALL') && (
                <div className="doc-state">
                  <strong>Không tìm thấy văn bản phù hợp</strong>
                  <p>Thử thay đổi từ khóa hoặc trạng thái lọc.</p>
                </div>
            )}
      </Card>
  )
}