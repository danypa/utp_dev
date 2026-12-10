package pe.edu.magistra.view;

import pe.edu.magistra.controller.BancoPreguntasController;
import pe.edu.magistra.model.*;
import java.awt.*;
import java.util.ArrayList;
import java.util.Collections;
import java.util.List;
import javax.swing.*;

final class EditorPreguntaView extends FormularioAdmin {
    private record Opcion(JTextField texto, JRadioButton correcta) {}
    private final BancoPreguntasController banco;
    private final int original;
    private final JComboBox<AdminUI.Opcion> categoria;
    private final JComboBox<Tema> tema = new JComboBox<>();
    private final JComboBox<String> dificultad = new JComboBox<>(BancoPreguntasController.DIFICULTADES.toArray(String[]::new));
    private final JTextArea enunciado, explicacion;
    private final List<Opcion> opciones = new ArrayList<>();
    private final ButtonGroup correcta = new ButtonGroup();
    private final JPanel alternativas = UI.panel(new GridBagLayout());

    EditorPreguntaView(Window propietario, BancoPreguntasController banco, List<Categoria> categorias, List<Tema> temas,
                       Pregunta pregunta, Integer categoriaPreferida, Integer temaPreferido) {
        super(propietario, pregunta == null ? "Nueva pregunta" : "Editar pregunta", 785, 730);
        this.banco = banco;
        original = pregunta == null ? 0 : pregunta.getIdPregunta();
        Integer temaSeleccionado = pregunta == null ? temaPreferido : Integer.valueOf(pregunta.getIdTema());
        if (temaSeleccionado != null) {
            for (Tema item : temas) if (item.getIdTema() == temaSeleccionado) categoriaPreferida = item.getIdCategoria();
        }
        categoria = AdminUI.categorias(categorias, null, false);
        AdminUI.seleccionar(categoria, categoriaPreferida);
        llenarTemas(temas, temaSeleccionado);
        categoria.addActionListener(e -> llenarTemas(temas, null));
        agregar(AdminUI.etiqueta("Categoría", categoria));
        agregar(AdminUI.etiqueta("Tema", tema));
        enunciado = area("Enunciado", pregunta == null ? "" : pregunta.getEnunciado(), 3);
        dificultad.setSelectedItem(pregunta == null ? "INTERMEDIA" : pregunta.getDificultad());
        agregar(AdminUI.etiqueta("Dificultad", dificultad));
        explicacion = area("Explicación", pregunta == null ? "" : pregunta.getExplicacion(), 2);
        agregar(UI.texto("Alternativas · marca la correcta", 15, Font.BOLD, UI.TINTA));
        agregar(alternativas);
        if (pregunta == null) {
            agregarOpcion("", false);
            agregarOpcion("", false);
        } else {
            for (Alternativa opcion : pregunta.getAlternativas()) agregarOpcion(opcion.getTexto(), opcion.isCorrecta());
        }
        dibujarOpciones();
        agregar(AdminUI.barra(AdminUI.boton(this, "Agregar alternativa", false, () -> {
            agregarOpcion("", false);
            dibujarOpciones();
            opciones.get(opciones.size() - 1).texto().requestFocusInWindow();
        })));
        if (pregunta != null && !pregunta.isEstado()) {
            agregarAccion("Activar pregunta", () -> {
                if (!Aviso.confirmar(this, "Activar pregunta", "¿Activar esta pregunta?")) return false;
                banco.cambiarEstadoPregunta(original, true);
                Aviso.exito(this, "Pregunta reactivada", "La pregunta fue reactivada correctamente.");
                return true;
            });
        }
    }

    private void llenarTemas(List<Tema> temas, Integer seleccionado) {
        tema.removeAllItems();
        Integer idCategoria = AdminUI.id(categoria);
        for (Tema item : temas) {
            if (idCategoria != null && item.getIdCategoria() == idCategoria) {
                tema.addItem(item);
                if (seleccionado != null && item.getIdTema() == seleccionado) tema.setSelectedItem(item);
            }
        }
    }

    private void agregarOpcion(String texto, boolean elegida) {
        JRadioButton radio = new JRadioButton();
        radio.setOpaque(false);
        correcta.add(radio);
        radio.setSelected(elegida);
        opciones.add(new Opcion(new JTextField(texto, 18), radio));
    }

    private void dibujarOpciones() {
        alternativas.removeAll();
        for (int i = 0; i < opciones.size(); i++) {
            Opcion opcion = opciones.get(i);
            String letra = UI.textoOpcion(i, "").trim();
            opcion.correcta().setText(letra);
            opcion.correcta().getAccessibleContext().setAccessibleName("Marcar correcta " + letra);
            opcion.texto().getAccessibleContext().setAccessibleName("Alternativa " + letra);
            opcion.texto().setFont(UI.FONT);
            JPanel fila = UI.panel(new BorderLayout(8, 0));
            fila.add(opcion.correcta(), BorderLayout.WEST);
            fila.add(opcion.texto());
            JButton subir = AdminUI.boton(this, "↑", false, () -> mover(opcion, -1));
            JButton bajar = AdminUI.boton(this, "↓", false, () -> mover(opcion, 1));
            subir.setToolTipText("Subir alternativa");
            bajar.setToolTipText("Bajar alternativa");
            subir.setEnabled(i > 0);
            bajar.setEnabled(i + 1 < opciones.size());
            fila.add(AdminUI.barra(subir, bajar, AdminUI.boton(this, "Quitar", false, () -> {
                correcta.remove(opcion.correcta());
                opciones.remove(opcion);
                dibujarOpciones();
            })), BorderLayout.EAST);
            UI.fila(alternativas, fila, 4);
        }
        alternativas.revalidate();
        alternativas.repaint();
    }

    private void mover(Opcion opcion, int direccion) {
        int indice = opciones.indexOf(opcion);
        Collections.swap(opciones, indice, indice + direccion);
        dibujarOpciones();
    }

    boolean abrir() {
        return mostrar("Guardar pregunta", () -> {
            Tema seleccionado = (Tema) tema.getSelectedItem();
            if (seleccionado == null) throw new IllegalArgumentException("Selecciona un tema para la pregunta.");
            List<Alternativa> valores = new ArrayList<>();
            for (Opcion opcion : opciones) {
                valores.add(new Alternativa(0, original, opcion.texto().getText(), opcion.correcta().isSelected(), valores.size() + 1));
            }
            banco.guardarPregunta(original, seleccionado.getIdTema(), enunciado.getText(), explicacion.getText(),
                    (String) dificultad.getSelectedItem(), valores);
        });
    }
}
