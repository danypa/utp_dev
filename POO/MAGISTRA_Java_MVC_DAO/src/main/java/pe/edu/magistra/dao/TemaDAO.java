package pe.edu.magistra.dao;

import pe.edu.magistra.model.Tema;
import java.util.List;

public interface TemaDAO extends CrudDAO<Tema> {
    List<Tema> listarPorCategoria(int idCategoria) throws Exception;
    List<Tema> listarAdministracion(Integer idCategoria) throws Exception;
    boolean cambiarEstado(long id, boolean activo) throws Exception;
}
