package pe.edu.magistra.model;

import java.io.Serial;
import java.time.LocalDateTime;

public final class Administrador extends Usuario {
    @Serial
    private static final long serialVersionUID = 1L;

    public Administrador(int id, String nombres, String apellidos, String correo, String hash,
                         LocalDateTime fecha, boolean activo) {
        super(id, nombres, apellidos, correo, hash, fecha, activo);
    }

    @Override
    public RolUsuario getRol() {
        return RolUsuario.ADMIN;
    }
}
