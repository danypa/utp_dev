package pe.edu.magistra.controller;

import pe.edu.magistra.dao.CategoriaDAO;
import pe.edu.magistra.dao.RecursoDAO;
import pe.edu.magistra.model.Categoria;
import pe.edu.magistra.model.Recurso;
import java.net.URI;
import java.net.URISyntaxException;
import java.util.List;

public final class AdminRecursosController {
    public static final List<String> TIPOS = List.of("ENLACE", "PDF", "GUIA", "VIDEO", "OTRO");
    private final AuthController auth;
    private final RecursoDAO recursos;
    private final CategoriaDAO categorias;

    public AdminRecursosController(AuthController auth, RecursoDAO recursos, CategoriaDAO categorias) {
        this.auth = auth;
        this.recursos = recursos;
        this.categorias = categorias;
    }

    public List<Categoria> categorias() throws Exception {
        auth.exigirAdministradorActivo();
        return categorias.listarAdministracion();
    }

    public List<Recurso> buscar(String texto, Integer categoria, String tipo, Boolean activo) throws Exception {
        auth.exigirAdministradorActivo();
        return recursos.buscar(texto, categoria, tipo, activo);
    }

    public Recurso ver(int id) throws Exception {
        auth.exigirAdministradorActivo();
        return recursos.buscarPorId(id).orElseThrow(() -> new IllegalArgumentException("El recurso ya no existe."));
    }

    public void guardar(int id, Integer categoria, String titulo, String descripcion, String tipo, String url) throws Exception {
        auth.exigirAdministradorActivo();
        if (categoria != null && categorias.buscarPorId(categoria).isEmpty()) throw new IllegalArgumentException("La categoría ya no existe.");
        if (!TIPOS.contains(tipo)) throw new IllegalArgumentException("Selecciona un tipo de recurso.");
        String enlace = Validacion.texto(url, "URL", 500, true);
        try {
            URI uri = new URI(enlace);
            if (uri.getHost() == null || !("https".equalsIgnoreCase(uri.getScheme()) || "http".equalsIgnoreCase(uri.getScheme()))) {
                throw new IllegalArgumentException("Ingresa una URL completa que comience con https:// o http://.");
            }
        } catch (URISyntaxException e) {
            throw new IllegalArgumentException("Revisa la URL del recurso.", e);
        }
        Recurso recurso = new Recurso(id, categoria, Validacion.texto(titulo, "Título", 180, true),
                Validacion.texto(descripcion, "Descripción", 500, false), tipo, enlace, true);
        Validacion.guardado(id == 0 ? recursos.insertar(recurso) : recursos.actualizar(recurso));
    }

    public void cambiarEstado(int id, boolean activo) throws Exception {
        auth.exigirAdministradorActivo();
        Validacion.guardado(recursos.cambiarEstado(id, activo));
    }
}
