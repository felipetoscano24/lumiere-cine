import { useState } from 'react';
import { useDispatch, useSelector } from 'react-redux';
import { enviarOrdenPorMail } from '../../redux/ordenesSlice';

const EnvioPorMail = ({ ordenId }) => {
  const dispatch = useDispatch();
  const { mailEstado, errorMail } = useSelector((state) => state.ordenes);
  const [email, setEmail] = useState('');

  const enviar = (evento) => {
    evento.preventDefault();
    dispatch(enviarOrdenPorMail({ id: ordenId, email: email.trim() }));
  };

  if (mailEstado === 'enviado') {
    return (
      <p className="envio-mail envio-mail__listo" role="status">
        Listo, te las mandamos a <strong>{email.trim()}</strong>. Si no las ves, revisá el correo no deseado.
      </p>
    );
  }

  return (
    <form className="envio-mail" onSubmit={enviar}>
      <label className="envio-mail__titulo" htmlFor="envio-mail">
        ¿Querés recibir tus entradas en tu mail?
      </label>
      <div className="envio-mail__fila">
        <input
          id="envio-mail"
          className="checkout-pago__input"
          type="email"
          autoComplete="email"
          placeholder="tu@mail.com"
          value={email}
          onChange={(evento) => setEmail(evento.target.value)}
          required
        />
        <button type="submit" className="boton boton--primario" disabled={mailEstado === 'enviando'}>
          {mailEstado === 'enviando' ? 'Enviando...' : 'Enviar'}
        </button>
      </div>
      {errorMail !== null && (
        <p role="alert" className="pagina_mensaje pagina_mensaje--error">{errorMail}</p>
      )}
    </form>
  );
};

export default EnvioPorMail;
