
import { useCallback, useEffect, useState } from 'react'
import { useDispatch, useSelector } from 'react-redux'
import { useNavigate } from 'react-router-dom'

import Topbar from '../commom/Topbar'
import Sidebar from '../commom/Sidebar'
import NotificationDropdown from '../commom/notification/NotificationDropdown'
import NotificationDetailModal from '../commom/notification/NotificationDetailModal'

import {
    closeNotificationDetail,
    fetchUnreadNotificationCount,
} from '../../store/action/action'

import '../../styles/layout.css'

export default function AdminLayout({
    activeKey,
    children,
    user,
    badges,
    onLogout,
}) {
    const navigate = useNavigate()
    const dispatch = useDispatch()

    const [collapsed, setCollapsed] = useState(false)
    const [notiOpen, setNotiOpen] = useState(false)

    // Lấy thông tin tài khoản từ Redux
    const authUser = useSelector((state) => state.auth?.user)

    // Lấy dữ liệu thông báo từ Redux
    const unreadCount = useSelector(
        (state) => state.notification?.unreadCount
    )
    const notiDetail = useSelector(
        (state) => state.notification?.detail
    )

    // Chuẩn hóa thông tin người dùng
    const displayUser = {
        name: authUser?.fullName || authUser?.name || user?.name || 'Người dùng',
        code: authUser?.userId || authUser?.code || user?.code || '',
        avatar: authUser?.avatar || user?.avatar || null,
    }

    // Tải số thông báo chưa đọc và cập nhật mỗi 60 giây
    useEffect(() => {
        dispatch(fetchUnreadNotificationCount())

        const timer = setInterval(() => {
            dispatch(fetchUnreadNotificationCount())
        }, 60000)

        return () => clearInterval(timer)
    }, [dispatch])

    const closeNoti = useCallback(() => {
        setNotiOpen(false)
    }, [])

    // Mở hoặc đóng dropdown thông báo
    const toggleNoti = () => {
        setNotiOpen((current) => !current)
    }

    // Điều hướng đến trang thông báo Admin
    const goNotifications = () => {
        closeNoti()
        navigate('/admin/notifications')
    }

    const toggleMenu = () => {
        setCollapsed((current) => !current)
    }

    const handleNavigate = (item) => {
        if (item.path) {
            navigate(item.path)
        }
    }

    return (
        <div
            className={`ute-app ${collapsed ? 'ute-app--collapsed' : ''}`}
            data-module="admin"
        >
            <Sidebar
                module="admin"
                activeKey={activeKey}
                onNavigate={handleNavigate}
                badges={badges}
                user={displayUser}
                onToggle={toggleMenu}
                collapsed={collapsed}
            />

            <Topbar
                module="admin"
                user={displayUser}
                unreadNotifications={
                    typeof unreadCount === 'number' && unreadCount > 0
                        ? unreadCount
                        : undefined
                }
                onLogoClick={() => navigate('/admin')}
                onNotifications={toggleNoti}
                onLogout={onLogout}
            />

            <main className="ute-main">
                <div className="ute-content">
                    <div className="ute-feed">
                        {children}
                    </div>
                </div>
            </main>

            {/* Dropdown thông báo */}
            {notiOpen && (
                <NotificationDropdown
                    onClose={closeNoti}
                    onSeeMore={goNotifications}
                />
            )}

            {/* Chi tiết thông báo */}
            {notiDetail && (
                <NotificationDetailModal
                    notification={notiDetail}
                    onClose={() => dispatch(closeNotificationDetail())}
                />
            )}
        </div>
    )
}
