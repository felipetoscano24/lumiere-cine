// Fila con letra + número, igual que en Mis entradas (fila 3, número 5 → C5).
const nombreButaca = (entrada) => String.fromCharCode(64 + entrada.fila) + entrada.numero;

const formatoFecha = (horario) =>
  `${horario.slice(8, 10)}/${horario.slice(5, 7)}/${horario.slice(0, 4)} - ${horario.slice(11, 16)} hs`;

// Lo que se compró: la función con sus butacas y los productos del kiosco.
const TicketEntradas = ({ orden, formatearMoneda }) => {
  const { entradas, productos } = orden;

  return (
    <div className="ticket">
      {entradas.length > 0 && (
        <div className="ticket__funcion">
          <h2 className="ticket__pelicula">{entradas[0].pelicula}</h2>
          <p className="ticket__dato">{formatoFecha(entradas[0].horario)}</p>
          <p className="ticket__dato">{entradas[0].sala}</p>
          <ul className="ticket__butacas" aria-label="Butacas">
            {entradas.map((entrada) => (
              <li key={entrada.id} className="ticket__butaca">{nombreButaca(entrada)}</li>
            ))}
          </ul>
        </div>
      )}

      {productos.length > 0 && (
        <ul className="ticket__productos" aria-label="Productos del kiosco">
          {productos.map((producto) => (
            <li key={producto.nombre} className="ticket__producto">
              <span>{producto.cantidad} x {producto.nombre}</span>
              <span>{formatearMoneda(producto.subtotal)}</span>
            </li>
          ))}
        </ul>
      )}
    </div>
  );
};

export default TicketEntradas;
