package pe.edu.magistra.dao.impl;

import pe.edu.magistra.dao.CategoriaDAO;
import pe.edu.magistra.model.Categoria;
import pe.edu.magistra.util.Jdbc;
import java.sql.*;
import java.util.*;

public class CategoriaDAOImpl implements CategoriaDAO {
    private static final String SELECT = "SELECT id_categoria,nombre,descripcion,estado FROM categorias";
    private final Jdbc jdbc;

    public CategoriaDAOImpl() { this(new Jdbc()); }
    public CategoriaDAOImpl(Jdbc jdbc) { this.jdbc = jdbc; }

    private static Categoria mapear(ResultSet fila) throws SQLException {
        return new Categoria(fila.getInt("id_categoria"), fila.getString("nombre"),
                fila.getString("descripcion"), fila.getBoolean("estado"));
    }

    @Override
    public List<Categoria> listar() throws SQLException {
        return jdbc.listar(SELECT + " WHERE estado=1 ORDER BY nombre", CategoriaDAOImpl::mapear);
    }

    @Override
    public List<Categoria> listarAdministracion() throws SQLException {
        return jdbc.listar(SELECT + " ORDER BY nombre", CategoriaDAOImpl::mapear);
    }

    @Override
    public Optional<Categoria> buscarPorId(long id) throws SQLException {
        return jdbc.uno(SELECT + " WHERE id_categoria=?", CategoriaDAOImpl::mapear, id);
    }

    @Override
    public boolean insertar(Categoria categoria) throws SQLException {
        return jdbc.ejecutar("INSERT INTO categorias(nombre,descripcion) VALUES(?,?)",
                categoria.getNombre(), categoria.getDescripcion());
    }

    @Override
    public boolean actualizar(Categoria categoria) throws SQLException {
        return jdbc.ejecutar("UPDATE categorias SET nombre=?,descripcion=? WHERE id_categoria=?",
                categoria.getNombre(), categoria.getDescripcion(), categoria.getIdCategoria());
    }

    @Override
    public boolean cambiarEstado(long id, boolean activo) throws SQLException {
        return jdbc.ejecutar("UPDATE categorias SET estado=? WHERE id_categoria=?", activo, id);
    }

    @Override
    public boolean eliminar(long id) throws SQLException { return cambiarEstado(id, false); }
}
