package com.tarea.tareajpa;

import com.tarea.tareajpa.entidades.EstadoPedido;

import java.awt.*;
import java.time.LocalDate;
import java.time.format.DateTimeParseException;
import java.util.List;
import java.util.function.Function;
import javax.swing.*;

/**
 * Ventana principal del proyecto Pintulac. Es la clase que se ejecuta con "Run".
 */
public class AplicacionTienda {

    public static void main(String[] args) {
        usarNimbus();
        try {
            BaseDatos.preparar();
            SwingUtilities.invokeLater(() -> new AplicacionTienda().crearVentana().setVisible(true));
        } catch (RuntimeException ex) {
            ex.printStackTrace();
            JOptionPane.showMessageDialog(null, "No se pudo conectar con PostgreSQL (JPA).\n"
                    + "Revisa que esté encendido\n"
                    + "y que la clave en db.properties sea la correcta.\n\n" + ex.getMessage(),
                    "Error", JOptionPane.ERROR_MESSAGE);
        }
    }

    private static void usarNimbus() {
        try {
            for (UIManager.LookAndFeelInfo info : UIManager.getInstalledLookAndFeels()) {
                if ("Nimbus".equals(info.getName())) {
                    UIManager.setLookAndFeel(info.getClassName());
                    return;
                }
            }
        } catch (ReflectiveOperationException | UnsupportedLookAndFeelException ex) {
            // si no está disponible se usa la apariencia por defecto
        }
    }

    JFrame crearVentana() {
        JTabbedPane pestanias = new JTabbedPane();
        ProductoServicio productos = new ProductoServicio();
        ClienteServicio clientes = new ClienteServicio();
        pestanias.addTab("Vender", new PanelVender(clientes, productos, new VentaServicio()));

        PanelSelector registrar = new PanelSelector("Quiero administrar:");
        registrar.agregar("Clientes", new PanelClientes(clientes));
        registrar.agregar("Productos", new PanelProductos(productos));
        pestanias.addTab("Registrar", registrar);

        PanelSelector consultas = new PanelSelector("Consulta:");
        consultas.agregar("1. Productos por categoría y precio", consultaProductos());
        consultas.agregar("2. Pedidos por ciudad y fecha", consultaPedidos());
        consultas.agregar("3. Productos más vendidos", consultaVendidos());
        consultas.agregar("4. Proveedores por categoría", consultaProveedores());
        pestanias.addTab("Consultas", consultas);
        // al abrir una pestaña se vuelve a leer la base, para reflejar los cambios
        pestanias.addChangeListener(e -> {
            if (pestanias.getSelectedComponent() instanceof Refrescable panel) {
                panel.actualizar();
            }
        });

        JFrame ventana = new JFrame("Pintulac - JPA + PostgreSQL");
        ventana.setDefaultCloseOperation(WindowConstants.DISPOSE_ON_CLOSE);
        ventana.add(pestanias, BorderLayout.CENTER);
        JLabel nota = new JLabel("Base de datos PostgreSQL (pintulac): los cambios quedan guardados.");
        nota.setBorder(BorderFactory.createEmptyBorder(4, 12, 6, 12));
        ventana.add(nota, BorderLayout.SOUTH);
        ventana.setSize(1000, 660);
        ventana.setMinimumSize(new Dimension(900, 600));
        ventana.setLocationRelativeTo(null);
        return ventana;
    }

    private PanelConsulta consultaProductos() {
        JComboBox<String> categoria = comboCategorias();
        JTextField minimo = new JTextField("15", 6);
        JPanel filtros = filtros(new JLabel("Categoría:"), categoria, new JLabel("Precio mínimo:"), minimo);
        return new PanelConsulta(filtros, new String[]{"Producto", "Precio", "Stock"}, Consultas.JPQL_1, pagina -> {
            double min = numero(minimo.getText());
            return filas(Consultas.productos((String) categoria.getSelectedItem(), min, pagina, 3),
                    f -> new Object[]{f.nombre(), dinero(f.precio()), f.stock()});
        });
    }

    private PanelConsulta consultaPedidos() {
        // las ciudades salen de los clientes registrados
        JComboBox<String> ciudad = new JComboBox<>();
        Runnable cargarCiudades = () -> {
            Object antes = ciudad.getSelectedItem();
            ciudad.removeAllItems();
            new ClienteServicio().ciudades().forEach(ciudad::addItem);
            ciudad.setSelectedItem(antes == null ? "Quito" : antes);
        };
        cargarCiudades.run();
        JTextField desde = new JTextField("2026-10-01", 9);
        JTextField hasta = new JTextField(LocalDate.now().toString(), 9);
        JPanel filtros = filtros(new JLabel("Ciudad:"), ciudad, new JLabel("Desde:"), desde,
                new JLabel("Hasta:"), hasta);
        PanelConsulta panel = new PanelConsulta(filtros, new String[]{"Fecha", "Cliente", "Estado", "Total"},
                Consultas.JPQL_2, pagina -> {
                    LocalDate inicio = fecha(desde.getText());
                    LocalDate fin = fecha(hasta.getText());
                    if (inicio.isAfter(fin)) {
                        throw new IllegalArgumentException("La fecha inicial no puede ser posterior a la final.");
                    }
                    return filas(Consultas.pedidos((String) ciudad.getSelectedItem(), inicio, fin, pagina, 2),
                            f -> new Object[]{f.fecha(), f.cliente(), f.estado(), dinero(f.total())});
                });
        // antes de volver a consultar se actualiza la lista de ciudades
        panel.antesDeActualizar(cargarCiudades);
        return panel;
    }

    private PanelConsulta consultaVendidos() {
        JComboBox<EstadoPedido> estado = new JComboBox<>(EstadoPedido.values());
        estado.setSelectedItem(EstadoPedido.PAGADO);
        JSpinner minimo = new JSpinner(new SpinnerNumberModel(2, 1, 1000, 1));
        JPanel filtros = filtros(new JLabel("Estado del pedido:"), estado, new JLabel("Mínimo de unidades:"), minimo);
        return new PanelConsulta(filtros, new String[]{"Producto", "Unidades"}, Consultas.JPQL_3,
                pagina -> filas(Consultas.masVendidos((EstadoPedido) estado.getSelectedItem(),
                        ((Number) minimo.getValue()).longValue(), pagina, 3),
                        f -> new Object[]{f.producto(), f.unidades()}));
    }

    private PanelConsulta consultaProveedores() {
        JComboBox<String> categoria = comboCategorias();
        return new PanelConsulta(filtros(new JLabel("Categoría:"), categoria),
                new String[]{"Proveedor", "Ciudad"}, Consultas.JPQL_4,
                pagina -> filas(Consultas.proveedores((String) categoria.getSelectedItem(), pagina, 5),
                        f -> new Object[]{f.nombre(), f.ciudad()}));
    }

    private JComboBox<String> comboCategorias() {
        JComboBox<String> combo = new JComboBox<>();
        new ProductoServicio().categorias().forEach(c -> combo.addItem(c.nombre()));
        combo.setSelectedItem("Pinturas");
        return combo;
    }

    // Convierte cada resultado de una consulta en una fila de la tabla
    private static <T> Pagina<Object[]> filas(Pagina<T> r, Function<T, Object[]> aFila) {
        return new Pagina<>(r.filas().stream().map(aFila).toList(), r.numero(), r.tamanio(), r.total());
    }

    private static JPanel filtros(JComponent... componentes) {
        JPanel panel = new JPanel(new FlowLayout(FlowLayout.LEFT));
        for (JComponent c : componentes) {
            panel.add(c);
        }
        return panel;
    }

    private static String dinero(double valor) {
        return String.format("$%.2f", valor);
    }

    private static double numero(String texto) {
        try {
            return Double.parseDouble(texto.trim().replace(',', '.'));
        } catch (NumberFormatException ex) {
            throw new IllegalArgumentException("El precio mínimo debe ser un número.");
        }
    }

    private static LocalDate fecha(String texto) {
        try {
            return LocalDate.parse(texto.trim());
        } catch (DateTimeParseException ex) {
            throw new IllegalArgumentException("Escribe las fechas como año-mes-día, por ejemplo 2026-10-01.");
        }
    }
}
