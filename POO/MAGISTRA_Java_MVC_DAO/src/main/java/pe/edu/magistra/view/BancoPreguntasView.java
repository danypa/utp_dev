package pe.edu.magistra.view;

import pe.edu.magistra.controller.BancoPreguntasController;
import pe.edu.magistra.model.*;
import javax.swing.*;
import java.awt.*;
import java.util.List;
import java.util.HashMap;
import java.util.Map;

final class BancoPreguntasView extends JDialog {
    private final BancoPreguntasController banco;
    private List<Categoria> categorias;
    private List<Tema> temas;
    private final Map<Integer,String> nombresCategorias = new HashMap<>();
    private final Map<Integer,String> nombresTemas = new HashMap<>();
    private final JComboBox<AdminUI.Opcion> categoriaPregunta = new JComboBox<>(), temaPregunta = new JComboBox<>();
    private final JComboBox<AdminUI.Opcion> categoriaTema = new JComboBox<>();
    private final JComboBox<String> estado = AdminUI.estados();
    private final JTextField busqueda = new JTextField(18);
    private boolean cargando;

    private final TablaAdmin<Categoria> tablaCategorias = new TablaAdmin<>("Categorías",
            c -> new Object[]{c.getNombre(), c.getDescripcion(), AdminUI.estado(c.isEstado())},
            this::editarCategoria, this::estadoCategoria, "Categoría", "Descripción", "Estado");
    private final TablaAdmin<Tema> tablaTemas = new TablaAdmin<>("Temas",
            t -> new Object[]{t.getNombre(), nombresCategorias.get(t.getIdCategoria()), t.getDescripcion(), AdminUI.estado(t.isEstado())},
            this::editarTema, this::estadoTema, "Tema", "Categoría", "Descripción", "Estado");
    private final TablaAdmin<Pregunta> tablaPreguntas = new TablaAdmin<>("Preguntas",
            p -> new Object[]{p.getEnunciado(), nombresTemas.get(p.getIdTema()), p.getDificultad(), AdminUI.estado(p.isEstado())},
            this::editarPregunta, this::estadoPregunta, "Enunciado", "Tema", "Dificultad", "Estado");

    BancoPreguntasView(Window propietario, BancoPreguntasController banco) throws Exception {
        super(propietario, "MAGISTRA · Banco de preguntas");
        this.banco = banco;
        AdminUI.preparar(this, 1060, 625);
        JTabbedPane pestanas = new JTabbedPane();
        pestanas.setFont(UI.FONT);
        pestanas.addTab("Categorías", AdminUI.listado(
                AdminUI.filaConAcciones(
                        UI.texto("Categorías de práctica", 17, Font.BOLD, UI.TINTA),
                        AdminUI.barraDerecha(AdminUI.boton(this, "Nueva categoría", true,
                                () -> editarCategoria(null)))),
                tablaCategorias, null));
        pestanas.addTab("Temas", AdminUI.listado(
                AdminUI.filaConAcciones(
                        AdminUI.barra(AdminUI.etiqueta("Categoría", categoriaTema)),
                        AdminUI.barraDerecha(AdminUI.boton(this, "Nuevo tema", true,
                                () -> editarTema(null)))),
                tablaTemas, null));
        pestanas.addTab("Preguntas", preguntas());
        categoriaTema.addActionListener(e -> { if (!cargando) AdminUI.ejecutar(this, this::cargarTemas); });
        setContentPane(UI.marco("Banco de preguntas", "", pestanas));
        cargarCatalogo();
    }

    private JPanel preguntas() {
        categoriaPregunta.setPreferredSize(new Dimension(145, 30));
        temaPregunta.setPreferredSize(new Dimension(185, 30));
        estado.setPreferredSize(new Dimension(96, 30));
        JPanel filtros = AdminUI.filaConAcciones(
                AdminUI.barra(
                        AdminUI.etiqueta("Categoría", categoriaPregunta),
                        AdminUI.etiqueta("Tema", temaPregunta),
                        UI.campo("Enunciado", busqueda),
                        AdminUI.etiqueta("Estado", estado)),
                AdminUI.barraDerecha(
                        AdminUI.boton(this, "Buscar", false, this::cargarPreguntas),
                        AdminUI.boton(this, "Nueva pregunta", true, () -> editarPregunta(null))));
        categoriaPregunta.addActionListener(e -> {
            if (!cargando) AdminUI.ejecutar(this, () -> {
                cargando = true;
                try { llenarTemas(null); } finally { cargando = false; }
                cargarPreguntas();
            });
        });
        temaPregunta.addActionListener(e -> { if (!cargando) AdminUI.ejecutar(this, this::cargarPreguntas); });
        estado.addActionListener(e -> AdminUI.ejecutar(this, this::cargarPreguntas));
        busqueda.addActionListener(e -> AdminUI.ejecutar(this, this::cargarPreguntas));
        return AdminUI.listado(filtros, tablaPreguntas, null);
    }

    private void cargarCatalogo() throws Exception {
        categorias = banco.categorias();
        temas = banco.temas(null);
        nombresCategorias.clear();
        nombresTemas.clear();
        categorias.forEach(c -> nombresCategorias.put(c.getIdCategoria(), c.getNombre()));
        temas.forEach(t -> nombresTemas.put(t.getIdTema(), t.getNombre()));
        cargando = true;
        try {
            Integer temaPrevio = AdminUI.id(temaPregunta);
            for (JComboBox<AdminUI.Opcion> combo : List.of(categoriaTema, categoriaPregunta)) {
                Integer previo = AdminUI.id(combo);
                combo.setModel(AdminUI.categorias(categorias, "Todas", false).getModel());
                AdminUI.seleccionar(combo, previo);
            }
            llenarTemas(temaPrevio);
        } finally { cargando = false; }
        tablaCategorias.mostrar(categorias);
        cargarTemas();
        cargarPreguntas();
    }

    private void llenarTemas(Integer seleccionado) {
        temaPregunta.removeAllItems();
        temaPregunta.addItem(new AdminUI.Opcion(null, "Todos"));
        Integer categoria = AdminUI.id(categoriaPregunta);
        for (Tema tema : temas) {
            if (categoria == null || categoria == tema.getIdCategoria()) {
                temaPregunta.addItem(new AdminUI.Opcion(tema.getIdTema(), tema.getNombre()));
            }
        }
        AdminUI.seleccionar(temaPregunta, seleccionado);
    }

    private void cargarTemas() throws Exception {
        tablaTemas.mostrar(banco.temas(AdminUI.id(categoriaTema)));
    }

    private void cargarPreguntas() throws Exception {
        tablaPreguntas.mostrar(banco.buscar(AdminUI.id(categoriaPregunta), AdminUI.id(temaPregunta),
                busqueda.getText(), AdminUI.estado(estado)));
    }

    private void editarCategoria(Categoria categoria) throws Exception {
        FormularioAdmin form = new FormularioAdmin(this, categoria == null ? "Nueva categoría" : "Editar categoría", 570, 400);
        JTextField nombre = form.texto("Nombre", categoria == null ? "" : categoria.getNombre());
        JTextArea descripcion = form.area("Descripción", categoria == null ? "" : categoria.getDescripcion(), 3);
        if (categoria != null && !categoria.isEstado()) {
            form.agregarAccion("Activar categoría", () -> {
                if (!Aviso.confirmar(form, "Activar categoría", "¿Activar «" + categoria.getNombre() + "»?")) return false;
                banco.cambiarEstadoCategoria(categoria.getIdCategoria(), true);
                Aviso.exito(form, "Categoría reactivada", "La categoría «" + categoria.getNombre() + "» fue reactivada correctamente.");
                return true;
            });
        }
        if (form.mostrar("Guardar", () -> banco.guardarCategoria(categoria == null ? 0 : categoria.getIdCategoria(),
                nombre.getText(), descripcion.getText()))) {
            if (!form.accionAlterna()) {
                Aviso.exito(this, categoria == null ? "Categoría creada" : "Categoría actualizada",
                        categoria == null ? "La categoría se registró correctamente." : "La categoría se actualizó correctamente.");
            }
            cargarCatalogo();
        }
    }

    private void editarTema(Tema tema) throws Exception {
        if (categorias.isEmpty()) throw new IllegalArgumentException("Crea una categoría para agregarle temas.");
        FormularioAdmin form = new FormularioAdmin(this, tema == null ? "Nuevo tema" : "Editar tema", 590, 475);
        JComboBox<AdminUI.Opcion> grupo = AdminUI.categorias(categorias, null, false);
        Integer preferida = tema == null ? AdminUI.id(categoriaTema) : Integer.valueOf(tema.getIdCategoria());
        AdminUI.seleccionar(grupo, preferida);
        form.agregar(AdminUI.etiqueta("Categoría", grupo));
        JTextField nombre = form.texto("Nombre", tema == null ? "" : tema.getNombre());
        JTextArea descripcion = form.area("Descripción", tema == null ? "" : tema.getDescripcion(), 3);
        if (tema != null && !tema.isEstado()) {
            form.agregarAccion("Activar tema", () -> {
                if (!Aviso.confirmar(form, "Activar tema", "¿Activar «" + tema.getNombre() + "»?")) return false;
                banco.cambiarEstadoTema(tema.getIdTema(), true);
                Aviso.exito(form, "Tema reactivado", "El tema «" + tema.getNombre() + "» fue reactivado correctamente.");
                return true;
            });
        }
        if (form.mostrar("Guardar", () -> banco.guardarTema(tema == null ? 0 : tema.getIdTema(),
                AdminUI.id(grupo), nombre.getText(), descripcion.getText()))) {
            if (!form.accionAlterna()) {
                Aviso.exito(this, tema == null ? "Tema creado" : "Tema actualizado",
                        tema == null ? "El tema se registró correctamente." : "El tema se actualizó correctamente.");
            }
            cargarCatalogo();
        }
    }

    private void editarPregunta(Pregunta pregunta) throws Exception {
        if (temas.isEmpty()) throw new IllegalArgumentException("Crea un tema antes de agregar preguntas.");
        if (pregunta != null) {
            pregunta = banco.verPregunta(pregunta.getIdPregunta());
        }
        boolean nuevo = pregunta == null;
        EditorPreguntaView editor = new EditorPreguntaView(this, banco, categorias, temas, pregunta,
                AdminUI.id(categoriaPregunta), AdminUI.id(temaPregunta));
        if (editor.abrir()) {
            if (!editor.accionAlterna()) {
                Aviso.exito(this, nuevo ? "Pregunta creada" : "Pregunta actualizada",
                        nuevo ? "La pregunta se registró correctamente." : "La pregunta se actualizó correctamente.");
            }
            cargarCatalogo();
        }
    }

    private boolean confirmarEstado(String nombre, boolean activo) {
        return Aviso.confirmar(this, activo ? "Eliminar" : "Reactivar",
                (activo ? "Eliminar" : "Reactivar") + " «" + nombre + "».");
    }

    private void estadoCategoria(Categoria categoria) throws Exception {
        if (confirmarEstado(categoria.getNombre(), categoria.isEstado())) {
            banco.cambiarEstadoCategoria(categoria.getIdCategoria(), !categoria.isEstado());
            String estadoNuevo = categoria.isEstado() ? "desactivada" : "reactivada";
            Aviso.exito(this, "Categoría " + estadoNuevo,
                    "La categoría «" + categoria.getNombre() + "» fue " + estadoNuevo + " correctamente.");
            cargarCatalogo();
        }
    }

    private void estadoTema(Tema tema) throws Exception {
        if (confirmarEstado(tema.getNombre(), tema.isEstado())) {
            banco.cambiarEstadoTema(tema.getIdTema(), !tema.isEstado());
            String estadoNuevo = tema.isEstado() ? "desactivado" : "reactivado";
            Aviso.exito(this, "Tema " + estadoNuevo,
                    "El tema «" + tema.getNombre() + "» fue " + estadoNuevo + " correctamente.");
            cargarCatalogo();
        }
    }

    private void estadoPregunta(Pregunta pregunta) throws Exception {
        if (confirmarEstado(pregunta.getEnunciado(), pregunta.isEstado())) {
            banco.cambiarEstadoPregunta(pregunta.getIdPregunta(), !pregunta.isEstado());
            String estadoNuevo = pregunta.isEstado() ? "desactivada" : "reactivada";
            Aviso.exito(this, "Pregunta " + estadoNuevo,
                    "La pregunta fue " + estadoNuevo + " correctamente.");
            cargarPreguntas();
        }
    }
}
