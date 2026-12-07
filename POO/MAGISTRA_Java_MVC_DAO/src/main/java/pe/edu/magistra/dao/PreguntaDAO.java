package pe.edu.magistra.dao;

import pe.edu.magistra.model.Pregunta;
import java.util.List;
import java.util.Optional;

public interface PreguntaDAO {
    List<Pregunta> listarAleatoriasPorTema(int idTema, int cantidad) throws Exception;
    List<Pregunta> buscar(Integer idCategoria, Integer idTema, String texto, Boolean activo) throws Exception;
    Optional<Pregunta> buscarPorId(int id) throws Exception;
    int guardar(Pregunta pregunta) throws Exception;
    boolean cambiarEstado(int id, boolean activo) throws Exception;
}
