import { useEffect, useRef, useState } from 'react'
import Icon from './Icon'
import Logo from './Logo'
import { MODULE_LABELS } from '../../config/menus'
import { useDispatch } from 'react-redux'   
import { useNavigate } from 'react-router-dom'      
import { logoutUser, openChangePassword } from '../../store/action/action'
import ChangePasswordModal from './ChangePasswordModal'
import ConfirmDialog from './forum/ConfirmDialog'       
import '../../styles/forum.css'                          

function initials(name = '') {
  return name.trim().split(/\s+/).slice(-2).map((w) => w[0]).join('').toUpperCase() || 'U'
}

export default function Topbar({
  module,
  user,
  unreadNotifications = 0,
  unreadMessages = 0,
  onLogoClick,
  onNotifications,
  onMessages,
  onProfile,
  onChangePassword,
}) {
  const [open, setOpen] = useState(false)
  const ref = useRef(null)
  const dispatch = useDispatch();
  const navigate = useNavigate()    
  const [confirmLogout, setConfirmLogout] = useState(false)                    

  useEffect(() => {
    const close = (e) => ref.current && !ref.current.contains(e.target) && setOpen(false)
    document.addEventListener('mousedown', close)
    return () => document.removeEventListener('mousedown', close)
  }, [])

  const avatar = user?.avatar ? <img src={user.avatar} alt="" /> : initials(user?.name)

  const handleLogout = () => {
    setOpen(false)
    setConfirmLogout(true)            
  }

  const handleConfirmLogout = () => {  
  setConfirmLogout(false)           
  dispatch(logoutUser(navigate))     
}   

const handleCancelLogout = () => setConfirmLogout(false) 

  return (
    <>
    <header className="ute-topbar">
      <div className="ute-topbar__brand">
        <Logo onClick={onLogoClick} />
      </div>
      <div className="ute-topbar__bar">

      <div className="ute-topbar__right">
        {module !== 'admin' && (
          <button type="button" className="ute-iconbtn" onClick={onMessages} aria-label="Tin nhắn">
            <Icon name="chat" />
            {unreadMessages > 0 && <span className="ute-iconbtn__badge">{unreadMessages}</span>}
          </button>
        )}
        <button type="button" className="ute-iconbtn" onClick={onNotifications} aria-label="Thông báo">
          <Icon name="bell" />
          {unreadNotifications > 0 && <span className="ute-iconbtn__badge">{unreadNotifications}</span>}
        </button>

        <div className="ute-dropdown" ref={ref}>
          <button type="button" className="ute-avatar" onClick={() => setOpen((v) => !v)} aria-label="Tài khoản">
            {avatar}
          </button>
          {open && (
            <div className="ute-dropdown__panel">
              <div className="ute-dropdown__me">
                <span className="ute-avatar">{avatar}</span>
                <div>
                  <strong>{user?.name || 'Người dùng'}</strong>
                  <span>{MODULE_LABELS[module]}</span>
                </div>
              </div>
              <button
                  type="button"
                  className="ute-dropdown__item"
                  onClick={() => {
                    setOpen(false);
                    onProfile?.();
                  }}
              >
              <span className="ute-dropdown__ico">
                <Icon name="user" />
              </span>
                Trang cá nhân
              </button>

              <button
                  type="button"
                  className="ute-dropdown__item"
                  onClick={() => {
                    setOpen(false);
                    dispatch(openChangePassword());
                    onChangePassword?.();
                  }}
              >
              <span className="ute-dropdown__ico">
                <Icon name="lock" />
              </span>
                Đổi mật khẩu
              </button>

              <button
                  type="button"
                  className="ute-dropdown__item"
                  onClick={handleLogout}
              >
              <span className="ute-dropdown__ico">
                <Icon name="logout" />
              </span>
                Đăng xuất
              </button>

            </div>
          )}
        </div>
      </div>
      </div>
    </header>
    <ChangePasswordModal />
    {confirmLogout && (                                         
      <ConfirmDialog                                            
        title="Đăng xuất"                                      
        message="Bạn có chắc chắn muốn đăng xuất khỏi hệ thống không?" 
        confirmText="Xác nhận"                                  
        cancelText="Hủy"                                       
        onConfirm={handleConfirmLogout}                         
        onCancel={handleCancelLogout}                          
      />                                                        
    )}                                                          
    </>
  )
}
