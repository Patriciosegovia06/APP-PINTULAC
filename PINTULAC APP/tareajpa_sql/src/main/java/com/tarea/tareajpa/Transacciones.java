package com.tarea.tareajpa;

import jakarta.persistence.EntityManager;
import jakarta.persistence.EntityManagerFactory;
import jakarta.persistence.EntityTransaction;
import jakarta.persistence.Persistence;
import java.util.Map;

// Abre un EntityManager (JPA), ejecuta la acción y lo cierra
public final class Transacciones {

    public interface Accion<T> {
        T ejecutar(EntityManager em);
    }

    private static EntityManagerFactory fabrica;

    private Transacciones() {
    }

    // Lee persistence.xml (unidad "pintulacPU"); 'cambios' reemplaza la URL, el usuario y la clave
    static synchronized void iniciar(Map<String, String> cambios) {
        if (fabrica == null) {
            fabrica = Persistence.createEntityManagerFactory("pintulacPU", cambios);
            Runtime.getRuntime().addShutdownHook(new Thread(Transacciones::cerrar));
        }
    }

    static synchronized void cerrar() {
        if (fabrica != null && fabrica.isOpen()) {
            fabrica.close();
        }
    }

    public static <T> T leer(Accion<T> accion) {
        EntityManager em = fabrica.createEntityManager();
        try {
            return accion.ejecutar(em);
        } finally {
            em.close();
        }
    }

    // Si algo falla se deshacen todos los cambios (rollback)
    public static <T> T escribir(Accion<T> accion) {
        EntityManager em = fabrica.createEntityManager();
        try {
            EntityTransaction tx = em.getTransaction();
            tx.begin();
            try {
                T resultado = accion.ejecutar(em);
                tx.commit();
                return resultado;
            } catch (RuntimeException ex) {
                if (tx.isActive()) {
                    tx.rollback();
                }
                throw ex;
            }
        } finally {
            em.close();
        }
    }
}
