package pe.edu.magistra.dao;

import pe.edu.magistra.model.Categoria;
import java.util.List;

public interface CategoriaDAO extends CrudDAO<Categoria> {
    List<Categoria> listarAdministracion() throws Exception;
    boolean cambiarEstado(long id, boolean activo) throws Exception;
}
