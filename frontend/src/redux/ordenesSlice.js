import { createAsyncThunk, createSlice } from "@reduxjs/toolkit";
import axios from "axios";
import { mensajeDeError, SIN_CONEXION } from "./mensajeDeError";
import { cerrarSesion } from "./usuarioSlice";

export const fetchOrdenes = createAsyncThunk("ordenes/fetchOrdenes", async (sinDatos, { getState }) => {
  const token = getState().usuario.token;
  const { data } = await axios.get("/ordenes", {
    headers: { Authorization: `Bearer ${token}` },
  });
  return data;
});

export const fetchMisEntradas = createAsyncThunk("ordenes/fetchMisEntradas", async (sinDatos, { getState }) => {
  const token = getState().usuario.token;
  const { data } = await axios.get("/entradas/mis-entradas", {
    headers: { Authorization: `Bearer ${token}` },
  });
  return data;
});

export const confirmarCompra = createAsyncThunk("ordenes/confirmarCompra", async (body, { getState, rejectWithValue }) => {
  const token = getState().usuario.token;
  const respuesta = await axios.post("/api/checkout", body, {
    headers: { Authorization: `Bearer ${token}` },
    validateStatus: () => true,
  });
  if (respuesta.status >= 400) {
    return rejectWithValue(mensajeDeError(respuesta));
  }
  return respuesta.data;
});

// Detalle de una orden propia, con las entradas y los productos
export const fetchOrden = createAsyncThunk("ordenes/fetchOrden", async (id, { getState }) => {
  const token = getState().usuario.token;
  const { data } = await axios.get(`/ordenes/${id}`, {
    headers: { Authorization: `Bearer ${token}` },
  });
  return data;
});

export const enviarOrdenPorMail = createAsyncThunk("ordenes/enviarOrdenPorMail", async ({ id, email }, { getState, rejectWithValue }) => {
  const token = getState().usuario.token;
  const respuesta = await axios.post(`/ordenes/${id}/mail`, { email }, {
    headers: { Authorization: `Bearer ${token}` },
    validateStatus: () => true,
  });
  if (respuesta.status >= 400) {
    return rejectWithValue(mensajeDeError(respuesta));
  }
});

const ordenesSlice = createSlice({
  name: "ordenes",
  initialState: {
    items: [],
    misEntradas: [],
    ultimaOrden: null,
    detalleOrden: null,
    errorDetalle: null,
    mailEstado: "inicial",
    errorMail: null,
    itemsEstado: "inicial",
    misEntradasEstado: "inicial",
    error: null,
    guardando: false,
    errorGuardar: null,
  },
  reducers: {
    // Vuelve a "inicial" para que se pidan de nuevo
    invalidarMisEntradas: (state) => {
      state.misEntradasEstado = "inicial";
      state.error = null;
    },
  },
  extraReducers: (builder) => {
    builder
      .addCase(fetchOrdenes.pending, (state) => {
        state.itemsEstado = "cargando";
        state.error = null;
      })
      .addCase(fetchOrdenes.fulfilled, (state, action) => {
        state.itemsEstado = "listo";
        state.items = action.payload;
      })
      .addCase(fetchOrdenes.rejected, (state) => {
        state.itemsEstado = "inicial";
        state.error = "No se pudieron cargar las órdenes.";
      })
      .addCase(fetchMisEntradas.pending, (state) => {
        state.misEntradasEstado = "cargando";
        state.error = null;
      })
      .addCase(fetchMisEntradas.fulfilled, (state, action) => {
        state.misEntradasEstado = "listo";
        state.misEntradas = action.payload;
      })
      .addCase(fetchMisEntradas.rejected, (state) => {
        state.misEntradasEstado = "inicial";
        state.error = "No se pudieron cargar tus entradas.";
      })
      .addCase(confirmarCompra.pending, (state) => {
        state.guardando = true;
        state.errorGuardar = null;
      })
      .addCase(confirmarCompra.fulfilled, (state, action) => {
        state.guardando = false;
        state.ultimaOrden = action.payload;
        state.detalleOrden = null;
        state.errorDetalle = null;
        state.mailEstado = "inicial";
        state.errorMail = null;
        state.misEntradasEstado = "inicial";
        state.itemsEstado = "inicial";
      })
      .addCase(confirmarCompra.rejected, (state, action) => {
        state.guardando = false;
        state.errorGuardar = SIN_CONEXION;
        if (action.payload) state.errorGuardar = action.payload;
      })
      .addCase(fetchOrden.pending, (state) => {
        state.errorDetalle = null;
      })
      .addCase(fetchOrden.fulfilled, (state, action) => {
        state.detalleOrden = action.payload;
      })
      .addCase(fetchOrden.rejected, (state) => {
        state.errorDetalle = "No pudimos mostrar tus entradas acá, pero la compra quedó hecha: están en Mis entradas.";
      })
      .addCase(enviarOrdenPorMail.pending, (state) => {
        state.mailEstado = "enviando";
        state.errorMail = null;
      })
      .addCase(enviarOrdenPorMail.fulfilled, (state) => {
        state.mailEstado = "enviado";
      })
      .addCase(enviarOrdenPorMail.rejected, (state, action) => {
        state.mailEstado = "inicial";
        state.errorMail = SIN_CONEXION;
        if (action.payload) state.errorMail = action.payload;
      })
      // Al cerrar sesión se vacían las órdenes
      .addCase(cerrarSesion, (state) => {
        state.items = [];
        state.misEntradas = [];
        state.ultimaOrden = null;
        state.detalleOrden = null;
        state.itemsEstado = "inicial";
        state.misEntradasEstado = "inicial";
        state.error = null;
      });
  },
});

export const { invalidarMisEntradas } = ordenesSlice.actions;

export default ordenesSlice.reducer;
