package pe.edu.magistra.dao;

import pe.edu.magistra.model.Usuario;
import java.util.List;
import java.util.Optional;

public interface UsuarioDAO extends CrudDAO<Usuario> {
    Optional<Usuario> buscarActivoPorIdentificador(String identificador) throws Exception;
    boolean existeCorreo(String correo, int excluirId) throws Exception;
    boolean administradorActivo(int id) throws Exception;
    List<Usuario> buscar(String texto, Boolean activo) throws Exception;
    List<Usuario> buscarPostulantes(String texto) throws Exception;
    boolean cambiarEstado(int administrador, int id, boolean activo) throws Exception;
    boolean cambiarClave(int id, String hashAnterior, String hashNuevo) throws Exception;
    boolean actualizarConClave(Usuario usuario, String hashNuevo) throws Exception;
}
