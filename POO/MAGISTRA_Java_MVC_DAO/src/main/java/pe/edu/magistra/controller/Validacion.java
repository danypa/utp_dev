package pe.edu.magistra.controller;

import java.sql.SQLException;

final class Validacion {
    private Validacion() {}

    static String texto(String valor, String campo, int maximo, boolean obligatorio) {
        String limpio = valor == null ? "" : valor.strip();
        if (obligatorio && limpio.isEmpty()) throw new IllegalArgumentException("Completa el campo " + campo + ".");
        if (limpio.codePointCount(0, limpio.length()) > maximo) {
            throw new IllegalArgumentException(campo + " admite hasta " + maximo + " caracteres.");
        }
        return limpio;
    }

    static void guardado(boolean realizado) {
        if (!realizado) throw new IllegalStateException("El registro cambió o ya no existe. Actualiza el listado.");
    }

    static void duplicado(SQLException error, String mensaje) throws SQLException {
        if (error.getErrorCode() == 1062) throw new IllegalArgumentException(mensaje, error);
        throw error;
    }
}
