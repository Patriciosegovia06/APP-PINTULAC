package com.tarea.tareajpa;

import java.awt.*;
import java.util.List;
import javax.swing.*;
import javax.swing.table.DefaultTableModel;

// Pestaña para registrar, modificar y eliminar productos
public class PanelProductos extends JPanel implements Refrescable {

    private final ProductoServicio servicio;
    private final DefaultTableModel modelo = new DefaultTableModel(
            new String[]{"ID", "Nombre", "Precio", "Stock", "Categoría"}, 0) {
        @Override
        public boolean isCellEditable(int fila, int columna) {
            return false;
        }
    };
    private final JTable tabla = new JTable(modelo);
    private final JTextField nombre = new JTextField(16);
    private final JTextField precio = new JTextField(16);
    private final JTextField stock = new JTextField(16);
    private final JComboBox<ProductoServicio.Opcion> categoria = new JComboBox<>();
    private final DefaultListModel<ProductoServicio.Opcion> modeloProveedores = new DefaultListModel<>();
    private final JList<ProductoServicio.Opcion> proveedores = new JList<>(modeloProveedores);
    private final JButton eliminar = new JButton("Eliminar");

    private List<ProductoServicio.DatosProducto> productos = List.of();
    private Long idActual; // null = producto nuevo

    public PanelProductos(ProductoServicio servicio) {
        super(new BorderLayout(12, 12));
        this.servicio = servicio;
        setBorder(BorderFactory.createEmptyBorder(12, 12, 12, 12));

        tabla.setSelectionMode(ListSelectionModel.SINGLE_SELECTION);
        tabla.setRowHeight(24);
        int[] anchos = {40, 240, 80, 60, 120}; // la columna Nombre necesita más espacio
        for (int i = 0; i < anchos.length; i++) {
            tabla.getColumnModel().getColumn(i).setPreferredWidth(anchos[i]);
        }
        tabla.getSelectionModel().addListSelectionListener(e -> {
            if (!e.getValueIsAdjusting() && tabla.getSelectedRow() >= 0) {
                mostrar(productos.get(tabla.getSelectedRow()));
            }
        });
        add(new JScrollPane(tabla), BorderLayout.CENTER);
        add(crearFormulario(), BorderLayout.EAST);

        servicio.categorias().forEach(categoria::addItem);
        servicio.proveedores().forEach(modeloProveedores::addElement);
        actualizar();
    }

    @Override
    public void actualizar() {
        recargar();
        limpiar();
    }

    private JPanel crearFormulario() {
        JPanel form = new JPanel(new GridBagLayout());
        form.setBorder(BorderFactory.createTitledBorder("Producto"));
        GridBagConstraints g = new GridBagConstraints();
        g.gridx = 0;
        g.gridy = 0;
        g.fill = GridBagConstraints.HORIZONTAL;
        g.insets = new Insets(2, 8, 2, 8);

        Component[] campos = {
            new JLabel("Nombre"), nombre,
            new JLabel("Precio ($)"), precio,
            new JLabel("Stock"), stock,
            new JLabel("Categoría"), categoria,
            new JLabel("Proveedores (Ctrl + clic para varios)"), new JScrollPane(proveedores)
        };
        proveedores.setVisibleRowCount(4);
        for (Component c : campos) {
            form.add(c, g);
            g.gridy++;
        }

        JButton nuevo = new JButton("Nuevo");
        JButton guardar = new JButton("Guardar");
        nuevo.addActionListener(e -> limpiar());
        guardar.addActionListener(e -> guardar());
        eliminar.addActionListener(e -> eliminar());
        JPanel botones = new JPanel(new GridLayout(1, 3, 6, 0));
        botones.add(nuevo);
        botones.add(guardar);
        botones.add(eliminar);
        g.insets = new Insets(12, 8, 8, 8);
        form.add(botones, g);

        g.gridy++;
        g.weighty = 1; // empuja el formulario hacia arriba
        form.add(new JLabel(), g);
        return form;
    }

    private void recargar() {
        productos = servicio.listar();
        modelo.setRowCount(0);
        for (ProductoServicio.DatosProducto p : productos) {
            modelo.addRow(new Object[]{p.id(), p.nombre(), String.format("$%.2f", p.precio()),
                p.stock(), p.categoria()});
        }
    }

    private void mostrar(ProductoServicio.DatosProducto p) {
        idActual = p.id();
        nombre.setText(p.nombre());
        precio.setText(String.valueOf(p.precio()));
        stock.setText(String.valueOf(p.stock()));
        for (int i = 0; i < categoria.getItemCount(); i++) {
            if (categoria.getItemAt(i).id().equals(p.categoriaId())) {
                categoria.setSelectedIndex(i);
            }
        }
        proveedores.clearSelection();
        for (int i = 0; i < modeloProveedores.size(); i++) {
            if (p.proveedorIds().contains(modeloProveedores.get(i).id())) {
                proveedores.addSelectionInterval(i, i);
            }
        }
        eliminar.setEnabled(true);
    }

    private void limpiar() {
        idActual = null;
        tabla.clearSelection();
        nombre.setText("");
        precio.setText("");
        stock.setText("");
        categoria.setSelectedIndex(categoria.getItemCount() > 0 ? 0 : -1);
        proveedores.clearSelection();
        eliminar.setEnabled(false);
        nombre.requestFocusInWindow();
    }

    private void guardar() {
        String texto = nombre.getText().trim();
        if (texto.isEmpty() || texto.length() > 100) {
            avisar("Escribe un nombre de 1 a 100 caracteres.");
            return;
        }
        double valor;
        int cantidad;
        try {
            valor = Double.parseDouble(precio.getText().trim().replace(',', '.'));
            cantidad = Integer.parseInt(stock.getText().trim());
        } catch (NumberFormatException ex) {
            avisar("El precio debe ser un número y el stock un número entero.");
            return;
        }
        if (!Double.isFinite(valor) || valor < 0 || cantidad < 0) {
            avisar("El precio y el stock no pueden ser negativos.");
            return;
        }
        ProductoServicio.Opcion elegida = (ProductoServicio.Opcion) categoria.getSelectedItem();
        List<Long> ids = proveedores.getSelectedValuesList().stream().map(ProductoServicio.Opcion::id).toList();
        try {
            servicio.guardar(idActual, texto, valor, cantidad, elegida.id(), ids);
            recargar();
            limpiar();
        } catch (RuntimeException ex) {
            avisar("No se pudo guardar: " + ex.getMessage());
        }
    }

    private void eliminar() {
        if (idActual == null || JOptionPane.showConfirmDialog(this, "¿Eliminar el producto seleccionado?",
                "Confirmar", JOptionPane.YES_NO_OPTION) != JOptionPane.YES_OPTION) {
            return;
        }
        try {
            servicio.eliminar(idActual);
            recargar();
            limpiar();
        } catch (RuntimeException ex) {
            avisar(ex.getMessage());
        }
    }

    private void avisar(String mensaje) {
        JOptionPane.showMessageDialog(this, mensaje, "Aviso", JOptionPane.WARNING_MESSAGE);
    }
}
