import { useEffect, useState } from 'react';
import axios from 'axios';
import logo from '../assets/lumiere-logo.svg';
import './EsperaServidor.css';

// Lo que se espera antes de mostrar el cartel: si el server ya estaba despierto no se llega a ver.
const DEMORA_CARTEL_MS = 1200;
const ENTRE_INTENTOS_MS = 3000;

// El server gratis se duerme si nadie entra y tarda cerca de un minuto en volver. Hasta que contesta no se muestra la app.
const EsperaServidor = ({ children }) => {
  const [listo, setListo] = useState(false);
  const [mostrarCartel, setMostrarCartel] = useState(false);

  useEffect(() => {
    let activo = true;
    let reintento;

    const preguntar = async () => {
      const respuesta = await axios
        .get('/actuator/health', { timeout: 20000, validateStatus: () => true })
        .catch(() => null);
      if (!activo) return;
      if (respuesta !== null && respuesta.data?.status === 'UP') {
        setListo(true);
      } else {
        reintento = setTimeout(preguntar, ENTRE_INTENTOS_MS);
      }
    };

    preguntar();
    const cartel = setTimeout(() => setMostrarCartel(true), DEMORA_CARTEL_MS);
    return () => {
      activo = false;
      clearTimeout(reintento);
      clearTimeout(cartel);
    };
  }, []);

  if (listo) return children;

  return (
    <div className="espera">
      {mostrarCartel && (
        <div role="status">
          <img className="espera__logo" src={logo} alt="" />
          <h1 className="espera__titulo">Estamos prendiendo el proyector</h1>
          <p className="espera__texto">
            El servidor se apaga cuando nadie lo usa. La primera carga puede tardar alrededor de un minuto.
          </p>
          <div className="espera__barra"><span /></div>
        </div>
      )}
    </div>
  );
};

export default EsperaServidor;
