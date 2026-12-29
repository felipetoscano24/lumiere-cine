package com.uade.tpo.demo.service;

import java.util.regex.Pattern;

import com.uade.tpo.demo.entity.Entrada;
import com.uade.tpo.demo.entity.ItemOrden;
import com.uade.tpo.demo.entity.Orden;
import com.uade.tpo.demo.entity.Producto;
import com.uade.tpo.demo.entity.Rol;
import com.uade.tpo.demo.entity.Usuario;
import com.uade.tpo.demo.entity.dto.EntradaResponse;
import com.uade.tpo.demo.entity.dto.ItemOrdenDetalleResponse;
import com.uade.tpo.demo.entity.dto.ItemOrdenResponse;
import com.uade.tpo.demo.entity.dto.OrdenResponse;
import com.uade.tpo.demo.entity.dto.UsuarioResumenResponse;
import com.uade.tpo.demo.exceptions.OrdenAccesoDenegadoException;
import com.uade.tpo.demo.exceptions.OrdenNotFoundException;
import com.uade.tpo.demo.repository.EntradaRepository;
import com.uade.tpo.demo.repository.ItemOrdenRepository;
import com.uade.tpo.demo.repository.OrdenRepository;
import org.springframework.beans.factory.annotation.Autowired;
import org.springframework.stereotype.Service;

import java.math.BigDecimal;
import java.math.RoundingMode;
import java.util.List;

@Service
public class OrdenServiceIMPL implements OrdenService {

    private static final int MAXIMO_MAILS_POR_ORDEN = 3;
    private static final Pattern FORMATO_EMAIL = Pattern.compile("[^\\s@,;<>\"]+@[^\\s@,;<>\"]+\\.[^\\s@,;<>\"]{2,}");

    @Autowired
    private MailService mailService;

    @Autowired
    private OrdenRepository ordenRepository;

    @Autowired
    private ItemOrdenRepository itemOrdenRepository;

    @Autowired
    private EntradaRepository entradaRepository;

    @Override
    public Orden getOrdenById(Long id, Usuario solicitante)
            throws OrdenAccesoDenegadoException, OrdenNotFoundException {
        Orden orden = ordenRepository.findById(id)
                .orElseThrow(OrdenNotFoundException::new);
        validarPertenencia(orden, solicitante);
        return orden;
    }

    @Override
    public List<Orden> getOrdenesByUsuarioId(Long usuarioId) {
        return ordenRepository.findByUsuarioId(usuarioId);
    }

    @Override
    public List<Orden> getAllOrdenes() {
        return ordenRepository.findAll();
    }

    @Override
    public OrdenResponse getOrdenResponseById(Long id, Usuario solicitante)
            throws OrdenAccesoDenegadoException, OrdenNotFoundException {
        return buildOrdenResponse(getOrdenById(id, solicitante));
    }

    @Override
    public List<OrdenResponse> getOrdenesResponseByUsuarioId(Long usuarioId) {
        return getOrdenesByUsuarioId(usuarioId).stream()
                .map(this::buildOrdenResponse)
                .toList();
    }

    @Override
    public List<OrdenResponse> getAllOrdenesResponse(Usuario solicitante) {
        List<OrdenResponse> ordenes = getAllOrdenes().stream()
                .map(this::buildOrdenResponse)
                .toList();
        if (solicitante.getRol() == Rol.ADMIN_DEMO) {
            // El demo lo usa cualquiera: no puede ver el nombre de los que se registraron.
            for (OrdenResponse orden : ordenes) {
                UsuarioResumenResponse comprador = orden.getUsuario();
                if (comprador != null && !comprador.getId().equals(solicitante.getId())) {
                    comprador.setNombre("Cliente #" + comprador.getId());
                }
            }
        }
        return ordenes;
    }

    @Override
    public void enviarPorMail(Long ordenId, String email, Usuario solicitante)
            throws OrdenAccesoDenegadoException, OrdenNotFoundException {
        String destino = email == null ? "" : email.trim();
        if (destino.length() > 254 || !FORMATO_EMAIL.matcher(destino).matches()) {
            throw new IllegalArgumentException("Escribí un mail válido.");
        }

        Orden orden = ordenRepository.findById(ordenId).orElseThrow(OrdenNotFoundException::new);
        // Aca no alcanza con ser ADMIN: las entradas las manda solo quien las compro.
        if (orden.getUsuario() == null || !orden.getUsuario().getId().equals(solicitante.getId())) {
            throw new OrdenAccesoDenegadoException();
        }

        int enviados = orden.getMailsEnviados() != null ? orden.getMailsEnviados() : 0;
        if (enviados >= MAXIMO_MAILS_POR_ORDEN) {
            throw new IllegalStateException("Ya mandamos estas entradas " + MAXIMO_MAILS_POR_ORDEN + " veces. Revisá también el correo no deseado.");
        }

        mailService.enviarConfirmacionCompra(orden, destino);
        orden.setMailsEnviados(enviados + 1);
        ordenRepository.save(orden);
    }

    private void validarPertenencia(Orden orden, Usuario solicitante) throws OrdenAccesoDenegadoException {
        boolean esAdmin = solicitante.getRol() == Rol.ADMIN;
        boolean esDueño = orden.getUsuario() != null && orden.getUsuario().getId().equals(solicitante.getId());

        if (!esAdmin && !esDueño) {
            throw new OrdenAccesoDenegadoException();
        }
    }

    // Orden no tiene mapeadas sus colecciones, por eso se consultan aparte.
    private OrdenResponse buildOrdenResponse(Orden orden) {
        List<ItemOrden> items = itemOrdenRepository.findByOrdenId(orden.getId());
        List<Entrada> entradas = entradaRepository.findByOrden(orden);
        return buildOrdenResponse(orden, items, entradas);
    }

    private OrdenResponse buildOrdenResponse(Orden orden, List<ItemOrden> items, List<Entrada> entradas) {
        List<ItemOrdenResponse> productos = items.stream()
                .map(this::mapItemToResponse)
                .toList();
        List<EntradaResponse> entradasResponse = entradas.stream()
                .map(this::mapEntradaToResponse)
                .toList();
        List<ItemOrdenDetalleResponse> itemsDetalle = items.stream()
                .map(this::mapItemToDetalle)
                .toList();
        return new OrdenResponse(orden.getId(), orden.getFecha(), orden.getTotal(), orden.getEstado(),
                productos, entradasResponse, mapUsuario(orden.getUsuario()), itemsDetalle,
                orden.getCodigoDescuento(), orden.getPorcentajeDescuento(), orden.getSubtotal(),
                orden.getMontoDescuento());
    }

    private UsuarioResumenResponse mapUsuario(Usuario usuario) {
        if (usuario == null) {
            return null;
        }
        // nombre + " " + apellido, igual que el perfil (UsuarioServiceIMPL).
        String nombre = usuario.getNombre() != null ? usuario.getNombre() : "";
        String apellido = usuario.getApellido() != null ? usuario.getApellido() : "";
        return new UsuarioResumenResponse(usuario.getId(), (nombre + " " + apellido).trim());
    }

    private ItemOrdenDetalleResponse mapItemToDetalle(ItemOrden item) {
        Producto producto = item.getProducto();
        ItemOrdenDetalleResponse.ProductoResumen productoResumen = producto != null
                ? new ItemOrdenDetalleResponse.ProductoResumen(producto.getId(), producto.getNombre())
                : null;
        return new ItemOrdenDetalleResponse(item.getCantidad(), item.getPrecio_unitario(), productoResumen);
    }

    private ItemOrdenResponse mapItemToResponse(ItemOrden item) {
        BigDecimal precioUnitario = item.getPrecio_unitario() != null ? item.getPrecio_unitario() : BigDecimal.ZERO;
        int cantidad = item.getCantidad() != null ? item.getCantidad() : 0;
        BigDecimal subtotal = precioUnitario.multiply(BigDecimal.valueOf(cantidad));
        String nombre = item.getProducto() != null ? item.getProducto().getNombre() : null;

        return new ItemOrdenResponse(
                nombre,
                item.getCantidad(),
                precioUnitario.setScale(2, RoundingMode.HALF_UP),
                subtotal.setScale(2, RoundingMode.HALF_UP));
    }

    // Mismo mapeo que EntradaServiceIMPL.mapToResponse.
    private EntradaResponse mapEntradaToResponse(Entrada entrada) {
        return new EntradaResponse(
                entrada.getId(),
                entrada.getFuncion().getPelicula().getTitulo(),
                entrada.getFuncion().getSala().getNombre(),
                entrada.getFuncion().getHorario(),
                entrada.getAsiento().getFila(),
                entrada.getAsiento().getNumero(),
                entrada.getPrecio(),
                entrada.getFuncion().getPelicula().getDuracion(),
                entrada.getOrden().getId());
    }
}
