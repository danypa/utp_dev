package pe.edu.magistra.view;

import pe.edu.magistra.controller.AdminUsuariosController;
import pe.edu.magistra.model.Postulante;
import pe.edu.magistra.model.Usuario;
import javax.swing.*;
import java.awt.Window;
import java.time.format.DateTimeFormatter;

final class AdminUsuariosView extends JDialog {
    private static final DateTimeFormatter FECHA = DateTimeFormatter.ofPattern("dd/MM/yyyy");
    private final AdminUsuariosController controlador;
    private final JTextField busqueda = new JTextField(22);
    private final JComboBox<String> estado = AdminUI.estados();
    private final TablaAdmin<Usuario> tabla = new TablaAdmin<>("Usuarios", u -> new Object[]{
            u.getNombreCompleto(), u.getNombreUsuario(), u.getCorreo(), u.getRol(),
            AdminUI.estado(u.isEstado()), FECHA.format(u.getFechaRegistro())
    }, this::editar, this::cambiarEstado,
            "Nombre completo", "Usuario", "Correo", "Rol", "Estado", "Registro");

    AdminUsuariosView(Window propietario, AdminUsuariosController controlador) throws Exception {
        super(propietario, "MAGISTRA · Usuarios");
        this.controlador = controlador;
        AdminUI.preparar(this, 1040, 550);
        JPanel filtros = AdminUI.filaConAcciones(
                AdminUI.barra(UI.campo("Nombre, usuario o correo", busqueda),
                        AdminUI.etiqueta("Estado", estado)),
                AdminUI.barraDerecha(
                        AdminUI.boton(this, "Nuevo usuario", true, () -> editar(null)),
                        AdminUI.boton(this, "Buscar", false, this::cargar)));
        setContentPane(UI.marco("Usuarios", "", AdminUI.listado(filtros, tabla, null)));
        busqueda.addActionListener(e -> AdminUI.ejecutar(this, this::cargar));
        estado.addActionListener(e -> AdminUI.ejecutar(this, this::cargar));
        cargar();
    }

    private void cargar() throws Exception { tabla.mostrar(controlador.buscar(busqueda.getText(), AdminUI.estado(estado))); }

    private void cambiarEstado(Usuario usuario) throws Exception {
        String accion = usuario.isEstado() ? "Eliminar" : "Reactivar";
        if (Aviso.confirmar(this, accion + " cuenta", accion + " el acceso de " + usuario.getNombreCompleto() + ".")) {
            controlador.cambiarEstado(usuario.getIdUsuario(), !usuario.isEstado());
            String estadoNuevo = usuario.isEstado() ? "desactivada" : "reactivada";
            Aviso.exito(this, "Cuenta " + estadoNuevo,
                    "La cuenta de " + usuario.getNombreCompleto() + " fue " + estadoNuevo + " correctamente.");
            cargar();
        }
    }

    private void editar(Usuario usuario) throws Exception {
        boolean nuevo = usuario == null;
        FormularioAdmin form = new FormularioAdmin(this, nuevo ? "Nuevo usuario" : "Editar perfil", 590, nuevo ? 640 : 720);
        JTextField nombres = form.texto("Nombres", nuevo ? "" : usuario.getNombres());
        JTextField apellidos = form.texto("Apellidos", nuevo ? "" : usuario.getApellidos());
        JTextField correo = form.texto("Correo electrónico", nuevo ? "" : usuario.getCorreo());
        JPasswordField clave = nuevo ? form.clave("Contraseña inicial del postulante") : null;
        Postulante postulante = usuario instanceof Postulante p ? p : null;
        JTextField especialidad = new JTextField(), region = new JTextField();
        if (nuevo || postulante != null) {
            especialidad.setText(nuevo ? "" : postulante.getEspecialidad());
            region.setText(nuevo ? "" : postulante.getRegion());
            form.agregar(UI.campo("Especialidad (opcional)", especialidad));
            form.agregar(UI.campo("Región (opcional)", region));
        }
        JPasswordField nuevaClave = nuevo ? null : form.clave("Nueva contraseña (opcional)");
        JPasswordField confirmacionClave = nuevo ? null : form.clave("Confirmar nueva contraseña");
        if (!nuevo && !usuario.isEstado()) {
            form.agregarAccion("Activar cuenta", () -> {
                if (!Aviso.confirmar(form, "Activar cuenta", "¿Activar el acceso de " + usuario.getNombreCompleto() + "?")) {
                    return false;
                }
                controlador.cambiarEstado(usuario.getIdUsuario(), true);
                Aviso.exito(form, "Cuenta reactivada",
                        "La cuenta de " + usuario.getNombreCompleto() + " fue reactivada correctamente.");
                return true;
            });
        }
        if (form.mostrar("Guardar", () -> {
            if (nuevo) controlador.crear(nombres.getText(), apellidos.getText(), correo.getText(),
                    new String(clave.getPassword()), especialidad.getText(), region.getText());
            else controlador.editar(usuario.getIdUsuario(), nombres.getText(), apellidos.getText(), correo.getText(),
                    especialidad.getText(), region.getText(), new String(nuevaClave.getPassword()),
                    new String(confirmacionClave.getPassword()));
        })) {
            if (!form.accionAlterna()) {
                Aviso.exito(this, nuevo ? "Usuario creado" : "Usuario actualizado",
                        nuevo ? "El usuario se registró correctamente." : "Los datos del usuario se actualizaron correctamente.");
            }
            cargar();
        }
    }
}
