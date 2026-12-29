# Lumière Cine

E-commerce de un cine: cartelera, selección de butacas, kiosco, checkout y panel de administración.

**Demo: [lumiere-cine.netlify.app](https://lumiere-cine.netlify.app)**. Entrá con el botón "Entrar como demo", sin registrarte. Si hace rato que nadie la usa, la primera carga puede tardar alrededor de un minuto.

El cine es ficticio y los pagos son simulados. Para probar la compra sirve la tarjeta `4111 1111 1111 1111`, con cualquier vencimiento futuro y código `123`.

![Selección de butacas](capturas/butacas.jpg)

![Panel de administración](capturas/panel.jpg)

## Qué se puede hacer

**Como cliente**
- Ver la cartelera, filtrar películas y guardar favoritas.
- Elegir butacas en el mapa de la sala. La reserva dura 5 minutos.
- Sumar productos del kiosco al mismo carrito y aplicar códigos de descuento.
- Ver las entradas al terminar la compra y recibirlas por mail con un código QR.

**Como administrador**
- Dashboard con ingresos, funciones del día y alertas de stock.
- Alta, edición y baja de películas, funciones, salas, productos y descuentos.

Con **Entrar como demo** se recorre todo sin registrarse. El usuario demo ve el panel completo pero no modifica nada: el permiso se controla en el backend. Se crea uno por visita y se borra al día siguiente.

## Tecnologías

| Parte | Con qué |
|---|---|
| Frontend | React, Vite, Redux Toolkit, redux-persist, React Router, Axios, Tailwind |
| Backend | Java 17, Spring Boot, Spring Security con JWT, JPA/Hibernate |
| Base de datos | MySQL (TiDB Cloud en producción) |
| Mail | Spring Mail en local y API de Mailjet en producción, QR con ZXing |
| Publicación | Netlify y Render con Docker |

## Algunas decisiones

- **Butacas:** una restricción única por función y asiento impide vender dos veces la misma, aunque dos personas paguen a la vez.
- **Totales:** el backend recalcula precios y descuentos. El frontend solo manda el código.
- **Cartelera:** una tarea programada mantiene siempre una semana de funciones, sin superponer salas.
- **Pedidos:** Redux guarda el estado de cada lista para no volver a pedir lo que ya está cargado.

## Correrlo en local

Hace falta Java 17, Node 22 y MySQL con una base vacía llamada `cine`.

```bash
cd backend
cp .env.example .env   # completar la clave de MySQL y JWT_SECRET
./mvnw spring-boot:run
```

```bash
cd frontend
npm install
npm run dev
```

La app queda en http://localhost:5173. Las tablas se crean solas al arrancar el backend.
