package com.tarea.tareajpa;

import com.tarea.tareajpa.entidades.EstadoPedido;

import jakarta.persistence.TypedQuery;
import java.time.LocalDate;
import java.util.LinkedHashMap;
import java.util.List;
import java.util.Map;
import java.util.function.Function;

/**
 * Las 4 consultas JPQL del proyecto. Las usan la consola (TareaUnidad3)
 * y la ventana (AplicacionTienda). Las páginas se numeran desde 0.
 */
public final class Consultas {

    public record FilaProducto(String nombre, double precio, int stock) { }

    public record FilaPedido(LocalDate fecha, String cliente, EstadoPedido estado, double total) { }

    public record FilaVendido(String producto, long unidades) { }

    public record FilaProveedor(String nombre, String ciudad) { }

    // Consulta 1: filtro por categoría y precio mínimo, orden por precio descendente
    public static final String JPQL_1 = "SELECT p.nombre, p.precio, p.stock "
            + "FROM Producto p JOIN p.categoria c "
            + "WHERE c.nombre = :categoria AND p.precio >= :minimo "
            + "ORDER BY p.precio DESC, p.nombre";

    private static final String CONTEO_1 = "SELECT COUNT(p) FROM Producto p JOIN p.categoria c "
            + "WHERE c.nombre = :categoria AND p.precio >= :minimo";

    // Consulta 2: filtro por ciudad y rango de fechas, con el total de cada pedido
    public static final String JPQL_2 = "SELECT pe.fecha, c.nombre, pe.estado, "
            + "COALESCE(SUM(d.cantidad * d.precioUnitario), 0.0) "
            + "FROM Pedido pe JOIN pe.cliente c JOIN c.perfil pf LEFT JOIN pe.detalles d "
            + "WHERE pf.ciudad = :ciudad AND pe.fecha BETWEEN :desde AND :hasta "
            + "GROUP BY pe.id, pe.fecha, c.nombre, pe.estado "
            + "ORDER BY pe.fecha DESC, pe.id DESC";

    private static final String CONTEO_2 = "SELECT COUNT(pe) FROM Pedido pe JOIN pe.cliente c JOIN c.perfil pf "
            + "WHERE pf.ciudad = :ciudad AND pe.fecha BETWEEN :desde AND :hasta";

    // Consulta 3: productos más vendidos (GROUP BY + HAVING)
    public static final String JPQL_3 = "SELECT pr.nombre, SUM(d.cantidad) AS unidades "
            + "FROM DetallePedido d JOIN d.producto pr JOIN d.pedido pe "
            + "WHERE pe.estado = :estado "
            + "GROUP BY pr.nombre "
            + "HAVING SUM(d.cantidad) >= :minimo "
            + "ORDER BY unidades DESC, pr.nombre";

    // Consulta 4: proveedores de una categoría (muchos a muchos), orden por nombre
    public static final String JPQL_4 = "SELECT DISTINCT pv.id, pv.nombre, pv.ciudad "
            + "FROM Producto p JOIN p.proveedores pv JOIN p.categoria c "
            + "WHERE c.nombre = :categoria "
            + "ORDER BY pv.nombre";

    private static final String CONTEO_4 = "SELECT COUNT(DISTINCT pv.id) "
            + "FROM Producto p JOIN p.proveedores pv JOIN p.categoria c WHERE c.nombre = :categoria";

    private Consultas() {
    }

    public static Pagina<FilaProducto> productos(String categoria, double precioMinimo, int pagina, int tamanio) {
        return paginar(JPQL_1, CONTEO_1, pagina, tamanio,
                r -> new FilaProducto((String) r[0], ((Number) r[1]).doubleValue(), ((Number) r[2]).intValue()),
                parametros("categoria", categoria, "minimo", precioMinimo));
    }

    public static Pagina<FilaPedido> pedidos(String ciudad, LocalDate desde, LocalDate hasta,
                                             int pagina, int tamanio) {
        return paginar(JPQL_2, CONTEO_2, pagina, tamanio,
                r -> new FilaPedido((LocalDate) r[0], (String) r[1], estado(r[2]),
                        ((Number) r[3]).doubleValue()),
                parametros("ciudad", ciudad, "desde", desde, "hasta", hasta));
    }

    public static Pagina<FilaVendido> masVendidos(EstadoPedido estado, long minimo, int pagina, int tamanio) {
        // Con HAVING no hay una consulta de conteo simple: se cuenta con la lista completa
        return paginar(JPQL_3, null, pagina, tamanio,
                r -> new FilaVendido((String) r[0], ((Number) r[1]).longValue()),
                parametros("estado", estado, "minimo", minimo));
    }

    public static Pagina<FilaProveedor> proveedores(String categoria, int pagina, int tamanio) {
        return paginar(JPQL_4, CONTEO_4, pagina, tamanio,
                r -> new FilaProveedor((String) r[1], (String) r[2]),
                parametros("categoria", categoria));
    }

    private static EstadoPedido estado(Object valor) {
        return valor instanceof EstadoPedido e ? e : EstadoPedido.valueOf(String.valueOf(valor));
    }

    private static Map<String, Object> parametros(Object... pares) {
        Map<String, Object> mapa = new LinkedHashMap<>();
        for (int i = 0; i < pares.length; i += 2) {
            mapa.put((String) pares[i], pares[i + 1]);
        }
        return mapa;
    }

    // Cuenta el total de resultados y trae solo la página pedida (setFirstResult / setMaxResults)
    private static <T> Pagina<T> paginar(String jpql, String conteo, int pagina, int tamanio,
                                         Function<Object[], T> fila, Map<String, Object> datos) {
        return Transacciones.leer(em -> {
            TypedQuery<Object[]> consulta = em.createQuery(jpql, Object[].class);
            datos.forEach(consulta::setParameter);
            long total;
            if (conteo != null) {
                TypedQuery<Long> contar = em.createQuery(conteo, Long.class);
                datos.forEach(contar::setParameter);
                total = contar.getSingleResult();
            } else {
                total = consulta.getResultList().size();
            }
            consulta.setFirstResult(pagina * tamanio);
            consulta.setMaxResults(tamanio);
            List<T> filas = consulta.getResultList().stream().map(fila).toList();
            return new Pagina<>(filas, pagina, tamanio, total);
        });
    }
}
