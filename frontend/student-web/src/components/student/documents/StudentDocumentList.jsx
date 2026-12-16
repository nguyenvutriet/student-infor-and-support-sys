import { useEffect, useState } from 'react'
import { useNavigate } from 'react-router-dom'
import Card from '../../commom/Card'
import Icon from '../../commom/Icon'
import ValidityBadge from '../../staff/documents/ValidityBadge'
import {
  fmtDate, listDocumentDepartments, listVisibleDocumentPage, VALIDITY_LABEL,
} from '../../../api/studentDocumentApi'

const PAGE_SIZE = 8

export default function StudentDocumentList() {
  const navigate = useNavigate()
  const [departments, setDepartments] = useState([])
  const [departmentId, setDepartmentId] = useState('')
  const [keyword, setKeyword] = useState('')
  const [validity, setValidity] = useState('ALL')
  const [page, setPage] = useState(1)
  const [state, setState] = useState({ status: 'loading', docs: [], totalElements: 0, totalPages: 0 })
  const [reloadKey, setReloadKey] = useState(0)

  useEffect(() => {
    listDocumentDepartments().then(setDepartments).catch(() => setDepartments([]))
  }, [])

  useEffect(() => {
    let alive = true
    const t = setTimeout(() => {
      setState((s) => ({ ...s, status: 'loading' }))
      listVisibleDocumentPage({
        departmentId,
        keyword,
        validity,
        pageNumber: page - 1,
        pageSize: PAGE_SIZE,
      })
        .then((data) => alive && setState({
          status: 'ok',
          docs: data.content,
          totalElements: data.totalElements,
          totalPages: Math.max(1, data.totalPages),
        }))
        .catch(() => alive && setState({ status: 'error', docs: [], totalElements: 0, totalPages: 0 }))
    }, keyword ? 350 : 0)
    return () => { alive = false; clearTimeout(t) }
  }, [departmentId, keyword, validity, page, reloadKey])

  const pages = state.totalPages || 1
  const current = Math.min(page, pages)
  const rows = state.docs

  const reset = () => { setKeyword(''); setValidity('ALL'); setDepartmentId(''); setPage(1) }

  return (
    <Card className="sdoc-card" title="Tất cả văn bản">
      <div className="sdoc-toolbar">
        <label className="sdoc-search">
          <Icon name="search" size={18} />
          <input
            type="text" placeholder="Tìm theo số hiệu hoặc tiêu đề..."
            value={keyword} onChange={(e) => { setKeyword(e.target.value); setPage(1) }}
          />
          {keyword && <button type="button" aria-label="Xóa tìm kiếm" onClick={() => { setKeyword(''); setPage(1) }}><Icon name="x" size={15} /></button>}
        </label>
        <select className="doc-input sdoc-select" value={departmentId} onChange={(e) => { setDepartmentId(e.target.value); setPage(1) }} aria-label="Lọc theo đơn vị">
          <option value="">Tất cả đơn vị</option>
          {departments.map((d) => <option key={d.departmentId} value={d.departmentId}>{d.name}</option>)}
        </select>
        <select className="doc-input sdoc-select" value={validity} onChange={(e) => { setValidity(e.target.value); setPage(1) }} aria-label="Lọc theo hiệu lực">
          <option value="ALL">Tất cả hiệu lực</option>
          {Object.entries(VALIDITY_LABEL).map(([k, label]) => <option key={k} value={k}>{label}</option>)}
        </select>
        <button type="button" className="ute-btn ute-btn--light sdoc-reset" onClick={reset}>Đặt lại</button>
      </div>

      {state.status === 'loading' && <div className="doc-state">Đang tải...</div>}

      {state.status === 'error' && (
        <div className="doc-state">
          <strong>Không thể tải danh sách văn bản</strong>
          <button type="button" className="ute-btn" onClick={() => setReloadKey((k) => k + 1)}>Thử lại</button>
        </div>
      )}

      {state.status === 'ok' && state.totalElements === 0 && (
        <div className="doc-state"><strong>Chưa có văn bản phù hợp</strong></div>
      )}

      {state.status === 'ok' && state.totalElements > 0 && rows.length === 0 && (
        <div className="doc-state">
          <strong>Không tìm thấy văn bản phù hợp</strong>
          <p>Thử thay đổi từ khóa hoặc bộ lọc.</p>
        </div>
      )}

      {state.status === 'ok' && rows.length > 0 && (
        <>
          <div className="sdoc-results-head"><span>Văn bản mới nhất</span><strong>{state.totalElements} kết quả</strong></div>
          <div className="sdoc-grid">
            {rows.map((d) => (
              <article className="sdoc-item" key={d.id}>
                <div className="sdoc-item__top">
                  <span className="sdoc-item__number"><Icon name="file" size={16} />{d.docNumber}</span>
                  <ValidityBadge validity={d.validity} />
                </div>
                <button type="button" className="sdoc-item__title" onClick={() => navigate(`/student/documents/${d.id}`)}>
                  {d.title}
                </button>
                <div className="sdoc-item__meta">
                  <span><Icon name="building" size={15} />{d.department || 'Chưa cập nhật đơn vị'}</span>
                  <span><Icon name="calendar" size={15} />{fmtDate(d.createAt)}</span>
                </div>
                <button type="button" className="sdoc-item__open" onClick={() => navigate(`/student/documents/${d.id}`)}>
                  Xem chi tiết <Icon name="arrowRight" size={16} />
                </button>
              </article>
            ))}
          </div>
          {pages > 1 && (
            <div className="sdoc-pager">
              <button type="button" className="ute-btn ute-btn--light" disabled={current === 1} onClick={() => setPage(current - 1)}>‹ Trước</button>
              <span>Trang {current} / {pages} · {state.totalElements} văn bản</span>
              <button type="button" className="ute-btn ute-btn--light" disabled={current === pages} onClick={() => setPage(current + 1)}>Sau ›</button>
            </div>
          )}
        </>
      )}
    </Card>
  )
}
