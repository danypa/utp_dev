package pe.edu.magistra.util;

import pe.edu.magistra.model.Usuario;

public final class Session {
    private static Usuario usuario;

    private Session() {}
    public static void iniciar(Usuario actual) { usuario = actual; }
    public static Usuario get() { return usuario; }
    public static void cerrar() { usuario = null; }
    public static boolean activa() { return usuario != null; }
}
