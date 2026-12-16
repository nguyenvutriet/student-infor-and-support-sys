import { useEffect, useState } from 'react'
import { fetchBlobUrl, getPreviewKind, getPreviewSrc } from '../../utils/file'
import '../../styles/file-preview.css'

/**
 * Khung xem trước MỘT tập tin ngay trong giao diện (PDF, Word/Excel/PowerPoint, ảnh).
 * Component thuần hiển thị – không gọi API của module nào.
 *
 * - PDF / ảnh : tải nội dung về rồi nhúng bằng blob URL với đúng MIME, nên vẫn xem được
 *               khi máy chủ trả về octet-stream (file cũ không có đuôi trên Cloudinary).
 *               Nếu không tải được (vd: bị chặn CORS) thì thử nhúng trực tiếp đường dẫn.
 * - Office    : nhúng qua Office Online viewer (cần URL công khai, có đuôi .docx/.xlsx...).
 *
 * @param {{name?:string, url:string}} file   tập tin (đã chuẩn hóa)
 * @param {string}   height     chiều cao khung, mặc định '72vh'
 * @param {()=>void} onClose    có thì hiện nút "Đóng"
 * @param {ReactNode} extra     nội dung thêm trên thanh tiêu đề (vd: nút tải xuống)
 * @param {string}   className
 *
 * Nhớ truyền `key={file.id}` khi đổi tập tin để đặt lại trạng thái.
 */
export default function FilePreview({ file, height = '72vh', onClose, extra, className = '' }) {
    const url = file?.url
    const name = file?.name
    const kind = getPreviewKind({ url, name })
    const fileKey = `${url}|${name}`

    const [blob, setBlob] = useState({ key: null, src: null })
    const [loadedSrc, setLoadedSrc] = useState(null)

    useEffect(() => {
        if (!kind) return undefined
        if (kind !== 'pdf' && kind !== 'image') return undefined

        let cancelled = false
        let blobUrl = null
        fetchBlobUrl({ url, name })
            .then((u) => {
                if (cancelled) {
                    URL.revokeObjectURL(u)
                    return
                }
                setBlob({ key: fileKey, src: kind === 'pdf' ? `${u}#view=FitH` : u })
            })
            .catch(() => {
                if (cancelled) return
                setBlob({ key: fileKey, src: getPreviewSrc({ url, name }) })
            })

        return () => {
            cancelled = true
            if (blobUrl) URL.revokeObjectURL(blobUrl)
        }
    }, [kind, url, name, fileKey])

    if (!kind) return <p className="ute-preview__empty">Không hỗ trợ xem trước loại tập tin này.</p>

    let src = null;

    if (kind === 'office') {
        src = getPreviewSrc({ url, name });
    } else if (blob.key === fileKey) {
        src = blob.src;
    }
    const loaded = src !== null && loadedSrc === src

    return (
        <div className={`ute-preview ${className}`}>
            <div className="ute-preview__bar">
                <strong title={file.name}>{file.name}</strong>
                <span className="ute-preview__tools">
          {extra}
                    <a className="ute-preview__link" href={url} target="_blank" rel="noopener noreferrer">Mở ở tab mới</a>
                    {onClose && <button type="button" className="ute-preview__close" onClick={onClose}>Đóng</button>}
        </span>
            </div>

            <div className="ute-preview__body" style={{ '--preview-h': height }}>
                {(!src || !loaded) && <div className="ute-preview__loading">Đang tải bản xem trước...</div>}
                {src && (kind === 'image' ? (
                    <img className="ute-preview__img" src={src} alt={file.name || ''} onLoad={() => setLoadedSrc(src)} />
                ) : (
                    <iframe className="ute-preview__frame" title={`Xem trước ${file.name || ''}`} src={src} onLoad={() => setLoadedSrc(src)} />
                ))}
            </div>

            <p className="ute-preview__hint">Không hiển thị được? Hãy dùng “Mở ở tab mới” hoặc tải xuống.</p>
        </div>
    )
}