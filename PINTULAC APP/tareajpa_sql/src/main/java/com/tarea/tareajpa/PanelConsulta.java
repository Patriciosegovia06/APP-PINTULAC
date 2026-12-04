package com.tarea.tareajpa;

import java.awt.*;
import java.util.function.IntFunction;
import javax.swing.*;
import javax.swing.table.DefaultTableModel;

// Pestaña genérica de consulta: filtros, tabla de resultados, paginación y la consulta JPQL usada
public class PanelConsulta extends JPanel implements Refrescable {

    private final DefaultTableModel modelo;
    private final IntFunction<Pagina<Object[]>> consulta;
    private final JLabel estado = new JLabel();
    private final JButton anterior = new JButton("< Anterior");
    private final JButton siguiente = new JButton("Siguiente >");
    private int pagina = 0;
    private Runnable preparar = () -> { };

    public PanelConsulta(JPanel filtros, String[] columnas, String jpql, IntFunction<Pagina<Object[]>> consulta) {
        super(new BorderLayout(8, 8));
        this.consulta = consulta;
        setBorder(BorderFactory.createEmptyBorder(12, 12, 12, 12));

        modelo = new DefaultTableModel(columnas, 0) {
            @Override
            public boolean isCellEditable(int fila, int columna) {
                return false;
            }
        };
        JTable tabla = new JTable(modelo);
        tabla.setRowHeight(24);

        JButton buscar = new JButton("Buscar");
        buscar.addActionListener(e -> {
            pagina = 0;
            actualizar();
        });
        filtros.add(buscar);

        anterior.addActionListener(e -> {
            pagina--;
            actualizar();
        });
        siguiente.addActionListener(e -> {
            pagina++;
            actualizar();
        });
        JPanel paginacion = new JPanel();
        paginacion.add(anterior);
        paginacion.add(estado);
        paginacion.add(siguiente);

        JTextArea texto = new JTextArea(jpql, 3, 60);
        texto.setEditable(false);
        texto.setLineWrap(true);
        texto.setWrapStyleWord(true);
        texto.setFont(new Font(Font.MONOSPACED, Font.PLAIN, 12));
        JScrollPane cajaSql = new JScrollPane(texto);
        cajaSql.setBorder(BorderFactory.createTitledBorder("Consulta JPQL"));

        JPanel abajo = new JPanel(new BorderLayout());
        abajo.add(paginacion, BorderLayout.NORTH);
        abajo.add(cajaSql, BorderLayout.CENTER);

        add(filtros, BorderLayout.NORTH);
        add(new JScrollPane(tabla), BorderLayout.CENTER);
        add(abajo, BorderLayout.SOUTH);
    }

    // Acción que se ejecuta al abrir la pestaña (por ejemplo, recargar una lista de filtros)
    public void antesDeActualizar(Runnable accion) {
        preparar = accion;
    }

    @Override
    public void actualizar() {
        preparar.run();
        try {
            Pagina<Object[]> r = consulta.apply(pagina);
            if (pagina > 0 && pagina >= r.totalPaginas()) { // los datos cambiaron
                pagina = 0;
                r = consulta.apply(pagina);
            }
            modelo.setRowCount(0);
            r.filas().forEach(modelo::addRow);
            estado.setText(r.total() == 0 ? "Sin resultados"
                    : "Página " + (pagina + 1) + " de " + r.totalPaginas() + "  (" + r.total() + " resultados)");
            anterior.setEnabled(pagina > 0);
            siguiente.setEnabled(pagina + 1 < r.totalPaginas());
        } catch (IllegalArgumentException ex) { // filtro mal escrito
            JOptionPane.showMessageDialog(this, ex.getMessage(), "Revisa los filtros", JOptionPane.WARNING_MESSAGE);
        }
    }
}
