package com.uade.tpo.demo.scheduler;

import java.time.LocalDateTime;

import org.springframework.beans.factory.annotation.Autowired;
import org.springframework.boot.context.event.ApplicationReadyEvent;
import org.springframework.context.event.EventListener;
import org.springframework.scheduling.annotation.Scheduled;
import org.springframework.stereotype.Component;
import org.springframework.transaction.annotation.Transactional;

import com.uade.tpo.demo.entity.ItemOrden;
import com.uade.tpo.demo.entity.Orden;
import com.uade.tpo.demo.entity.Producto;
import com.uade.tpo.demo.entity.Rol;
import com.uade.tpo.demo.entity.Usuario;
import com.uade.tpo.demo.repository.CarritoRepository;
import com.uade.tpo.demo.repository.EntradaRepository;
import com.uade.tpo.demo.repository.FavoritoRepository;
import com.uade.tpo.demo.repository.ItemCarritoRepository;
import com.uade.tpo.demo.repository.ItemOrdenRepository;
import com.uade.tpo.demo.repository.OrdenRepository;
import com.uade.tpo.demo.repository.ProductoRepository;
import com.uade.tpo.demo.repository.UsuarioRepository;

// Borra los usuarios demo de mas de un dia con todo lo que hicieron. Se liberan las butacas y vuelve el stock.
@Component
public class UsuariosDemoScheduler {

    @Autowired
    private UsuarioRepository usuarioRepository;

    @Autowired
    private CarritoRepository carritoRepository;

    @Autowired
    private ItemCarritoRepository itemCarritoRepository;

    @Autowired
    private FavoritoRepository favoritoRepository;

    @Autowired
    private OrdenRepository ordenRepository;

    @Autowired
    private ItemOrdenRepository itemOrdenRepository;

    @Autowired
    private EntradaRepository entradaRepository;

    @Autowired
    private ProductoRepository productoRepository;

    @EventListener(ApplicationReadyEvent.class)
    @Scheduled(cron = "0 30 * * * *")
    @Transactional
    public void borrarViejos() {
        LocalDateTime limite = LocalDateTime.now().minusDays(1);
        for (Usuario usuario : usuarioRepository.findByRolAndCreadoEnBefore(Rol.ADMIN_DEMO, limite)) {
            borrar(usuario);
        }
    }

    private void borrar(Usuario usuario) {
        carritoRepository.findByUsuarioId(usuario.getId()).ifPresent(carrito -> {
            itemCarritoRepository.deleteAllByCarrito(carrito);
            carritoRepository.delete(carrito);
        });
        favoritoRepository.deleteByUsuarioId(usuario.getId());

        for (Orden orden : ordenRepository.findByUsuarioId(usuario.getId())) {
            for (ItemOrden item : itemOrdenRepository.findByOrdenId(orden.getId())) {
                Producto producto = item.getProducto();
                if (producto != null && producto.getStock() != null) {
                    producto.setStock(producto.getStock() + item.getCantidad());
                    productoRepository.save(producto);
                }
                itemOrdenRepository.delete(item);
            }
            entradaRepository.deleteAll(entradaRepository.findByOrden(orden));
            ordenRepository.delete(orden);
        }
        usuarioRepository.delete(usuario);
    }
}
