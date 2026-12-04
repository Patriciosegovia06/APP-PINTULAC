package com.tarea.tareajpa;

import java.awt.*;
import java.util.ArrayList;
import java.util.List;
import javax.swing.*;

// Una pestaña que agrupa varias pantallas y las cambia con una lista desplegable
public class PanelSelector extends JPanel implements Refrescable {

    private final JComboBox<String> opciones = new JComboBox<>();
    private final CardLayout cartas = new CardLayout();
    private final JPanel contenido = new JPanel(cartas);
    private final List<Refrescable> pantallas = new ArrayList<>();

    public PanelSelector(String etiqueta) {
        super(new BorderLayout());
        JPanel arriba = new JPanel(new FlowLayout(FlowLayout.LEFT, 12, 8));
        arriba.add(new JLabel(etiqueta));
        arriba.add(opciones);
        add(arriba, BorderLayout.NORTH);
        add(contenido, BorderLayout.CENTER);
        opciones.addActionListener(e -> {
            if (opciones.getSelectedIndex() >= 0 && opciones.getSelectedIndex() < pantallas.size()) {
                cartas.show(contenido, (String) opciones.getSelectedItem());
                actualizar();
            }
        });
    }

    public <T extends JComponent & Refrescable> void agregar(String nombre, T pantalla) {
        contenido.add(pantalla, nombre);
        pantallas.add(pantalla);
        opciones.addItem(nombre);
    }

    @Override
    public void actualizar() {
        pantallas.get(opciones.getSelectedIndex()).actualizar();
    }
}
