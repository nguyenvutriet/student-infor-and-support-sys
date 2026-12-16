import { PageHead } from '../../commom/Card'
import StudentDocumentList from './StudentDocumentList'
import StudentDocumentDetail from './StudentDocumentDetail'
import '../../../styles/documents.css'
import '../../../styles/student-documents.css'

export default function StudentDocuments({ view = 'list' }) {
  return (
    <>
      <PageHead
        title={view === 'detail' ? 'Chi tiết văn bản' : 'Kho văn bản'}
        subtitle={view === 'detail' ? 'Xem đầy đủ nội dung và tài liệu đính kèm' : 'Tra cứu văn bản, quy định và quyết định của nhà trường'}
      />
      {view === 'detail' ? <StudentDocumentDetail /> : <StudentDocumentList />}
    </>
  )
}
