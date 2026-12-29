import { useEffect } from 'react';
import { Link } from 'react-router-dom';
import { useDispatch, useSelector } from 'react-redux';
import { fetchOrden } from '../../redux/ordenesSlice';
import TicketEntradas from './TicketEntradas';
import EnvioPorMail from './EnvioPorMail';

const OrdenConfirmada = ({ orden, formatearMoneda, irAMisEntradas }) => {
  const dispatch = useDispatch();
  const { detalleOrden, errorDetalle } = useSelector((state) => state.ordenes);

  useEffect(() => {
    dispatch(fetchOrden(orden.id));
  }, [dispatch, orden.id]);

  return (
    <div className="checkout-confirmada">
      <span className="etiqueta etiqueta--dorada">Compra confirmada</span>
      <h1 className="checkout-confirmada__titulo">¡Gracias por tu compra!</h1>
      <p className="checkout-confirmada__subtitulo">
        Tu orden <strong>#{orden.id}</strong> se registró correctamente.
      </p>

      {detalleOrden === null && errorDetalle === null && (
        <p className="checkout-confirmada__nota">Preparando tus entradas...</p>
      )}
      {errorDetalle !== null && <p className="checkout-confirmada__nota">{errorDetalle}</p>}
      {detalleOrden !== null && <TicketEntradas orden={detalleOrden} formatearMoneda={formatearMoneda} />}

      <div className="checkout-confirmada__resumen">
        <span>Total abonado</span>
        <strong className="checkout-confirmada__total">
          {formatearMoneda(orden.total)}
        </strong>
      </div>

      <EnvioPorMail ordenId={orden.id} />

      <div className="checkout-confirmada__acciones">
        <button
          type="button"
          className="boton boton--primario"
          onClick={irAMisEntradas}
        >
          Ver mis entradas
        </button>
        <Link className="boton boton--secundario" to="/">
          Volver a cartelera
        </Link>
      </div>
    </div>
  );
};

export default OrdenConfirmada;
