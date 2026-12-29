import { useSelector } from 'react-redux';

// modifica: el botón cambia datos, así que el usuario demo lo ve desactivado.
const BotonAccion = ({ children, onClick, variante = 'primario', type = 'button', modifica = false }) => {
  const { rol } = useSelector((state) => state.usuario);
  const bloqueado = modifica && rol === 'ADMIN_DEMO';

  return (
    <button
      type={type}
      className={`btn-admin btn-${variante}`}
      onClick={onClick}
      disabled={bloqueado}
      title={bloqueado ? 'No disponible en la demo' : undefined}
    >
      {children}
    </button>
  );
};

export default BotonAccion;
