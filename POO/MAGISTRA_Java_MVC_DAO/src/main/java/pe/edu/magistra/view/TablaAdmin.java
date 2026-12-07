package pe.edu.magistra.view;

import javax.swing.*;
import javax.swing.table.*;
import java.awt.*;
import java.awt.event.MouseAdapter;
import java.awt.event.MouseEvent;
import java.awt.geom.Path2D;
import java.util.Arrays;
import java.util.List;
import java.util.function.Function;

@SuppressWarnings("unchecked")
final class TablaAdmin<T> extends JPanel {
    @FunctionalInterface
    interface Accion<T> {
        void ejecutar(T registro) throws Exception;
    }

    private static final int ANCHO_ACCIONES = 104;

    private final DefaultTableModel modelo;
    private final JTable tabla;
    private final int columnaAcciones;
    private final JLabel cantidad = UI.texto("", 12, Font.PLAIN, UI.SECUNDARIO);
    private final Function<T, Object[]> columnas;
    private final Accion<T> editar;
    private final Accion<T> eliminar;
    private List<T> datos = List.of();

    TablaAdmin(String nombre, Function<T, Object[]> columnas, Accion<T> editar,
               Accion<T> eliminar, String... cabeceras) {
        super(new BorderLayout(0, 6));
        this.columnas = columnas;
        this.editar = editar;
        this.eliminar = eliminar;
        this.columnaAcciones = cabeceras.length;
        setOpaque(false);

        String[] columnasConAcciones = Arrays.copyOf(cabeceras, cabeceras.length + 1);
        columnasConAcciones[cabeceras.length] = "Acciones";
        modelo = new DefaultTableModel(columnasConAcciones, 0) {
            @Override
            public boolean isCellEditable(int fila, int columna) {
                return columna == columnaAcciones;
            }
        };

        tabla = new JTable(modelo);
        tabla.getAccessibleContext().setAccessibleName(nombre);
        tabla.setFont(UI.FONT);
        tabla.setRowHeight(42);
        tabla.setForeground(UI.TINTA);
        tabla.setShowGrid(false);
        tabla.setFillsViewportHeight(true);
        tabla.setSelectionMode(ListSelectionModel.SINGLE_SELECTION);
        tabla.setSelectionBackground(UI.AZUL_CLARO);
        tabla.setSelectionForeground(UI.TINTA);
        tabla.setAutoCreateRowSorter(true);
        tabla.setDefaultRenderer(Object.class, new Celda());
        tabla.addMouseMotionListener(new MouseAdapter() {
            @Override
            public void mouseMoved(MouseEvent e) {
                int columnaVista = tabla.columnAtPoint(e.getPoint());
                boolean sobreAcciones = columnaVista >= 0
                        && tabla.convertColumnIndexToModel(columnaVista) == columnaAcciones;
                tabla.setCursor(Cursor.getPredefinedCursor(
                        sobreAcciones ? Cursor.HAND_CURSOR : Cursor.DEFAULT_CURSOR));
            }
        });
        tabla.addMouseListener(new MouseAdapter() {
            @Override
            public void mouseExited(MouseEvent e) {
                tabla.setCursor(Cursor.getPredefinedCursor(Cursor.DEFAULT_CURSOR));
            }
        });
        tabla.getColumnModel().getColumn(columnaAcciones).setPreferredWidth(ANCHO_ACCIONES);
        tabla.getColumnModel().getColumn(columnaAcciones).setMinWidth(ANCHO_ACCIONES);
        tabla.getColumnModel().getColumn(columnaAcciones).setMaxWidth(ANCHO_ACCIONES);
        tabla.getColumnModel().getColumn(columnaAcciones).setCellRenderer(new AccionesRenderer());
        tabla.getColumnModel().getColumn(columnaAcciones).setCellEditor(new AccionesEditor());

        DefaultTableCellRenderer encabezado = new DefaultTableCellRenderer();
        encabezado.setOpaque(true);
        encabezado.setBackground(UI.MARINO);
        encabezado.setForeground(Color.WHITE);
        encabezado.setFont(UI.FONT.deriveFont(Font.BOLD));
        encabezado.setBorder(UI.margen(8, 9, 8, 9));
        encabezado.setHorizontalAlignment(SwingConstants.LEADING);
        tabla.getTableHeader().setDefaultRenderer(encabezado);

        JScrollPane scroll = new JScrollPane(tabla);
        scroll.setBorder(BorderFactory.createLineBorder(UI.LINEA));
        add(scroll);
        add(cantidad, BorderLayout.SOUTH);
    }

    void mostrar(List<T> elementos) {
        datos = List.copyOf(elementos);
        modelo.setRowCount(0);
        for (T elemento : datos) {
            Object[] valores = columnas.apply(elemento);
            Object[] fila = Arrays.copyOf(valores, valores.length + 1);
            fila[valores.length] = elemento;
            modelo.addRow(fila);
        }
        cantidad.setText(datos.isEmpty() ? "Sin resultados." : "Registros encontrados: " + datos.size());
    }

    T seleccionado() {
        int fila = tabla.getSelectedRow();
        if (fila < 0) {
            throw new IllegalArgumentException("Selecciona un registro del listado.");
        }
        return datos.get(tabla.convertRowIndexToModel(fila));
    }

    private final class Celda extends DefaultTableCellRenderer {
        @Override
        public Component getTableCellRendererComponent(JTable t, Object valor, boolean seleccion,
                                                        boolean foco, int fila, int columna) {
            super.getTableCellRendererComponent(t, valor, seleccion, foco, fila, columna);
            putClientProperty("html.disable", true);
            setText(valor == null ? "—" : valor.toString());
            setToolTipText(getText());
            if (!seleccion) {
                setBackground(fila % 2 == 0 ? Color.WHITE : UI.FONDO);
            }
            setBorder(UI.margen(0, 9, 0, 9));
            return this;
        }
    }

    private JPanel acciones(T registro, boolean seleccionada) {
        JPanel panel = new JPanel(new FlowLayout(FlowLayout.CENTER, 4, 0));
        panel.setOpaque(true);
        panel.setBackground(seleccionada ? UI.AZUL_CLARO : Color.WHITE);
        panel.add(botonAccion("Editar", new IconoAccion(IconoAccion.Tipo.EDITAR)));
        panel.add(botonAccion(estaInactivo(registro) ? "Reactivar" : "Eliminar",
                new IconoAccion(IconoAccion.Tipo.ELIMINAR)));
        return panel;
    }

    private boolean estaInactivo(T registro) {
        if (registro instanceof pe.edu.magistra.model.Usuario usuario) return !usuario.isEstado();
        if (registro instanceof pe.edu.magistra.model.Categoria categoria) return !categoria.isEstado();
        if (registro instanceof pe.edu.magistra.model.Tema tema) return !tema.isEstado();
        if (registro instanceof pe.edu.magistra.model.Pregunta pregunta) return !pregunta.isEstado();
        if (registro instanceof pe.edu.magistra.model.Recurso recurso) return !recurso.isEstado();
        return false;
    }

    private JButton botonAccion(String nombre, IconoAccion icono) {
        JButton boton = new JButton(icono);
        boton.setToolTipText(nombre);
        boton.getAccessibleContext().setAccessibleName(nombre);
        boton.setPreferredSize(new Dimension(38, 34));
        boton.setBorder(UI.margen(4, 5, 4, 5));
        boton.setContentAreaFilled(false);
        boton.setFocusPainted(false);
        boton.setCursor(Cursor.getPredefinedCursor(Cursor.HAND_CURSOR));
        return boton;
    }

    private final class AccionesRenderer implements TableCellRenderer {
        @Override
        public Component getTableCellRendererComponent(JTable t, Object valor, boolean seleccion,
                                                        boolean foco, int fila, int columna) {
            return acciones((T) valor, seleccion);
        }
    }

    private final class AccionesEditor extends AbstractCellEditor implements TableCellEditor {
        private JPanel panel;
        private T registro;

        @Override
        public Component getTableCellEditorComponent(JTable t, Object valor, boolean seleccion,
                                                     int fila, int columna) {
            registro = (T) valor;
            panel = acciones(registro, true);
            JButton editarBoton = (JButton) panel.getComponent(0);
            JButton eliminarBoton = (JButton) panel.getComponent(1);
            editarBoton.addActionListener(e -> ejecutar(editar));
            eliminarBoton.addActionListener(e -> ejecutar(eliminar));
            return panel;
        }

        private void ejecutar(Accion<T> accion) {
            try {
                accion.ejecutar(registro);
            } catch (Exception error) {
                UI.error(TablaAdmin.this, "No se pudo completar la acción", error);
            } finally {
                fireEditingStopped();
            }
        }

        @Override
        public Object getCellEditorValue() {
            return registro;
        }
    }

    private static final class IconoAccion implements Icon {
        enum Tipo { EDITAR, ELIMINAR }

        private final Tipo tipo;

        IconoAccion(Tipo tipo) {
            this.tipo = tipo;
        }

        @Override
        public int getIconWidth() { return 22; }

        @Override
        public int getIconHeight() { return 22; }

        @Override
        public void paintIcon(Component componente, Graphics graphics, int x, int y) {
            Graphics2D g = (Graphics2D) graphics.create();
            g.setRenderingHint(RenderingHints.KEY_ANTIALIASING, RenderingHints.VALUE_ANTIALIAS_ON);
            g.translate(x, y);
            g.setColor(tipo == Tipo.EDITAR ? UI.AZUL : UI.ROJO);
            g.setStroke(new BasicStroke(2.1f, BasicStroke.CAP_ROUND, BasicStroke.JOIN_ROUND));
            if (tipo == Tipo.EDITAR) {
                Path2D lapiz = new Path2D.Double();
                lapiz.moveTo(4, 17);
                lapiz.lineTo(5, 12);
                lapiz.lineTo(15, 2);
                lapiz.lineTo(20, 7);
                lapiz.lineTo(10, 17);
                lapiz.closePath();
                g.fill(lapiz);
                g.setColor(Color.WHITE);
                g.drawLine(14, 3, 19, 8);
                g.drawLine(4, 17, 9, 16);
            } else {
                g.fillRoundRect(5, 6, 12, 14, 2, 2);
                g.fillRect(3, 4, 16, 2);
                g.fillRoundRect(8, 1, 6, 3, 2, 2);
                g.setColor(Color.WHITE);
                g.setStroke(new BasicStroke(1.2f));
                g.drawLine(9, 9, 9, 17);
                g.drawLine(13, 9, 13, 17);
            }
            g.dispose();
        }
    }
}
