package pe.edu.magistra;

import pe.edu.magistra.util.ConexionBD;
import pe.edu.magistra.util.Jdbc;
import java.nio.file.*;
import java.sql.*;

/** Las pruebas escriben únicamente en un esquema desechable indicado de forma explícita. */
public final class BasePruebas {
    private BasePruebas() {}

    public static Jdbc abrir(String esquema) {
        if (!esquema.matches("magistra_qa_[a-zA-Z0-9_]+")) {
            throw new IllegalArgumentException("Indica una base de pruebas con prefijo magistra_qa_.");
        }
        return new Jdbc(() -> {
            Connection conexion = ConexionBD.getConexion();
            try {
                conexion.setCatalog(esquema);
                try (Statement consulta = conexion.createStatement(); ResultSet fila = consulta.executeQuery("SELECT DATABASE()")) {
                    if (!fila.next() || !esquema.equals(fila.getString(1))) throw new SQLException("Esquema de pruebas incorrecto.");
                }
                return conexion;
            } catch (SQLException e) {
                conexion.close();
                throw e;
            }
        });
    }

    static void ejecutarScript(Jdbc jdbc, String archivo) throws Exception {
        try (Connection conexion = jdbc.abrir(); Statement sentencia = conexion.createStatement()) {
            String delimitador = ";";
            StringBuilder sql = new StringBuilder();
            for (String linea : Files.readAllLines(Path.of("sql", archivo))) {
                String limpia = linea.strip();
                if (limpia.isEmpty() || limpia.startsWith("--") || limpia.equals("USE magistra;")) continue;
                if (limpia.startsWith("DELIMITER ")) {
                    delimitador = limpia.substring("DELIMITER ".length());
                    continue;
                }
                sql.append(linea).append('\n');
                if (limpia.endsWith(delimitador)) {
                    String orden = sql.toString().stripTrailing();
                    sentencia.execute(orden.substring(0, orden.length() - delimitador.length()));
                    sql.setLength(0);
                }
            }
            if (!sql.isEmpty()) throw new IllegalStateException("Sentencia incompleta en " + archivo);
        }
    }
}
