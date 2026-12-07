package pe.edu.magistra.dao.impl;

import pe.edu.magistra.dao.RecursoDAO;
import pe.edu.magistra.model.Recurso;
import pe.edu.magistra.util.Jdbc;
import java.sql.*;
import java.util.*;

public class RecursoDAOImpl implements RecursoDAO {
    private static final String SELECT = "SELECT id_recurso,id_categoria,titulo,descripcion,tipo,url,estado FROM recursos";
    private final Jdbc jdbc;
    public RecursoDAOImpl() { this(new Jdbc()); }
    public RecursoDAOImpl(Jdbc jdbc) { this.jdbc = jdbc; }

    private static Recurso mapear(ResultSet fila) throws SQLException {
        return new Recurso(fila.getInt("id_recurso"), fila.getObject("id_categoria", Integer.class),
                fila.getString("titulo"), fila.getString("descripcion"), fila.getString("tipo"),
                fila.getString("url"), fila.getBoolean("estado"));
    }

    public List<Recurso> listarActivos() throws SQLException {
        return jdbc.listar(SELECT + " WHERE estado=1 ORDER BY titulo", RecursoDAOImpl::mapear);
    }

    // El filtro 0 corresponde a General. Una categoría nula en el filtro incluye todas.
    public List<Recurso> buscar(String texto, Integer categoria, String tipo, Boolean activo) throws SQLException {
        String sql = SELECT + " WHERE CONCAT_WS(' ',titulo,descripcion) LIKE ? ESCAPE '!' "
                + "AND (? IS NULL OR COALESCE(id_categoria,0)=?) AND (? IS NULL OR tipo=?) "
                + "AND (? IS NULL OR estado=?) ORDER BY titulo,id_recurso";
        return jdbc.listar(sql, RecursoDAOImpl::mapear, Jdbc.contiene(texto), categoria, categoria, tipo, tipo, activo, activo);
    }

    public Optional<Recurso> buscarPorId(int id) throws SQLException {
        return jdbc.uno(SELECT + " WHERE id_recurso=?", RecursoDAOImpl::mapear, id);
    }

    public boolean insertar(Recurso recurso) throws SQLException {
        return jdbc.ejecutar("INSERT INTO recursos(id_categoria,titulo,descripcion,tipo,url) VALUES(?,?,?,?,?)",
                recurso.getIdCategoria(), recurso.getTitulo(), recurso.getDescripcion(), recurso.getTipo(), recurso.getUrl());
    }

    public boolean actualizar(Recurso recurso) throws SQLException {
        return jdbc.ejecutar("UPDATE recursos SET id_categoria=?,titulo=?,descripcion=?,tipo=?,url=? WHERE id_recurso=?",
                recurso.getIdCategoria(), recurso.getTitulo(), recurso.getDescripcion(), recurso.getTipo(), recurso.getUrl(), recurso.getIdRecurso());
    }

    public boolean cambiarEstado(int id, boolean activo) throws SQLException {
        return jdbc.ejecutar("UPDATE recursos SET estado=? WHERE id_recurso=?", activo, id);
    }
}
