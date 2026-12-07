package pe.edu.magistra.dao.impl;

import pe.edu.magistra.dao.PreguntaDAO;
import pe.edu.magistra.model.*;
import pe.edu.magistra.util.Jdbc;
import java.sql.*;
import java.util.*;

public class PreguntaDAOImpl implements PreguntaDAO {
    private static final String SELECT = "SELECT p.id_pregunta,p.id_tema,p.enunciado,p.explicacion,p.dificultad,p.estado FROM preguntas p";
    private static final String CON_TEMA = SELECT + " JOIN temas t ON t.id_tema=p.id_tema";
    private final Jdbc jdbc;

    public PreguntaDAOImpl() { this(new Jdbc()); }
    public PreguntaDAOImpl(Jdbc jdbc) { this.jdbc = jdbc; }

    private static Pregunta mapear(ResultSet fila) throws SQLException {
        return new PreguntaOpcionMultiple(fila.getInt("id_pregunta"), fila.getInt("id_tema"),
                fila.getString("enunciado"), fila.getString("explicacion"), fila.getString("dificultad"), fila.getBoolean("estado"));
    }

    private static void cargarAlternativas(Connection conexion, Pregunta pregunta) throws SQLException {
        String sql = "SELECT id_alternativa,id_pregunta,texto,correcta,orden FROM alternativas WHERE id_pregunta=? ORDER BY orden";
        pregunta.setAlternativas(Jdbc.listar(conexion, sql, fila -> new Alternativa(fila.getInt("id_alternativa"),
                fila.getInt("id_pregunta"), fila.getString("texto"), fila.getBoolean("correcta"), fila.getInt("orden")),
                pregunta.getIdPregunta()));
    }

    public List<Pregunta> listarAleatoriasPorTema(int idTema, int cantidad) throws SQLException {
        String sql = CON_TEMA + " JOIN categorias c ON c.id_categoria=t.id_categoria WHERE p.id_tema=? "
                + "AND p.estado=1 AND p.id_reemplazo IS NULL AND t.estado=1 AND c.estado=1 ORDER BY RAND() LIMIT ?";
        try (Connection conexion = jdbc.abrir()) {
            List<Pregunta> preguntas = Jdbc.listar(conexion, sql, PreguntaDAOImpl::mapear, idTema, cantidad);
            for (Pregunta pregunta : preguntas) cargarAlternativas(conexion, pregunta);
            return preguntas;
        }
    }

    public List<Pregunta> buscar(Integer idCategoria, Integer idTema, String texto, Boolean activo) throws SQLException {
        String sql = CON_TEMA + " WHERE p.id_reemplazo IS NULL AND (? IS NULL OR t.id_categoria=?) "
                + "AND (? IS NULL OR p.id_tema=?) AND (? IS NULL OR p.estado=?) "
                + "AND p.enunciado LIKE ? ESCAPE '!' ORDER BY p.id_pregunta DESC";
        return jdbc.listar(sql, PreguntaDAOImpl::mapear, idCategoria, idCategoria, idTema, idTema, activo, activo, Jdbc.contiene(texto));
    }

    public Optional<Pregunta> buscarPorId(int id) throws SQLException {
        try (Connection conexion = jdbc.abrir()) {
            Optional<Pregunta> pregunta = Jdbc.listar(conexion, SELECT + " WHERE p.id_pregunta=?",
                    PreguntaDAOImpl::mapear, id).stream().findFirst();
            if (pregunta.isPresent()) cargarAlternativas(conexion, pregunta.get());
            return pregunta;
        }
    }

    public int guardar(Pregunta pregunta) throws SQLException {
        return jdbc.transaccion(conexion -> {
            int original = pregunta.getIdPregunta();
            boolean activo = true;
            if (original != 0) {
                // Una práctica abierta puede guardar respuestas que aún referencian esta versión.
                activo = Jdbc.listar(conexion, "SELECT estado FROM preguntas WHERE id_pregunta=? "
                                + "AND id_reemplazo IS NULL FOR UPDATE", fila -> fila.getBoolean(1), original)
                        .stream().findFirst().orElseThrow(() -> new IllegalStateException("La pregunta ya fue reemplazada. Actualiza el listado."));
            }
            int id = insertarPregunta(conexion, pregunta, activo);
            String sql = "INSERT INTO alternativas(id_pregunta,texto,correcta,orden) VALUES(?,?,?,?)";
            try (PreparedStatement sentencia = conexion.prepareStatement(sql)) {
                for (Alternativa alternativa : pregunta.getAlternativas()) {
                    Jdbc.enlazar(sentencia, id, alternativa.getTexto(), alternativa.isCorrecta(), alternativa.getOrden());
                    sentencia.addBatch();
                }
                sentencia.executeBatch();
            }
            if (original != 0) {
                Jdbc.ejecutar(conexion, "UPDATE preguntas SET estado=0,id_reemplazo=? WHERE id_pregunta=?", id, original);
            }
            return id;
        });
    }

    private int insertarPregunta(Connection conexion, Pregunta pregunta, boolean activo) throws SQLException {
        String sql = "INSERT INTO preguntas(id_tema,enunciado,explicacion,dificultad,estado) VALUES(?,?,?,?,?)";
        try (PreparedStatement sentencia = conexion.prepareStatement(sql, Statement.RETURN_GENERATED_KEYS)) {
            Jdbc.enlazar(sentencia, pregunta.getIdTema(), pregunta.getEnunciado(), pregunta.getExplicacion(), pregunta.getDificultad(), activo);
            sentencia.executeUpdate();
            try (ResultSet claves = sentencia.getGeneratedKeys()) {
                if (!claves.next()) throw new SQLException("No se obtuvo el identificador de la pregunta.");
                return claves.getInt(1);
            }
        }
    }

    public boolean cambiarEstado(int id, boolean activo) throws SQLException {
        return jdbc.ejecutar("UPDATE preguntas SET estado=? WHERE id_pregunta=? AND id_reemplazo IS NULL", activo, id);
    }
}
