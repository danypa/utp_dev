package pe.edu.magistra.dao.impl;

import pe.edu.magistra.dao.TemaDAO;
import pe.edu.magistra.model.Tema;
import pe.edu.magistra.util.Jdbc;
import java.sql.*;
import java.util.*;

public class TemaDAOImpl implements TemaDAO {
    private static final String SELECT = "SELECT t.id_tema,t.id_categoria,t.nombre,t.descripcion,t.estado FROM temas t";
    private static final String ACTIVOS = SELECT + " JOIN categorias c ON c.id_categoria=t.id_categoria WHERE t.estado=1 AND c.estado=1";
    private final Jdbc jdbc;

    public TemaDAOImpl() { this(new Jdbc()); }
    public TemaDAOImpl(Jdbc jdbc) { this.jdbc = jdbc; }

    private static Tema mapear(ResultSet fila) throws SQLException {
        return new Tema(fila.getInt("id_tema"), fila.getInt("id_categoria"), fila.getString("nombre"),
                fila.getString("descripcion"), fila.getBoolean("estado"));
    }

    public List<Tema> listarPorCategoria(int idCategoria) throws SQLException {
        return jdbc.listar(ACTIVOS + " AND t.id_categoria=? ORDER BY t.nombre", TemaDAOImpl::mapear, idCategoria);
    }

    public List<Tema> listar() throws SQLException {
        return jdbc.listar(ACTIVOS + " ORDER BY t.nombre", TemaDAOImpl::mapear);
    }

    public List<Tema> listarAdministracion(Integer idCategoria) throws SQLException {
        return jdbc.listar(SELECT + " WHERE (? IS NULL OR t.id_categoria=?) ORDER BY t.nombre,t.id_tema",
                TemaDAOImpl::mapear, idCategoria, idCategoria);
    }

    public Optional<Tema> buscarPorId(long id) throws SQLException {
        return jdbc.uno(SELECT + " WHERE t.id_tema=?", TemaDAOImpl::mapear, id);
    }

    public boolean insertar(Tema tema) throws SQLException {
        return jdbc.ejecutar("INSERT INTO temas(id_categoria,nombre,descripcion) VALUES(?,?,?)",
                tema.getIdCategoria(), tema.getNombre(), tema.getDescripcion());
    }

    public boolean actualizar(Tema tema) throws SQLException {
        return jdbc.ejecutar("UPDATE temas SET id_categoria=?,nombre=?,descripcion=? WHERE id_tema=?",
                tema.getIdCategoria(), tema.getNombre(), tema.getDescripcion(), tema.getIdTema());
    }

    public boolean cambiarEstado(long id, boolean activo) throws SQLException {
        return jdbc.ejecutar("UPDATE temas SET estado=? WHERE id_tema=?", activo, id);
    }

    public boolean eliminar(long id) throws SQLException { return cambiarEstado(id, false); }
}
