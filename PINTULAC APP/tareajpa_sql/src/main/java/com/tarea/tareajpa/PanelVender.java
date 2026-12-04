package com.tarea.tareajpa;

import java.awt.*;
import java.util.ArrayList;
import java.util.LinkedHashMap;
import java.util.List;
import java.util.Map;
import javax.swing.*;
import javax.swing.table.DefaultTableModel;

// Pestaña de ventas: elegir cliente, llenar el carrito y registrar la venta
public class PanelVender extends JPanel implements Refrescable {

    // Producto tal como se ve en la lista desplegable
    private record Articulo(ProductoServicio.DatosProducto datos) {
        @Override
        public String toString() {
            return String.format("%s - $%.2f (stock: %d)", datos.nombre(), datos.precio(), datos.stock());
        }
    }

    private final ClienteServicio clienteServicio;
    private final ProductoServicio productoServicio;
    private final VentaServicio ventaServicio;

    private final JComboBox<ClienteServicio.DatosCliente> cliente = new JComboBox<>();
    private final JComboBox<Articulo> producto = new JComboBox<>();
    private final JSpinner cantidad = new JSpinner(new SpinnerNumberModel(1, 1, 10000, 1));
    private final DefaultTableModel modelo = new DefaultTableModel(
            new String[]{"Producto", "Cantidad", "Precio", "Subtotal"}, 0) {
        @Override
        public boolean isCellEditable(int fila, int columna) {
            return false;
        }
    };
    private final JTable tabla = new JTable(modelo);
    private final JLabel total = new JLabel();

    private final Map<Long, Integer> carrito = new LinkedHashMap<>(); // id producto -> cantidad
    private final Map<Long, ProductoServicio.DatosProducto> catalogo = new LinkedHashMap<>();

    public PanelVender(ClienteServicio clienteServicio, ProductoServicio productoServicio,
                       VentaServicio ventaServicio) {
        super(new BorderLayout(8, 8));
        this.clienteServicio = clienteServicio;
        this.productoServicio = productoServicio;
        this.ventaServicio = ventaServicio;
        setBorder(BorderFactory.createEmptyBorder(12, 12, 12, 12));

        JButton agregar = new JButton("Agregar al carrito");
        agregar.addActionListener(e -> agregar());

        JPanel arriba = new JPanel(new GridBagLayout());
        GridBagConstraints g = new GridBagConstraints();
        g.insets = new Insets(4, 4, 4, 4);
        g.anchor = GridBagConstraints.WEST;
        g.fill = GridBagConstraints.HORIZONTAL;
        agregarFila(arriba, g, 0, new JLabel("Cliente:"), cliente);
        agregarFila(arriba, g, 1, new JLabel("Producto:"), producto);
        agregarFila(arriba, g, 2, new JLabel("Cantidad:"), cantidad);
        g.gridx = 1;
        g.gridy = 3;
        g.fill = GridBagConstraints.NONE;
        arriba.add(agregar, g);

        JButton quitar = new JButton("Quitar línea");
        quitar.addActionListener(e -> quitar());
        JButton vender = new JButton("Registrar venta");
        vender.addActionListener(e -> vender());
        total.setFont(total.getFont().deriveFont(Font.BOLD, 18f));
        JPanel botones = new JPanel(new FlowLayout(FlowLayout.RIGHT, 12, 0));
        botones.add(total);
        botones.add(vender);
        JPanel abajo = new JPanel(new BorderLayout());
        abajo.add(quitar, BorderLayout.WEST);
        abajo.add(botones, BorderLayout.EAST);

        tabla.setRowHeight(24);
        add(arriba, BorderLayout.NORTH);
        add(new JScrollPane(tabla), BorderLayout.CENTER);
        add(abajo, BorderLayout.SOUTH);
        actualizar();
    }

    private static void agregarFila(JPanel panel, GridBagConstraints g, int fila, JComponent etiqueta,
                                    JComponent campo) {
        g.gridy = fila;
        g.gridx = 0;
        g.weightx = 0;
        panel.add(etiqueta, g);
        g.gridx = 1;
        g.weightx = 1;
        panel.add(campo, g);
    }

    @Override
    public void actualizar() {
        ClienteServicio.DatosCliente antes = (ClienteServicio.DatosCliente) cliente.getSelectedItem();
        cliente.removeAllItems();
        for (ClienteServicio.DatosCliente c : clienteServicio.listar()) {
            cliente.addItem(c);
            if (antes != null && c.id().equals(antes.id())) {
                cliente.setSelectedItem(c);
            }
        }
        Articulo elegido = (Articulo) producto.getSelectedItem();
        producto.removeAllItems();
        catalogo.clear();
        for (ProductoServicio.DatosProducto p : productoServicio.listar()) {
            catalogo.put(p.id(), p);
            Articulo a = new Articulo(p);
            producto.addItem(a);
            if (elegido != null && p.id().equals(elegido.datos().id())) {
                producto.setSelectedItem(a);
            }
        }
        carrito.keySet().retainAll(catalogo.keySet()); // quita productos eliminados
        pintarCarrito();
    }

    private void agregar() {
        Articulo a = (Articulo) producto.getSelectedItem();
        if (a == null) {
            return;
        }
        int nueva = carrito.getOrDefault(a.datos().id(), 0) + (Integer) cantidad.getValue();
        if (nueva > a.datos().stock()) {
            avisar("No hay stock suficiente. Disponible: " + a.datos().stock());
            return;
        }
        carrito.put(a.datos().id(), nueva);
        cantidad.setValue(1);
        pintarCarrito();
    }

    private void quitar() {
        int fila = tabla.getSelectedRow();
        if (fila < 0) {
            avisar("Selecciona una línea del carrito.");
            return;
        }
        List<Long> ids = new ArrayList<>(carrito.keySet());
        carrito.remove(ids.get(fila));
        pintarCarrito();
    }

    private void pintarCarrito() {
        modelo.setRowCount(0);
        double suma = 0;
        for (Map.Entry<Long, Integer> linea : carrito.entrySet()) {
            ProductoServicio.DatosProducto p = catalogo.get(linea.getKey());
            double subtotal = p.precio() * linea.getValue();
            suma += subtotal;
            modelo.addRow(new Object[]{p.nombre(), linea.getValue(), String.format("$%.2f", p.precio()),
                String.format("$%.2f", subtotal)});
        }
        total.setText(String.format("Total: $%.2f", suma));
    }

    private void vender() {
        ClienteServicio.DatosCliente c = (ClienteServicio.DatosCliente) cliente.getSelectedItem();
        if (c == null) {
            avisar("Primero registra un cliente.");
            return;
        }
        try {
            VentaServicio.Recibo recibo = ventaServicio.vender(c.id(), carrito);
            carrito.clear();
            actualizar();
            JOptionPane.showMessageDialog(this, String.format("Venta registrada.%nPedido N.° %d%nCliente: %s%nTotal: $%.2f",
                    recibo.pedidoId(), c.nombre(), recibo.total()));
        } catch (RuntimeException ex) {
            avisar("No se pudo vender: " + ex.getMessage());
            actualizar();
        }
    }

    private void avisar(String mensaje) {
        JOptionPane.showMessageDialog(this, mensaje, "Aviso", JOptionPane.WARNING_MESSAGE);
    }
}
