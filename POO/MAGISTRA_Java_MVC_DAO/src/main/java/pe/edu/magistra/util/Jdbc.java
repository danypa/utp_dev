package pe.edu.magistra.util;

import java.sql.*;
import java.util.ArrayList;
import java.util.List;
import java.util.Optional;

/** Cada operación cierra su conexión. Una transacción comparte la conexión con todos sus pasos. */
public final class Jdbc {
    @FunctionalInterface // anotacion para q puedan trabajar como lamdas
    public interface Fuente { Connection abrir() throws SQLException; }
    @FunctionalInterface
    public interface Fila<T> { T leer(ResultSet fila) throws SQLException; }
    @FunctionalInterface
    public interface Operacion<T> { T ejecutar(Connection conexion) throws SQLException; }

    private final Fuente fuente;

    public Jdbc() { this(ConexionBD::getConexion); }
    public Jdbc(Fuente fuente) { this.fuente = fuente; }
    public Connection abrir() throws SQLException { return fuente.abrir(); }

    public <T> T transaccion(Operacion<T> operacion) throws SQLException {
        try (Connection conexion = abrir()) {
            conexion.setAutoCommit(false);
            try {
                T resultado = operacion.ejecutar(conexion);
                conexion.commit();
                return resultado;
            } catch (SQLException | RuntimeException e) {
                conexion.rollback();
                throw e;
            }
        }
    }

    public <T> List<T> listar(String sql, Fila<T> mapear, Object... parametros) throws SQLException {
        try (Connection conexion = abrir()) {
            return listar(conexion, sql, mapear, parametros);
        }
    }

    public static <T> List<T> listar(Connection conexion, String sql, Fila<T> mapear,
                                     Object... parametros) throws SQLException {
        List<T> filas = new ArrayList<>();
        try (PreparedStatement consulta = conexion.prepareStatement(sql)) {
            enlazar(consulta, parametros);
            try (ResultSet datos = consulta.executeQuery()) {
                while (datos.next()) {
                    filas.add(mapear.leer(datos));
                }
            }
        }
        return filas;
    }

    public <T> Optional<T> uno(String sql, Fila<T> mapear, Object... parametros) throws SQLException {
        return listar(sql, mapear, parametros).stream().findFirst();
    }

    public boolean ejecutar(String sql, Object... parametros) throws SQLException {
        try (Connection conexion = abrir()) {
            return ejecutar(conexion, sql, parametros) == 1;
        }
    }

    public static int ejecutar(Connection conexion, String sql, Object... parametros) throws SQLException {
        try (PreparedStatement sentencia = conexion.prepareStatement(sql)) {
            enlazar(sentencia, parametros);
            return sentencia.executeUpdate();
        }
    }

    public static void enlazar(PreparedStatement sentencia, Object... parametros) throws SQLException {
        for (int i = 0; i < parametros.length; i++) {
            sentencia.setObject(i + 1, parametros[i]);
        }
    }

    public static String contiene(String texto) {
        String literal = texto.trim().replace("!", "!!").replace("%", "!%").replace("_", "!_");
        return "%" + literal + "%";
    }
}
