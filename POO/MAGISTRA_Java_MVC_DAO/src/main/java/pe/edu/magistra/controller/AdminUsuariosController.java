package pe.edu.magistra.controller;

import pe.edu.magistra.dao.UsuarioDAO;
import pe.edu.magistra.model.Usuario;
import pe.edu.magistra.util.PasswordUtils;
import java.sql.SQLException;
import java.util.List;

public final class AdminUsuariosController {
    private final AuthController auth;
    private final UsuarioDAO usuarios;

    public AdminUsuariosController(AuthController auth, UsuarioDAO usuarios) {
        this.auth = auth;
        this.usuarios = usuarios;
    }

    public List<Usuario> buscar(String texto, Boolean activo) throws Exception {
        auth.exigirAdministradorActivo();
        return usuarios.buscar(texto, activo);
    }

    public void crear(String nombres, String apellidos, String correo, String clave,
                      String especialidad, String region) throws Exception {
        auth.exigirAdministradorActivo();
        auth.registrar(nombres, apellidos, correo, clave, especialidad, region);
    }

    public void editar(int id, String nombres, String apellidos, String correo,
                       String especialidad, String region) throws Exception {
        editar(id, nombres, apellidos, correo, especialidad, region, null, null);
    }

    public void editar(int id, String nombres, String apellidos, String correo,
                       String especialidad, String region,
                       String nuevaClave, String confirmacionClave) throws Exception {
        auth.exigirAdministradorActivo();
        String hashNuevo = hashOpcional(nuevaClave, confirmacionClave);
        Usuario usuario = usuarios.buscarPorId(id).orElseThrow(() -> new IllegalArgumentException("La cuenta ya no existe."));
        auth.prepararPerfil(usuario, nombres, apellidos, correo, especialidad, region);
        try {
            boolean actualizado = hashNuevo == null
                    ? usuarios.actualizar(usuario)
                    : usuarios.actualizarConClave(usuario, hashNuevo);
            Validacion.guardado(actualizado);
        } catch (SQLException e) {
            Validacion.duplicado(e, "El correo ya está registrado.");
        }
    }

    private static String hashOpcional(String nuevaClave, String confirmacionClave) {
        String nueva = nuevaClave == null ? "" : nuevaClave;
        String confirmacion = confirmacionClave == null ? "" : confirmacionClave;
        if (nueva.isEmpty() && confirmacion.isEmpty()) return null;
        if (nueva.isEmpty() || confirmacion.isEmpty()) {
            throw new IllegalArgumentException("Completa la nueva contraseña y su confirmación.");
        }
        AuthController.validarClaveNueva(nueva);
        if (!nueva.equals(confirmacion)) {
            throw new IllegalArgumentException("Las contraseñas nuevas deben coincidir.");
        }
        return PasswordUtils.hash(nueva);
    }

    public void cambiarEstado(int id, boolean activo) throws Exception {
        int administrador = auth.exigirAdministradorActivo();
        Validacion.guardado(usuarios.cambiarEstado(administrador, id, activo));
    }
}
