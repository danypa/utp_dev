package pe.edu.magistra.view;

import pe.edu.magistra.model.Usuario;
import javax.swing.*;
import javax.swing.border.Border;
import javax.swing.table.DefaultTableCellRenderer;
import javax.swing.table.DefaultTableModel;
import javax.swing.table.JTableHeader;
import javax.swing.table.TableColumn;
import java.awt.*;
import java.util.ArrayList;
import java.util.List;

enum TablaPracticas {
    HISTORIAL("Historial de prácticas", 1, 4,
            new String[]{"Fecha", "Tema", "Correctas", "Total", "Puntaje", "Tiempo"},
            110, 320, 92, 62, 84, 98),
    PROGRESO("Progreso por tema", 0, 2,
            new String[]{"Tema", "Intentos", "Mejor puntaje", "Promedio", "Mejor tiempo"},
            320, 90, 122, 98, 120);

    private static final Font NEGRITA = UI.FONT.deriveFont(Font.BOLD);
    private static final Border MARGEN_CELDA = UI.margen(0, 12, 0, 12);
    private static final Border FOCO_CELDA = BorderFactory.createCompoundBorder(
            BorderFactory.createLineBorder(UI.AZUL), UI.margen(0, 11, 0, 11));

    final String titulo;
    private final int columnaTema;
    private final int columnaPuntaje;
    private final String[] columnas;
    private final int[] anchos;

    TablaPracticas(String titulo, int columnaTema, int columnaPuntaje, String[] columnas, int... anchos) {
        this.titulo = titulo;
        this.columnaTema = columnaTema;
        this.columnaPuntaje = columnaPuntaje;
        this.columnas = columnas;
        this.anchos = anchos;
    }

    DefaultTableModel crearModelo() {
        return new DefaultTableModel(columnas, 0) {
            @Override
            public boolean isCellEditable(int fila, int columna) {
                return false;
            }
        };
    }

    @FunctionalInterface
    interface Consulta {
        Usuario cargar(DefaultTableModel modelo) throws Exception;
    }

    void preparar(JDialog vista, Consulta consulta) {
        vista.setTitle("MAGISTRA · " + titulo);
        AdminUI.preparar(vista, 900, 465);
        vista.setMinimumSize(new Dimension(640, 300));
        DefaultTableModel modelo = crearModelo();
        JPanel cuerpo = UI.panel(new BorderLayout(0, 12));
        cuerpo.setBorder(UI.margen(18, 20, 20, 20));
        String titular = "";
        try {
            Usuario usuario = consulta.cargar(modelo);
            String identidad = usuario.getNombreCompleto() + " (ID " + usuario.getIdUsuario() + ")";
            titular = identidad;
            int cantidad = modelo.getRowCount();
            if (cantidad == 0) {
                cuerpo.add(mensaje("Este postulante aún no tiene prácticas finalizadas."));
            } else {
                cuerpo.add(listado(modelo));
            }
            JButton pdf = UI.boton("Imprimir / guardar PDF", UI.Estilo.PRINCIPAL);
            pdf.addActionListener(e -> ExportacionReporte.elegirDestino(vista, pdf, titulo, identidad,
                    name().toLowerCase(java.util.Locale.ROOT) + "-" + usuario.getIdUsuario(),
                    List.of(columnas), filasParaPdf(modelo)));
            JPanel pie = UI.panel(new BorderLayout());
            String unidad = this == HISTORIAL ? (cantidad == 1 ? "intento finalizado" : "intentos finalizados")
                    : (cantidad == 1 ? "tema" : "temas");
            pie.add(UI.texto(cantidad + " " + unidad, 13, Font.PLAIN, UI.SECUNDARIO), BorderLayout.WEST);
            pie.add(pdf, BorderLayout.EAST);
            cuerpo.add(pie, BorderLayout.SOUTH);
        } catch (Exception e) {
            cuerpo.add(mensaje("No se pudo cargar el reporte."));
            UI.error(vista.getOwner(), "No se pudo cargar el reporte", e);
        }
        vista.setContentPane(UI.marco(titulo, titular, cuerpo));
    }

    private JLabel mensaje(String texto) {
        JLabel etiqueta = UI.texto(texto, 14, Font.PLAIN, UI.SECUNDARIO);
        etiqueta.setHorizontalAlignment(SwingConstants.CENTER);
        return etiqueta;
    }

    private List<List<String>> filasParaPdf(DefaultTableModel modelo) {
        List<List<String>> filas = new ArrayList<>(modelo.getRowCount());
        for (int i = 0; i < modelo.getRowCount(); i++) {
            List<String> fila = new ArrayList<>(columnas.length);
            for (int j = 0; j < columnas.length; j++) {
                fila.add(java.util.Objects.toString(modelo.getValueAt(i, j), ""));
            }
            filas.add(fila);
        }
        return filas;
    }

    private JScrollPane listado(DefaultTableModel modelo) {
        JTable tabla = new JTable(modelo);
        tabla.getAccessibleContext().setAccessibleName(titulo);
        tabla.setFont(UI.FONT);
        tabla.setForeground(UI.TINTA);
        tabla.setBackground(Color.WHITE);
        tabla.setSelectionBackground(new Color(0xDCEAFF));
        tabla.setSelectionForeground(UI.TINTA);
        tabla.setRowHeight(42);
        tabla.setShowGrid(false);
        tabla.setIntercellSpacing(new Dimension(0, 0));
        tabla.setFillsViewportHeight(true);
        tabla.setDefaultRenderer(Object.class, new Celda());

        for (int i = 0; i < anchos.length; i++) {
            TableColumn columna = tabla.getColumnModel().getColumn(i);
            columna.setMinWidth(i == columnaTema ? 120 : anchos[i] - 6);
            columna.setPreferredWidth(anchos[i]);
        }

        JTableHeader cabecera = tabla.getTableHeader();
        cabecera.setPreferredSize(new Dimension(0, 38));
        cabecera.setBackground(UI.MARINO);
        JLabel etiqueta = UI.texto("", 13, Font.BOLD, Color.WHITE);
        etiqueta.setOpaque(true);
        etiqueta.setBackground(UI.MARINO);
        etiqueta.setBorder(MARGEN_CELDA);
        cabecera.setDefaultRenderer((t, valor, seleccion, foco, fila, columna) -> {
            etiqueta.setText(valor.toString());
            etiqueta.setHorizontalAlignment(alineacion(t.convertColumnIndexToModel(columna)));
            return etiqueta;
        });

        JScrollPane scroll = new JScrollPane(tabla);
        scroll.setBorder(BorderFactory.createEmptyBorder());
        scroll.getViewport().setBackground(Color.WHITE);
        return scroll;
    }

    private int alineacion(int columna) {
        return columna <= columnaTema ? SwingConstants.LEADING : SwingConstants.TRAILING;
    }

    private class Celda extends DefaultTableCellRenderer {
        @Override
        public Component getTableCellRendererComponent(JTable tabla, Object valor, boolean seleccion,
                                                       boolean foco, int fila, int columna) {
            super.getTableCellRendererComponent(tabla, valor, seleccion, foco, fila, columna);
            int columnaModelo = tabla.convertColumnIndexToModel(columna);
            boolean esPuntaje = columnaModelo == columnaPuntaje;
            if (!seleccion) {
                setBackground(fila % 2 == 0 ? Color.WHITE : UI.FONDO);
                setForeground(esPuntaje ? UI.AZUL : UI.TINTA);
            }
            setFont(esPuntaje ? NEGRITA : tabla.getFont());
            setBorder(foco ? FOCO_CELDA : MARGEN_CELDA);
            setHorizontalAlignment(alineacion(columnaModelo));
            setToolTipText(columnaModelo == columnaTema ? getText() : null);
            return this;
        }
    }
}
