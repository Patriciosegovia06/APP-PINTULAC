package com.tarea.tareajpa;

import com.tarea.tareajpa.entidades.EstadoPedido;

import java.time.LocalDate;

/**
 * Unidad 3 - Consultas de datos con JPA (JPQL), versión de consola.
 *
 * Carga datos de prueba y ejecuta las 4 consultas de la clase Consultas,
 * con filtros (WHERE), ordenamiento (ORDER BY) y paginación.
 */
public class TareaUnidad3 {

    public static void main(String[] args) {
        BaseDatos.preparar();
        consulta1();
        consulta2();
        consulta3();
        consulta4();
    }

    private static void consulta1() {
        int pagina = 0;
        Pagina<Consultas.FilaProducto> r;
        do {
            r = Consultas.productos("Pinturas", 15.0, pagina, 3);
            if (pagina == 0) {
                System.out.println("\n[Consulta 1] Productos de Pinturas con precio >= 15 (del más caro al más barato): " + r.total());
            }
            System.out.println("  Página " + (pagina + 1) + " de " + r.totalPaginas() + ":");
            r.filas().forEach(f -> System.out.println("    " + f.nombre() + " - $" + f.precio()));
        } while (++pagina < r.totalPaginas());
    }

    private static void consulta2() {
        LocalDate desde = LocalDate.of(2026, 10, 1);
        LocalDate hasta = LocalDate.of(2026, 11, 30);
        int pagina = 0;
        Pagina<Consultas.FilaPedido> r;
        do {
            r = Consultas.pedidos("Quito", desde, hasta, pagina, 2);
            if (pagina == 0) {
                System.out.println("\n[Consulta 2] Pedidos de clientes de Quito entre " + desde + " y " + hasta + ": " + r.total());
            }
            System.out.println("  Página " + (pagina + 1) + " de " + r.totalPaginas() + ":");
            r.filas().forEach(f -> System.out.println("    " + f.fecha() + " - " + f.cliente()
                    + " - " + f.estado() + " - total $" + f.total()));
        } while (++pagina < r.totalPaginas());
    }

    private static void consulta3() {
        System.out.println("\n[Consulta 3] Productos más vendidos en pedidos PAGADOS (mínimo 2 unidades):");
        int pagina = 0;
        Pagina<Consultas.FilaVendido> r;
        do {
            r = Consultas.masVendidos(EstadoPedido.PAGADO, 2L, pagina, 3);
            System.out.println("  Página " + (pagina + 1) + " de " + r.totalPaginas() + ":");
            r.filas().forEach(f -> System.out.println("    " + f.producto() + " - " + f.unidades() + " unidades"));
        } while (++pagina < r.totalPaginas());
    }

    private static void consulta4() {
        Pagina<Consultas.FilaProveedor> r = Consultas.proveedores("Pinturas", 0, 5);
        System.out.println("\n[Consulta 4] Proveedores de productos de Pinturas (por nombre):");
        r.filas().forEach(f -> System.out.println("    " + f.nombre() + " (" + f.ciudad() + ")"));
    }
}
