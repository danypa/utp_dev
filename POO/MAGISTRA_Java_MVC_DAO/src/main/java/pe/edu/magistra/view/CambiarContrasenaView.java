package pe.edu.magistra.view;

import pe.edu.magistra.controller.AuthController;
import java.awt.Window;
import javax.swing.JPasswordField;

final class CambiarContrasenaView extends FormularioAdmin {
    private final AuthController auth;
    private final JPasswordField actual = clave("Contraseña actual");
    private final JPasswordField nueva = clave("Nueva contraseña");
    private final JPasswordField confirmacion = clave("Confirmar nueva contraseña");

    CambiarContrasenaView(Window propietario, AuthController auth) {
        super(propietario, "Cambiar mi contraseña", 550, 430);
        this.auth = auth;
    }

    void abrir() {
        if (mostrar("Guardar contraseña", () -> auth.cambiarMiContrasena(new String(actual.getPassword()),
                new String(nueva.getPassword()), new String(confirmacion.getPassword())))) {
            Aviso.mostrar(getOwner(), Aviso.Tipo.EXITO, "Contraseña actualizada", "Usa tu nueva contraseña en el siguiente ingreso.");
        }
    }
}
