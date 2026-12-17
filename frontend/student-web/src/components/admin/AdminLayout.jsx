
import { useState } from 'react'
import { useSelector } from 'react-redux'
import { useNavigate } from 'react-router-dom'

import Topbar from '../commom/Topbar'
import Sidebar from '../commom/Sidebar'
import '../../styles/layout.css'

export default function AdminLayout({
    activeKey,
    children,
    user,
    badges,
    unreadNotifications,
    unreadMessages,
    onNotifications,
    onMessages,
    onProfile,
    onLogout,
}) {
    const navigate = useNavigate()
    const [collapsed, setCollapsed] = useState(false)

    // Lấy thông tin tài khoản đăng nhập từ Redux
    const authUser = useSelector((state) => state.auth?.user)

    // Chuẩn hóa thông tin người dùng dùng chung cho toàn bộ trang Admin
    const displayUser = {
        name: authUser?.fullName || authUser?.name || user?.name || 'Người dùng',
        code: authUser?.userId || authUser?.code || user?.code || '',
        avatar: authUser?.avatar || user?.avatar || null,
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
                unreadNotifications={unreadNotifications}
                unreadMessages={unreadMessages}
                onLogoClick={() => navigate('/admin')}
                onNotifications={onNotifications}
                onMessages={onMessages}
                onProfile={onProfile}
                onLogout={onLogout}
            />

            <main className="ute-main">
                <div className="ute-content">
                    <div className="ute-feed">
                        {children}
                    </div>
                </div>
            </main>
        </div>
    )
}