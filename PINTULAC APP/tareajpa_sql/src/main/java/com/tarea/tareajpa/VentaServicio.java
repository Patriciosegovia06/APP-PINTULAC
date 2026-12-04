package com.tarea.tareajpa;

import com.tarea.tareajpa.entidades.Producto;
import com.tarea.tareajpa.entidades.Cliente;
import com.tarea.tareajpa.entidades.Pedido;
import com.tarea.tareajpa.entidades.DetallePedido;
import com.tarea.tareajpa.entidades.EstadoPedido;

import jakarta.persistence.LockModeType;
import java.time.LocalDate;
import java.util.Map;
import java.util.TreeMap;

// Registra una venta: crea el pedido con sus detalles y descuenta el stock (con JPA)
public class VentaServicio {

    public record Recibo(Long pedidoId, double total) { }

    // carrito: id del producto -> cantidad
    public Recibo vender(Long clienteId, Map<Long, Integer> carrito) {
        if (carrito.isEmpty()) {
            throw new IllegalStateException("Agrega al menos un producto.");
        }
        // Todo ocurre en una sola transacción: o se guarda la venta completa o nada
        return Transacciones.escribir(em -> {
            Cliente cliente = em.find(Cliente.class, clienteId);
            if (cliente == null) {
                throw new IllegalStateException("El cliente ya no existe.");
            }
            Pedido pedido = new Pedido(LocalDate.now(), EstadoPedido.PAGADO, cliente);
            double total = 0;
            // TreeMap: los productos se bloquean siempre en el mismo orden
            for (Map.Entry<Long, Integer> linea : new TreeMap<>(carrito).entrySet()) {
                // PESSIMISTIC_WRITE (SELECT ... FOR UPDATE): otro vendedor no puede cambiar el stock a la vez
                Producto p = em.find(Producto.class, linea.getKey(), LockModeType.PESSIMISTIC_WRITE);
                if (p == null) {
                    throw new IllegalStateException("Un producto del carrito ya no existe.");
                }
                int cantidad = linea.getValue();
                if (cantidad <= 0 || cantidad > p.getStock()) {
                    throw new IllegalStateException("Stock insuficiente de \"" + p.getNombre()
                            + "\": quedan " + p.getStock() + ".");
                }
                p.setStock(p.getStock() - cantidad);
                pedido.agregarDetalle(new DetallePedido(cantidad, p.getPrecio(), p));
                total += cantidad * p.getPrecio();
            }
            em.persist(pedido); // guarda también los detalles (cascade)
            em.flush();         // envía los INSERT para que el pedido ya tenga su id
            return new Recibo(pedido.getId(), total);
        });
    }
}
