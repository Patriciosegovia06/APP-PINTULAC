package com.tarea.tareajpa;

import com.tarea.tareajpa.entidades.Categoria;
import com.tarea.tareajpa.entidades.Proveedor;
import com.tarea.tareajpa.entidades.Producto;

import jakarta.persistence.EntityManager;
import java.util.LinkedHashSet;
import java.util.List;
import java.util.Set;

// Operaciones de crear, leer, actualizar y eliminar productos (con JPA)
public class ProductoServicio {

    // Datos de un producto listos para mostrar en la ventana
    public record DatosProducto(Long id, String nombre, double precio, int stock,
                                Long categoriaId, String categoria, List<Long> proveedorIds) { }

    public record Opcion(Long id, String nombre) {
        @Override
        public String toString() {
            return nombre;
        }
    }

    public List<DatosProducto> listar() {
        return Transacciones.leer(em -> em.createQuery(
                        "SELECT DISTINCT p FROM Producto p JOIN FETCH p.categoria "
                        + "LEFT JOIN FETCH p.proveedores ORDER BY p.id", Producto.class)
                .getResultList().stream()
                .map(p -> new DatosProducto(p.getId(), p.getNombre(), p.getPrecio(), p.getStock(),
                        p.getCategoria().getId(), p.getCategoria().getNombre(),
                        p.getProveedores().stream().map(Proveedor::getId).toList()))
                .toList());
    }

    public List<Opcion> categorias() {
        return Transacciones.leer(em -> em.createQuery("SELECT c FROM Categoria c ORDER BY c.nombre", Categoria.class)
                .getResultList().stream().map(c -> new Opcion(c.getId(), c.getNombre())).toList());
    }

    public List<Opcion> proveedores() {
        return Transacciones.leer(em -> em.createQuery("SELECT v FROM Proveedor v ORDER BY v.nombre", Proveedor.class)
                .getResultList().stream().map(v -> new Opcion(v.getId(), v.getNombre())).toList());
    }

    // Si id es null crea un producto nuevo; si no, actualiza el existente
    public void guardar(Long id, String nombre, double precio, int stock, Long categoriaId, List<Long> proveedorIds) {
        Transacciones.escribir(em -> {
            Producto p = id == null ? new Producto() : buscar(em, id);
            p.setNombre(nombre);
            p.setPrecio(precio);
            p.setStock(stock);
            p.setCategoria(em.getReference(Categoria.class, categoriaId));
            Set<Proveedor> proveedores = new LinkedHashSet<>();
            for (Long proveedorId : proveedorIds) {
                proveedores.add(em.getReference(Proveedor.class, proveedorId));
            }
            p.setProveedores(proveedores);
            if (id == null) {
                em.persist(p);
            }
            return null;
        });
    }

    // No se elimina un producto que ya aparece en pedidos, para no perder el historial
    public void eliminar(Long id) {
        Transacciones.escribir(em -> {
            long usos = em.createQuery("SELECT COUNT(d) FROM DetallePedido d WHERE d.producto.id = :id", Long.class)
                    .setParameter("id", id).getSingleResult();
            if (usos > 0) {
                throw new IllegalStateException("No se puede eliminar el producto porque ya aparece en pedidos.");
            }
            em.remove(buscar(em, id)); // también borra sus filas de producto_proveedor
            return null;
        });
    }

    private static Producto buscar(EntityManager em, Long id) {
        Producto p = em.find(Producto.class, id);
        if (p == null) {
            throw new IllegalStateException("El producto ya no existe.");
        }
        return p;
    }
}
