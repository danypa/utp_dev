package pe.edu.magistra.view;

import pe.edu.magistra.model.Categoria;
import java.awt.*;
import java.util.List;
import javax.swing.*;

final class AdminUI {
    @FunctionalInterface
    interface Accion { void ejecutar() throws Exception; }

    record Opcion(Integer id, String nombre) {
        @Override public String toString() { return nombre; }
    }

    private AdminUI() {}

    static void ejecutar(Component origen, Accion accion) {
        try {
            accion.ejecutar();
        } catch (IllegalArgumentException | IllegalStateException | SecurityException e) {
            Aviso.mostrar(origen, Aviso.Tipo.ATENCION, "Revisa la operación", e.getMessage());
        } catch (Exception e) {
            UI.error(origen, "No se pudo completar la operación", e);
        }
    }

    static JButton boton(Component origen, String titulo, boolean principal, Accion accion) {
        JButton boton = UI.boton(titulo, principal ? UI.Estilo.PRINCIPAL : UI.Estilo.SECUNDARIA);
        boton.addActionListener(e -> ejecutar(origen, accion));
        return boton;
    }

    static JPanel barra(Component... elementos) {
        JPanel barra = UI.panel(new FlowLayout(FlowLayout.LEADING, 8, 4));
        for (Component elemento : elementos) barra.add(elemento);
        return barra;
    }

    static JPanel barraDerecha(Component... elementos) {
        JPanel barra = UI.panel(new FlowLayout(FlowLayout.TRAILING, 8, 4));
        for (Component elemento : elementos) barra.add(elemento);
        return barra;
    }

    static JPanel filaConAcciones(JComponent contenido, JComponent acciones) {
        JPanel fila = UI.panel(new BorderLayout(12, 0));
        fila.add(contenido, BorderLayout.CENTER);
        fila.add(acciones, BorderLayout.EAST);
        return fila;
    }

    static JPanel listado(JComponent filtros, JComponent tabla, JComponent acciones) {
        JPanel cuerpo = UI.panel(new BorderLayout(0, 14));
        cuerpo.setBorder(UI.margen(16, 20, 16, 20));
        cuerpo.add(filtros, BorderLayout.NORTH);
        cuerpo.add(tabla, BorderLayout.CENTER);
        if (acciones != null) {
            cuerpo.add(acciones, BorderLayout.SOUTH);
        }
        return cuerpo;
    }

    static JPanel etiqueta(String nombre, JComponent control) {
        JLabel etiqueta = UI.texto(nombre, 13, Font.BOLD, UI.TINTA);
        etiqueta.setLabelFor(control);
        control.getAccessibleContext().setAccessibleName(nombre);
        control.setFont(UI.FONT);
        JPanel panel = UI.panel(new BorderLayout(0, 5));
        panel.add(etiqueta, BorderLayout.NORTH);
        panel.add(control);
        return panel;
    }

    static void preparar(JDialog vista, int ancho, int alto) {
        Rectangle pantalla = GraphicsEnvironment.getLocalGraphicsEnvironment().getMaximumWindowBounds();
        UI.prepararDialogo(vista, Math.min(ancho, pantalla.width), Math.min(alto, pantalla.height));
    }

    static JComboBox<String> estados() {
        return new JComboBox<>(new String[]{"Todos", "Activos", "Inactivos"});
    }

    static Boolean estado(JComboBox<String> combo) {
        return switch (combo.getSelectedIndex()) { case 1 -> true; case 2 -> false; default -> null; };
    }

    static String estado(boolean activo) { return activo ? "Activo" : "Inactivo"; }

    static JComboBox<Opcion> categorias(List<Categoria> categorias, String primera, boolean general) {
        JComboBox<Opcion> combo = new JComboBox<>();
        if (primera != null) combo.addItem(new Opcion(null, primera));
        if (general) combo.addItem(new Opcion(0, "General"));
        for (Categoria categoria : categorias) {
            combo.addItem(new Opcion(categoria.getIdCategoria(), categoria.getNombre()
                    + (categoria.isEstado() ? "" : " (inactiva)")));
        }
        return combo;
    }

    static Integer id(JComboBox<Opcion> combo) {
        Opcion opcion = (Opcion) combo.getSelectedItem();
        return opcion == null ? null : opcion.id();
    }

    static void seleccionar(JComboBox<Opcion> combo, Integer id) {
        for (int i = 0; i < combo.getItemCount(); i++) {
            if (java.util.Objects.equals(combo.getItemAt(i).id(), id)) {
                combo.setSelectedIndex(i);
                return;
            }
        }
    }
}
