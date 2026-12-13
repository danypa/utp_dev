package pe.edu.magistra.dao.impl;

import pe.edu.magistra.dao.UsuarioDAO;
import pe.edu.magistra.model.*;
import pe.edu.magistra.util.Jdbc;
import pe.edu.magistra.util.Session;
import java.sql.*;
import java.time.LocalDateTime;
import java.util.List;
import java.util.Optional;

public class UsuarioDAOImpl implements UsuarioDAO {
    private static final String PERFIL = "id_usuario,nombres,apellidos,correo,nombre_usuario,rol,"
            + "clave_inicial,especialidad,region,fecha_registro,estado";
    private final Jdbc jdbc;

    public UsuarioDAOImpl() { this(new Jdbc()); }
    public UsuarioDAOImpl(Jdbc jdbc) { this.jdbc = jdbc; }

    private static Usuario perfil(ResultSet fila) throws SQLException {
        int id = fila.getInt("id_usuario");
        String nombres = fila.getString("nombres");
        String apellidos = fila.getString("apellidos");
        String correo = fila.getString("correo");
        LocalDateTime fecha = fila.getTimestamp("fecha_registro").toLocalDateTime();
        boolean activo = fila.getBoolean("estado");
        Usuario usuario;
        if (RolUsuario.valueOf(fila.getString("rol")) == RolUsuario.ADMIN) {
            usuario = new Administrador(id, nombres, apellidos, correo, null, fecha, activo);
        } else {
            usuario = new Postulante(id, nombres, apellidos, correo, null, fila.getString("especialidad"),
                    fila.getString("region"), fecha, activo);
        }
        usuario.setNombreUsuario(fila.getString("nombre_usuario"));
        usuario.setClaveInicial(fila.getBoolean("clave_inicial"));
        return usuario;
    }

    public Optional<Usuario> buscarActivoPorIdentificador(String identificador) throws SQLException {
        String sql = "SELECT " + PERFIL + ",password_hash FROM usuarios WHERE estado=1 AND (correo=? OR nombre_usuario=?)";
        return jdbc.uno(sql, fila -> {
            Usuario usuario = perfil(fila);
            usuario.setPasswordHash(fila.getString("password_hash"));
            return usuario;
        }, identificador, identificador);
    }

    public boolean administradorActivo(int id) throws SQLException {
        return jdbc.uno("SELECT 1 FROM usuarios WHERE id_usuario=? AND estado=1 AND rol='ADMIN'",
                fila -> true, id).isPresent();
    }

    public boolean existeCorreo(String correo, int excluirId) throws SQLException {
        return jdbc.uno("SELECT 1 FROM usuarios WHERE (correo=? OR nombre_usuario=?) AND id_usuario<>?",
                fila -> true, correo, correo, excluirId).isPresent();
    }

    public Optional<Usuario> buscarPorId(long id) throws SQLException {
        return jdbc.uno("SELECT " + PERFIL + " FROM usuarios WHERE id_usuario=?", UsuarioDAOImpl::perfil, id);
    }

    public List<Usuario> listar() throws SQLException {
        return buscar("", null);
    }

    public List<Usuario> buscar(String texto, Boolean activo) throws SQLException {
        return buscar(texto, activo, null);
    }

    @Override
    public List<Usuario> buscarPostulantes(String texto) throws SQLException {
        return buscar(texto, null, RolUsuario.POSTULANTE);
    }

    private List<Usuario> buscar(String texto, Boolean activo, RolUsuario rol) throws SQLException {
        String sql = "SELECT " + PERFIL + " FROM usuarios WHERE (? IS NULL OR estado=?) AND (? IS NULL OR rol=?) "
                + "AND CONCAT_WS(' ',nombres,apellidos,nombre_usuario,correo) LIKE ? ESCAPE '!' "
                + "ORDER BY apellidos,nombres,id_usuario";
        String filtroRol = rol == null ? null : rol.name();
        return jdbc.listar(sql, UsuarioDAOImpl::perfil, activo, activo, filtroRol, filtroRol, Jdbc.contiene(texto));
    }

    public boolean insertar(Usuario usuario) throws SQLException {
        if (!(usuario instanceof Postulante postulante)) {
            throw new IllegalArgumentException("El alta de usuarios crea cuentas de postulante.");
        }
        return jdbc.ejecutar("INSERT INTO usuarios(nombres,apellidos,correo,password_hash,especialidad,region) VALUES(?,?,?,?,?,?)",
                usuario.getNombres(), usuario.getApellidos(), usuario.getCorreo(), usuario.getPasswordHash(),
                postulante.getEspecialidad(), postulante.getRegion());
    }

    public boolean actualizar(Usuario usuario) throws SQLException {
        Postulante postulante = usuario instanceof Postulante p ? p : null;
        return jdbc.ejecutar("UPDATE usuarios SET nombres=?,apellidos=?,correo=?,especialidad=?,region=? WHERE id_usuario=?",
                usuario.getNombres(), usuario.getApellidos(), usuario.getCorreo(),
                postulante == null ? null : postulante.getEspecialidad(),
                postulante == null ? null : postulante.getRegion(), usuario.getIdUsuario());
    }

    public boolean actualizarConClave(Usuario usuario, String hashNuevo) throws SQLException {
        if (hashNuevo == null || hashNuevo.isEmpty()) {
            throw new IllegalArgumentException("La nueva contraseña es obligatoria para actualizarla.");
        }
        Postulante postulante = usuario instanceof Postulante p ? p : null;
        return jdbc.ejecutar("UPDATE usuarios SET nombres=?,apellidos=?,correo=?,especialidad=?,region=?,"
                        + "password_hash=?,clave_inicial=0 WHERE id_usuario=?",
                usuario.getNombres(), usuario.getApellidos(), usuario.getCorreo(),
                postulante == null ? null : postulante.getEspecialidad(),
                postulante == null ? null : postulante.getRegion(), hashNuevo, usuario.getIdUsuario());
    }

    public boolean cambiarClave(int id, String hashAnterior, String hashNuevo) throws SQLException {
        return jdbc.ejecutar("UPDATE usuarios SET password_hash=?,clave_inicial=0 WHERE id_usuario=? "
                + "AND estado=1 AND BINARY password_hash=BINARY ?",
                hashNuevo, id, hashAnterior);
    }

    public boolean cambiarEstado(int administrador, int id, boolean activo) throws SQLException {
        return jdbc.transaccion(conexion -> {
            List<Integer> activos = Jdbc.listar(conexion, "SELECT id_usuario FROM usuarios WHERE rol='ADMIN' "
                    + "AND estado=1 ORDER BY id_usuario FOR UPDATE", fila -> fila.getInt(1));
            if (!activos.contains(administrador)) {
                throw new SecurityException("Se requiere una cuenta administrativa activa.");
            }
            if (!activo && (administrador == id || (activos.size() == 1 && activos.contains(id)))) {
                throw new IllegalArgumentException("Debes conservar activa tu cuenta de administrador.");
            }
            return Jdbc.ejecutar(conexion, "UPDATE usuarios SET estado=? WHERE id_usuario=?", activo, id) == 1;
        });
    }

    public boolean eliminar(long id) throws SQLException {
        if (!Session.activa()) throw new SecurityException("Inicia sesión como administrador.");
        return cambiarEstado(Session.get().getIdUsuario(), Math.toIntExact(id), false);
    }
}
