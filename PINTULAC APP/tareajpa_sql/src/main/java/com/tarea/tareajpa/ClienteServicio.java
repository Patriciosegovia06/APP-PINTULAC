package com.tarea.tareajpa;

import com.tarea.tareajpa.entidades.PerfilCliente;
import com.tarea.tareajpa.entidades.Cliente;

import jakarta.persistence.EntityManager;
import java.util.List;

// Crear, listar, modificar y eliminar clientes (con JPA)
public class ClienteServicio {

    public record DatosCliente(Long id, String nombre, String correo,
                               String telefono, String ciudad, String direccion) {
        @Override
        public String toString() {
            return correo == null ? nombre : nombre + " (" + correo + ")";
        }
    }

    public List<DatosCliente> listar() {
        return Transacciones.leer(em -> em.createQuery(
                        "SELECT c FROM Cliente c LEFT JOIN FETCH c.perfil ORDER BY c.nombre", Cliente.class)
                .getResultList().stream().map(c -> {
                    PerfilCliente pf = c.getPerfil();
                    return new DatosCliente(c.getId(), c.getNombre(), c.getCorreo(),
                            pf == null ? null : pf.getTelefono(),
                            pf == null ? null : pf.getCiudad(),
                            pf == null ? null : pf.getDireccion());
                }).toList());
    }

    public List<String> ciudades() {
        return Transacciones.leer(em -> em.createQuery(
                "SELECT DISTINCT pf.ciudad FROM Cliente c JOIN c.perfil pf ORDER BY pf.ciudad", String.class)
                .getResultList());
    }

    // Si id es null crea un cliente nuevo; si no, actualiza el existente
    public void guardar(Long id, String nombre, String correo, String telefono, String ciudad, String direccion) {
        Transacciones.escribir(em -> {
            if (correo != null && em.createQuery(
                            "SELECT COUNT(c) FROM Cliente c WHERE LOWER(c.correo) = LOWER(:correo) AND c.id <> :id",
                            Long.class)
                    .setParameter("correo", correo)
                    .setParameter("id", id == null ? -1L : id)
                    .getSingleResult() > 0) {
                throw new IllegalStateException("Ya hay un cliente con el correo " + correo);
            }
            Cliente c = id == null ? new Cliente() : buscar(em, id);
            c.setNombre(nombre);
            c.setCorreo(correo);
            PerfilCliente perfil = c.getPerfil() == null ? new PerfilCliente() : c.getPerfil();
            perfil.setTelefono(telefono);
            perfil.setCiudad(ciudad);
            perfil.setDireccion(direccion);
            c.setPerfil(perfil); // el perfil se guarda junto con el cliente (cascade)
            if (id == null) {
                em.persist(c);
            }
            return null;
        });
    }

    // No se elimina un cliente con pedidos, para no perder el historial de ventas
    public void eliminar(Long id) {
        Transacciones.escribir(em -> {
            long pedidos = em.createQuery("SELECT COUNT(p) FROM Pedido p WHERE p.cliente.id = :id", Long.class)
                    .setParameter("id", id).getSingleResult();
            if (pedidos > 0) {
                throw new IllegalStateException("No se puede eliminar al cliente porque tiene pedidos.");
            }
            em.remove(buscar(em, id)); // también borra su perfil
            return null;
        });
    }

    private static Cliente buscar(EntityManager em, Long id) {
        Cliente c = em.find(Cliente.class, id);
        if (c == null) {
            throw new IllegalStateException("El cliente ya no existe.");
        }
        return c;
    }
}
