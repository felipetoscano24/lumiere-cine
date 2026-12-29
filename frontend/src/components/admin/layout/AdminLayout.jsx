import { Outlet } from 'react-router-dom';
import { useSelector } from 'react-redux';
import AdminSidebar from './AdminSidebar';
import AdminHeader from './AdminHeader';
import './admin.css';

const AdminLayout = ({ token, onLogout, onIrAEntradas }) => {
  const { rol } = useSelector((state) => state.usuario);

  return (
    <div className="admin-container">
      <AdminSidebar />
      
      <div className="admin-main">
        <AdminHeader token={token} onLogout={onLogout} onIrAEntradas={onIrAEntradas} />
        
        {}
        <div className="admin-content">
          {rol === 'ADMIN_DEMO' && (
            <p className="admin-aviso-demo" role="note">
              Estás en modo demo: podés recorrer todo el panel, pero no modificar los datos.
            </p>
          )}
          <Outlet context={{ token }} />
        </div>
      </div>
    </div>
  );
};

export default AdminLayout;