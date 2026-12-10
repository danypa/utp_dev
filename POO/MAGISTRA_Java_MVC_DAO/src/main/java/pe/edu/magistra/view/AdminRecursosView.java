package pe.edu.magistra.view;

import pe.edu.magistra.controller.AdminRecursosController;
import pe.edu.magistra.model.Categoria;
import pe.edu.magistra.model.Recurso;
import java.awt.Window;
import java.util.*;
import javax.swing.*;

final class AdminRecursosView extends JDialog {
    private final AdminRecursosController controlador;
    private final JTextField texto = new JTextField(17);
    private final JComboBox<AdminUI.Opcion> categoria;
    private final JComboBox<String> tipo = new JComboBox<>();
    private final JComboBox<String> estado = AdminUI.estados();
    private final Map<Integer, String> nombres = new HashMap<>();
    private final TablaAdmin<Recurso> tabla = new TablaAdmin<>("Recursos", r -> new Object[]{
            r.getTitulo(), r.getTipo(), nombres.getOrDefault(r.getIdCategoria(), "General"), AdminUI.estado(r.isEstado())
    }, this::editar, this::cambiarEstado, "Título", "Tipo", "Categoría", "Estado");

    AdminRecursosView(Window propietario, AdminRecursosController controlador) throws Exception {
        super(propietario, "MAGISTRA · Gestión de recursos");
        this.controlador = controlador;
        AdminUI.preparar(this, 1010, 545);
        List<Categoria> categorias = controlador.categorias();
        for (Categoria c : categorias) nombres.put(c.getIdCategoria(), c.getNombre());
        categoria = AdminUI.categorias(categorias, "Todas", true);
        tipo.addItem("Todos");
        AdminRecursosController.TIPOS.forEach(tipo::addItem);
        JPanel filtros = AdminUI.filaConAcciones(
                AdminUI.barra(UI.campo("Título o descripción", texto), AdminUI.etiqueta("Tipo", tipo),
                        AdminUI.etiqueta("Categoría", categoria), AdminUI.etiqueta("Estado", estado)),
                AdminUI.barraDerecha(
                        AdminUI.boton(this, "Nuevo recurso", true, () -> editar(null)),
                        AdminUI.boton(this, "Buscar", false, this::cargar)));
        setContentPane(UI.marco("Gestión de recursos", "", AdminUI.listado(filtros, tabla, null)));
        for (JComboBox<?> filtro : List.of(tipo, categoria, estado)) filtro.addActionListener(e -> AdminUI.ejecutar(this, this::cargar));
        texto.addActionListener(e -> AdminUI.ejecutar(this, this::cargar));
        cargar();
    }

    private void cargar() throws Exception {
        String tipoElegido = tipo.getSelectedIndex() == 0 ? null : (String) tipo.getSelectedItem();
        tabla.mostrar(controlador.buscar(texto.getText(), AdminUI.id(categoria), tipoElegido, AdminUI.estado(estado)));
    }

    private void editar(Recurso recurso) throws Exception {
        FormularioAdmin form = new FormularioAdmin(this, recurso == null ? "Nuevo recurso" : "Editar recurso", 620, 595);
        JTextField titulo = form.texto("Título", recurso == null ? "" : recurso.getTitulo());
        JTextArea descripcion = form.area("Descripción (opcional)", recurso == null ? "" : recurso.getDescripcion(), 2);
        JComboBox<String> tipos = new JComboBox<>(AdminRecursosController.TIPOS.toArray(String[]::new));
        JComboBox<AdminUI.Opcion> categorias = AdminUI.categorias(controlador.categorias(), null, true);
        if (recurso != null) {
            tipos.setSelectedItem(recurso.getTipo());
            AdminUI.seleccionar(categorias, recurso.getIdCategoria() == null ? 0 : recurso.getIdCategoria());
        }
        form.agregar(AdminUI.etiqueta("Tipo", tipos));
        form.agregar(AdminUI.etiqueta("Categoría", categorias));
        JTextField url = form.texto("URL", recurso == null ? "" : recurso.getUrl());
        if (recurso != null && !recurso.isEstado()) {
            form.agregarAccion("Activar recurso", () -> {
                if (!Aviso.confirmar(form, "Activar recurso", "¿Activar «" + recurso.getTitulo() + "»?")) return false;
                controlador.cambiarEstado(recurso.getIdRecurso(), true);
                Aviso.exito(form, "Recurso reactivado", "El recurso «" + recurso.getTitulo() + "» fue reactivado correctamente.");
                return true;
            });
        }
        if (form.mostrar("Guardar", () -> {
            Integer idCategoria = AdminUI.id(categorias);
            controlador.guardar(recurso == null ? 0 : recurso.getIdRecurso(), idCategoria == 0 ? null : idCategoria,
                    titulo.getText(), descripcion.getText(), (String) tipos.getSelectedItem(), url.getText());
        })) {
            if (!form.accionAlterna()) {
                Aviso.exito(this, recurso == null ? "Recurso creado" : "Recurso actualizado",
                        recurso == null ? "El recurso se registró correctamente." : "El recurso se actualizó correctamente.");
            }
            cargar();
        }
    }

    private void cambiarEstado(Recurso recurso) throws Exception {
        String accion = recurso.isEstado() ? "Eliminar" : "Reactivar";
        if (Aviso.confirmar(this, accion + " recurso", accion + " «" + recurso.getTitulo() + "».")) {
            controlador.cambiarEstado(recurso.getIdRecurso(), !recurso.isEstado());
            String estadoNuevo = recurso.isEstado() ? "desactivado" : "reactivado";
            Aviso.exito(this, "Recurso " + estadoNuevo,
                    "El recurso «" + recurso.getTitulo() + "» fue " + estadoNuevo + " correctamente.");
            cargar();
        }
    }
}
