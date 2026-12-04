package com.tarea.tareajpa;

import java.awt.*;
import java.util.List;
import javax.swing.*;
import javax.swing.table.DefaultTableModel;

// Pestaña para registrar, modificar y eliminar clientes
public class PanelClientes extends JPanel implements Refrescable {

    private final ClienteServicio servicio;
    private final DefaultTableModel modelo = new DefaultTableModel(
            new String[]{"Nombre", "Correo", "Teléfono", "Ciudad"}, 0) {
        @Override
        public boolean isCellEditable(int fila, int columna) {
            return false;
        }
    };
    private final JTable tabla = new JTable(modelo);
    private final JTextField nombre = new JTextField(18);
    private final JTextField correo = new JTextField(18);
    private final JTextField telefono = new JTextField(18);
    private final JTextField ciudad = new JTextField(18);
    private final JTextField direccion = new JTextField(18);
    private final JButton eliminar = new JButton("Eliminar");

    private List<ClienteServicio.DatosCliente> clientes = List.of();
    private Long idActual; // null = cliente nuevo

    public PanelClientes(ClienteServicio servicio) {
        super(new BorderLayout(12, 12));
        this.servicio = servicio;
        setBorder(BorderFactory.createEmptyBorder(12, 12, 12, 12));

        tabla.setSelectionMode(ListSelectionModel.SINGLE_SELECTION);
        tabla.setRowHeight(24);
        tabla.getSelectionModel().addListSelectionListener(e -> {
            if (!e.getValueIsAdjusting() && tabla.getSelectedRow() >= 0) {
                mostrar(clientes.get(tabla.getSelectedRow()));
            }
        });
        add(new JScrollPane(tabla), BorderLayout.CENTER);
        add(crearFormulario(), BorderLayout.EAST);
        actualizar();
    }

    private JPanel crearFormulario() {
        JPanel form = new JPanel(new GridBagLayout());
        form.setBorder(BorderFactory.createTitledBorder("Cliente"));
        GridBagConstraints g = new GridBagConstraints();
        g.gridx = 0;
        g.gridy = 0;
        g.fill = GridBagConstraints.HORIZONTAL;
        g.insets = new Insets(2, 8, 2, 8);

        Component[] campos = {
            new JLabel("Nombre *"), nombre,
            new JLabel("Correo"), correo,
            new JLabel("Teléfono"), telefono,
            new JLabel("Ciudad *"), ciudad,
            new JLabel("Dirección"), direccion
        };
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
        g.weighty = 1;
        form.add(new JLabel(), g);
        return form;
    }

    @Override
    public void actualizar() {
        clientes = servicio.listar();
        modelo.setRowCount(0);
        for (ClienteServicio.DatosCliente c : clientes) {
            modelo.addRow(new Object[]{c.nombre(), c.correo(), c.telefono(), c.ciudad()});
        }
        limpiar();
    }

    private void mostrar(ClienteServicio.DatosCliente c) {
        idActual = c.id();
        nombre.setText(c.nombre());
        correo.setText(c.correo());
        telefono.setText(c.telefono());
        ciudad.setText(c.ciudad());
        direccion.setText(c.direccion());
        eliminar.setEnabled(true);
    }

    private void limpiar() {
        idActual = null;
        tabla.clearSelection();
        for (JTextField campo : new JTextField[]{nombre, correo, telefono, ciudad, direccion}) {
            campo.setText("");
        }
        eliminar.setEnabled(false);
        nombre.requestFocusInWindow();
    }

    private void guardar() {
        String n = nombre.getText().trim();
        String co = correo.getText().trim();
        String t = telefono.getText().trim();
        String ci = ciudad.getText().trim();
        String di = direccion.getText().trim();
        if (n.isEmpty() || ci.isEmpty()) {
            avisar("El nombre y la ciudad son obligatorios.");
            return;
        }
        if (n.length() > 100 || co.length() > 120 || t.length() > 20 || ci.length() > 80 || di.length() > 150) {
            avisar("Uno de los campos es demasiado largo.");
            return;
        }
        if (!co.isEmpty() && !co.matches("[^@\\s]+@[^@\\s]+\\.[^@\\s]+")) {
            avisar("El correo no tiene un formato válido.");
            return;
        }
        try {
            servicio.guardar(idActual, n, co.isEmpty() ? null : co, t, ci, di);
            actualizar();
        } catch (RuntimeException ex) {
            avisar("No se pudo guardar: " + ex.getMessage());
        }
    }

    private void eliminar() {
        if (idActual == null || JOptionPane.showConfirmDialog(this, "¿Eliminar el cliente seleccionado?",
                "Confirmar", JOptionPane.YES_NO_OPTION) != JOptionPane.YES_OPTION) {
            return;
        }
        try {
            servicio.eliminar(idActual);
            actualizar();
        } catch (RuntimeException ex) {
            avisar(ex.getMessage());
        }
    }

    private void avisar(String mensaje) {
        JOptionPane.showMessageDialog(this, mensaje, "Aviso", JOptionPane.WARNING_MESSAGE);
    }
}
