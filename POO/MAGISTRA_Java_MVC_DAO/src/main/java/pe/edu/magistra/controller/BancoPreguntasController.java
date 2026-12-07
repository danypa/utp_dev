package pe.edu.magistra.controller;

import pe.edu.magistra.dao.*;
import pe.edu.magistra.model.*;
import java.sql.SQLException;
import java.util.*;

public final class BancoPreguntasController {
    public static final List<String> DIFICULTADES = List.of("BASICA", "INTERMEDIA", "AVANZADA");
    private final AuthController auth;
    private final CategoriaDAO categorias;
    private final TemaDAO temas;
    private final PreguntaDAO preguntas;

    public BancoPreguntasController(AuthController auth, CategoriaDAO categorias, TemaDAO temas, PreguntaDAO preguntas) {
        this.auth = auth;
        this.categorias = categorias;
        this.temas = temas;
        this.preguntas = preguntas;
    }

    public List<Categoria> categorias() throws Exception {
        auth.exigirAdministradorActivo();
        return categorias.listarAdministracion();
    }

    public List<Tema> temas(Integer idCategoria) throws Exception {
        auth.exigirAdministradorActivo();
        return temas.listarAdministracion(idCategoria);
    }

    public void guardarCategoria(int id, String nombre, String descripcion) throws Exception {
        auth.exigirAdministradorActivo();
        Categoria categoria = new Categoria(id, Validacion.texto(nombre, "Nombre", 80, true),
                Validacion.texto(descripcion, "Descripción", 255, false), true);
        try {
            Validacion.guardado(id == 0 ? categorias.insertar(categoria) : categorias.actualizar(categoria));
        } catch (SQLException e) {
            Validacion.duplicado(e, "Ya existe una categoría con ese nombre.");
        }
    }

    public void guardarTema(int id, int idCategoria, String nombre, String descripcion) throws Exception {
        auth.exigirAdministradorActivo();
        if (categorias.buscarPorId(idCategoria).isEmpty()) throw new IllegalArgumentException("Selecciona una categoría.");
        Tema tema = new Tema(id, idCategoria, Validacion.texto(nombre, "Nombre", 150, true),
                Validacion.texto(descripcion, "Descripción", 500, false), true);
        try {
            Validacion.guardado(id == 0 ? temas.insertar(tema) : temas.actualizar(tema));
        } catch (SQLException e) {
            Validacion.duplicado(e, "Ya existe un tema con ese nombre en la categoría.");
        }
    }

    public void cambiarEstadoCategoria(int id, boolean activo) throws Exception {
        auth.exigirAdministradorActivo();
        Validacion.guardado(categorias.cambiarEstado(id, activo));
    }

    public void cambiarEstadoTema(int id, boolean activo) throws Exception {
        auth.exigirAdministradorActivo();
        Validacion.guardado(temas.cambiarEstado(id, activo));
    }

    public List<Pregunta> buscar(Integer categoria, Integer tema, String texto, Boolean activo) throws Exception {
        auth.exigirAdministradorActivo();
        return preguntas.buscar(categoria, tema, texto, activo);
    }

    public Pregunta verPregunta(int id) throws Exception {
        auth.exigirAdministradorActivo();
        return preguntas.buscarPorId(id).orElseThrow(() -> new IllegalArgumentException("La pregunta ya no existe."));
    }

    public int guardarPregunta(int id, int idTema, String enunciado, String explicacion,
                               String dificultad, List<Alternativa> opciones) throws Exception {
        auth.exigirAdministradorActivo();
        if (temas.buscarPorId(idTema).isEmpty()) throw new IllegalArgumentException("Selecciona un tema.");
        if (!DIFICULTADES.contains(dificultad)) throw new IllegalArgumentException("Selecciona una dificultad válida.");
        Pregunta pregunta = new PreguntaOpcionMultiple(id, idTema, Validacion.texto(enunciado, "Enunciado", 65535, true),
                Validacion.texto(explicacion, "Explicación", 65535, false), dificultad, true);
        pregunta.setAlternativas(validarAlternativas(opciones));
        return preguntas.guardar(pregunta);
    }

    private List<Alternativa> validarAlternativas(List<Alternativa> opciones) {
        if (opciones == null || opciones.size() < 2) throw new IllegalArgumentException("Ingresa al menos dos alternativas.");
        Set<Integer> posiciones = new HashSet<>();
        List<Alternativa> validadas = new ArrayList<>();
        int correctas = 0;
        for (Alternativa opcion : opciones) {
            int orden = opcion.getOrden();
            if (orden < 1 || orden > 127 || !posiciones.add(orden)) throw new IllegalArgumentException("Revisa el orden de las alternativas.");
            String texto = Validacion.texto(opcion.getTexto(), "Texto de alternativa", 600, true);
            validadas.add(new Alternativa(0, 0, texto, opcion.isCorrecta(), orden));
            if (opcion.isCorrecta()) correctas++;
        }
        if (correctas != 1) throw new IllegalArgumentException("Marca exactamente una respuesta correcta.");
        return validadas;
    }

    public void cambiarEstadoPregunta(int id, boolean activo) throws Exception {
        auth.exigirAdministradorActivo();
        if (activo) {
            Pregunta pregunta = preguntas.buscarPorId(id).orElseThrow(() -> new IllegalArgumentException("La pregunta ya no existe."));
            validarAlternativas(pregunta.getAlternativas());
        }
        Validacion.guardado(preguntas.cambiarEstado(id, activo));
    }
}
