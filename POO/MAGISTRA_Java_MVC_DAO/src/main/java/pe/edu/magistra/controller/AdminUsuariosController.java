package pe.edu.magistra.controller;

import pe.edu.magistra.dao.UsuarioDAO;
import pe.edu.magistra.model.Usuario;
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
        auth.exigirAdministradorActivo();
        Usuario usuario = usuarios.buscarPorId(id).orElseThrow(() -> new IllegalArgumentException("La cuenta ya no existe."));
        auth.prepararPerfil(usuario, nombres, apellidos, correo, especialidad, region);
        try {
            Validacion.guardado(usuarios.actualizar(usuario));
        } catch (SQLException e) {
            Validacion.duplicado(e, "El correo ya está registrado.");
        }
    }

    public void cambiarEstado(int id, boolean activo) throws Exception {
        int administrador = auth.exigirAdministradorActivo();
        Validacion.guardado(usuarios.cambiarEstado(administrador, id, activo));
    }
}
