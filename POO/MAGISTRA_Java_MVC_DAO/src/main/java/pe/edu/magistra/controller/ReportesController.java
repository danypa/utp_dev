package pe.edu.magistra.controller;

import pe.edu.magistra.dao.IntentoDAO;
import pe.edu.magistra.dao.ProgresoDAO;
import pe.edu.magistra.dao.UsuarioDAO;
import pe.edu.magistra.dao.impl.IntentoDAOImpl;
import pe.edu.magistra.dao.impl.ProgresoDAOImpl;
import pe.edu.magistra.dao.impl.UsuarioDAOImpl;
import pe.edu.magistra.model.FilaHistorial;
import pe.edu.magistra.model.Progreso;
import pe.edu.magistra.model.RolUsuario;
import pe.edu.magistra.model.Usuario;
import pe.edu.magistra.util.Jdbc;
import pe.edu.magistra.util.Session;

import java.util.List;

public final class ReportesController {
    private final AuthController auth;
    private final UsuarioDAO usuarios;
    private final IntentoDAO intentos;
    private final ProgresoDAO progresos;

    public ReportesController(AuthController auth, Jdbc jdbc) {
        this.auth = auth;
        usuarios = new UsuarioDAOImpl(jdbc);
        intentos = new IntentoDAOImpl(jdbc);
        progresos = new ProgresoDAOImpl(jdbc);
    }

    public List<Usuario> buscarPostulantes(String texto) throws Exception {
        auth.exigirAdministradorActivo();
        return usuarios.buscarPostulantes(texto == null ? "" : texto);
    }

    public Usuario postulante(int idUsuario) throws Exception {
        Usuario sesion = Session.get();
        if (sesion == null) throw new SecurityException("Inicia sesión para consultar reportes.");
        boolean administrador = sesion.getRol() == RolUsuario.ADMIN;
        if (administrador) {
            auth.exigirAdministradorActivo();
        } else if (sesion.getIdUsuario() != idUsuario) {
            throw new SecurityException("Solo puedes consultar tus propios reportes.");
        }
        Usuario titular = usuarios.buscarPorId(idUsuario)
                .filter(usuario -> usuario.getRol() == RolUsuario.POSTULANTE)
                .orElseThrow(() -> new IllegalArgumentException("Selecciona una cuenta de postulante."));
        if (!administrador && !titular.isEstado()) throw new SecurityException("La cuenta está inactiva.");
        return titular;
    }

    public List<FilaHistorial> historial(int idUsuario) throws Exception {
        postulante(idUsuario);
        return intentos.historialPorUsuario(idUsuario);
    }

    public List<Progreso> progreso(int idUsuario) throws Exception {
        postulante(idUsuario);
        return progresos.listarPorUsuario(idUsuario);
    }
}
