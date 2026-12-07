package pe.edu.magistra.controller;

import pe.edu.magistra.dao.UsuarioDAO;
import pe.edu.magistra.model.*;
import pe.edu.magistra.util.PasswordUtils;
import pe.edu.magistra.util.Session;
import java.sql.SQLException;
import java.time.LocalDateTime;
import java.util.Locale;

public class AuthController {
    private final UsuarioDAO usuarios;

    public AuthController(UsuarioDAO usuarios) { this.usuarios = usuarios; }

    public Usuario login(String identificador, String clave) throws Exception {
        Session.cerrar();
        Usuario usuario = usuarios.buscarActivoPorIdentificador(normalizar(identificador))
                .orElseThrow(AuthController::credencialesIncorrectas);
        if (!PasswordUtils.verify(clave, usuario.getPasswordHash())) throw credencialesIncorrectas();
        usuario.setPasswordHash(null);
        Session.iniciar(usuario);
        return usuario;
    }

    private static IllegalArgumentException credencialesIncorrectas() {
        return new IllegalArgumentException("Usuario, correo o contraseña incorrectos.");
    }

    private static String normalizar(String valor) {
        return valor == null ? "" : valor.strip().toLowerCase(Locale.ROOT);
    }

    public void registrar(String nombres, String apellidos, String correo, String clave,
                          String especialidad, String region) throws Exception {
        validarClaveNueva(clave);
        Postulante usuario = new Postulante();
        prepararPerfil(usuario, nombres, apellidos, correo, especialidad, region);
        usuario.setPasswordHash(PasswordUtils.hash(clave));
        usuario.setFechaRegistro(LocalDateTime.now());
        usuario.setEstado(true);
        try {
            Validacion.guardado(usuarios.insertar(usuario));
        } catch (SQLException e) {
            Validacion.duplicado(e, "El correo ya está registrado.");
        }
    }

    void prepararPerfil(Usuario usuario, String nombres, String apellidos, String correo,
                        String especialidad, String region) throws Exception {
        usuario.setNombres(Validacion.texto(nombres, "Nombres", 80, true));
        usuario.setApellidos(Validacion.texto(apellidos, "Apellidos", 100, true));
        String email = Validacion.texto(normalizar(correo), "Correo", 150, usuario instanceof Postulante);
        if (email.equals("admin")) throw new IllegalArgumentException("El identificador admin está reservado.");
        if (!email.isEmpty() && usuarios.existeCorreo(email, usuario.getIdUsuario())) {
            throw new IllegalArgumentException("El correo ya está registrado.");
        }
        usuario.setCorreo(email.isEmpty() ? null : email);
        if (usuario instanceof Postulante postulante) {
            postulante.setEspecialidad(Validacion.texto(especialidad, "Especialidad", 120, false));
            postulante.setRegion(Validacion.texto(region, "Región", 100, false));
        }
    }

    public int exigirAdministradorActivo() throws Exception {
        Usuario usuario = Session.get();
        if (usuario == null || usuario.getRol() != RolUsuario.ADMIN || !usuarios.administradorActivo(usuario.getIdUsuario())) {
            throw new SecurityException("Esta operación requiere una sesión de administrador activa.");
        }
        return usuario.getIdUsuario();
    }

    private static void validarClaveNueva(String clave) {
        if (clave == null || clave.length() < 6) throw new IllegalArgumentException("Usa una contraseña de al menos 6 caracteres.");
    }

    public void cambiarMiContrasena(String actual, String nueva, String confirmacion) throws Exception {
        Usuario sesion = Session.get();
        if (sesion == null) throw new SecurityException("Inicia sesión para cambiar tu contraseña.");
        String identificador = sesion.getNombreUsuario() != null ? sesion.getNombreUsuario() : sesion.getCorreo();
        Usuario cuenta = usuarios.buscarActivoPorIdentificador(identificador)
                .orElseThrow(() -> new SecurityException("La sesión ya no está activa."));
        if (cuenta.getIdUsuario() != sesion.getIdUsuario() || !PasswordUtils.verify(actual, cuenta.getPasswordHash())) {
            throw new IllegalArgumentException("La contraseña actual es incorrecta.");
        }
        validarClaveNueva(nueva);
        if (!nueva.equals(confirmacion)) throw new IllegalArgumentException("Las contraseñas nuevas deben coincidir.");
        if (nueva.equals(actual)) throw new IllegalArgumentException("Elige una contraseña distinta de la actual.");
        Validacion.guardado(usuarios.cambiarClave(cuenta.getIdUsuario(), cuenta.getPasswordHash(), PasswordUtils.hash(nueva)));
        sesion.setClaveInicial(false);
    }

    public void logout() { Session.cerrar(); }
}
