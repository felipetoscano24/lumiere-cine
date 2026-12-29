// El back manda los horarios en hora argentina y sin zona ("2026-12-30T20:25:00"), y el navegador los toma como hora local.
// Para compararlos bien desde otro país, "ahora" también tiene que estar en hora argentina (UTC-3, 180 minutos).
const DIFERENCIA_ARGENTINA = 180;

export const ahoraArgentina = () => {
  const ahora = new Date();
  return new Date(ahora.getTime() + (ahora.getTimezoneOffset() - DIFERENCIA_ARGENTINA) * 60000);
};
