package pe.edu.magistra.dao;

import pe.edu.magistra.model.Recurso;
import java.util.List;
import java.util.Optional;

public interface RecursoDAO {
    List<Recurso> listarActivos() throws Exception;
    List<Recurso> buscar(String texto, Integer categoria, String tipo, Boolean activo) throws Exception;
    Optional<Recurso> buscarPorId(int id) throws Exception;
    boolean insertar(Recurso recurso) throws Exception;
    boolean actualizar(Recurso recurso) throws Exception;
    boolean cambiarEstado(int id, boolean activo) throws Exception;
}
