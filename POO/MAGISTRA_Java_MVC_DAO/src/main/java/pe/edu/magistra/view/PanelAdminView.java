package pe.edu.magistra.view;

import pe.edu.magistra.controller.*;
import pe.edu.magistra.dao.impl.*;
import pe.edu.magistra.util.Jdbc;
import pe.edu.magistra.util.Session;
import javax.swing.*;
import java.awt.*;
import java.awt.event.WindowAdapter;
import java.awt.event.WindowEvent;

final class PanelAdminView extends JFrame {
    private final AuthController auth;
    private final Jdbc jdbc;
    private final AdminUsuariosController usuarios;
    private final BancoPreguntasController banco;
    private final AdminRecursosController recursos;

    PanelAdminView(AuthController auth, Jdbc jdbc) throws Exception {
        auth.exigirAdministradorActivo();
        this.auth = auth;
        this.jdbc = jdbc;
        CategoriaDAOImpl categorias = new CategoriaDAOImpl(jdbc);
        usuarios = new AdminUsuariosController(auth, new UsuarioDAOImpl(jdbc));
        banco = new BancoPreguntasController(auth, categorias, new TemaDAOImpl(jdbc), new PreguntaDAOImpl(jdbc));
        recursos = new AdminRecursosController(auth, new RecursoDAOImpl(jdbc), categorias);
        UI.base(this, "MAGISTRA · Administración", 1040, 580);
        setDefaultCloseOperation(EXIT_ON_CLOSE);
        setExtendedState(getExtendedState() | MAXIMIZED_BOTH);
        JPanel cuerpo = UI.panel(new BorderLayout(26, 0));
        cuerpo.setBorder(UI.margen(18, 16, 18, 24));
        JPanel menu = UI.superficie(new BorderLayout(), UI.MARINO, null, 16);
        menu.setPreferredSize(new Dimension(225, 0));
        JPanel accesos = UI.panel(new GridBagLayout());
        accesos.setBorder(UI.margen(16, 9, 16, 9));
        JPanel contenido = UI.panel(new BorderLayout(0, 18));
        contenido.setBorder(UI.margen(8, 4, 4, 4));
        JPanel modulos = UI.panel(new GridLayout(0, 3, 14, 14));
        modulos.setBorder(UI.margen(2, 2, 4, 2));
        JLabel titulo = UI.texto("Administración de MAGISTRA", 24, Font.BOLD, UI.TINTA);
        contenido.add(titulo, BorderLayout.NORTH);
        agregarMenu(accesos, "Inicio de administración", titulo::requestFocusInWindow);
        modulo(accesos, modulos, "Usuarios", "Busca cuentas, actualiza perfiles y administra su acceso.",
                UI.IconoDashboard.USUARIOS,
                () -> new AdminUsuariosView(this, usuarios).setVisible(true));
        modulo(accesos, modulos, "Banco de preguntas", "Administra categorías, temas, preguntas y alternativas.",
                UI.IconoDashboard.PREGUNTAS,
                () -> new BancoPreguntasView(this, banco).setVisible(true));
        modulo(accesos, modulos, "Gestión de recursos", "Publica y actualiza los materiales disponibles para los postulantes.",
                UI.IconoDashboard.RECURSOS,
                () -> new AdminRecursosView(this, recursos).setVisible(true));
        modulo(accesos, modulos, "Reportes por postulante", "Consulta y exporta el historial y el progreso de un postulante.",
                UI.IconoDashboard.HISTORIAL,
                () -> new ReportesAdminView(this, new ReportesController(auth, jdbc)).setVisible(true));
        JButton clave = UI.dashboardButton("Cambiar contraseña", UI.iconoDashboard(UI.IconoDashboard.CLAVE));
        clave.setToolTipText("Actualiza la contraseña de la cuenta administrativa.");
        clave.addActionListener(e -> AdminUI.ejecutar(this, this::cambiarClave));
        modulos.add(clave);
        JButton salir = UI.dashboardButton("Cerrar sesión", UI.iconoDashboard(UI.IconoDashboard.SALIR));
        salir.setToolTipText("Cierra la sesión administrativa.");
        salir.addActionListener(e -> cerrarSesion());
        modulos.add(salir);
        UI.fila(accesos, UI.texto("Mi cuenta", 13, Font.BOLD, new Color(0xDCE8FF)), 22);
        agregarMenu(accesos, "Cambiar mi contraseña", this::cambiarClave);
        agregarMenu(accesos, "Cerrar sesión", this::cerrarSesion);
        menu.add(UI.desplazar(accesos));
        cuerpo.add(menu, BorderLayout.WEST);
        contenido.add(UI.desplazar(modulos), BorderLayout.CENTER);
        cuerpo.add(contenido, BorderLayout.CENTER);
        setContentPane(UI.marco("Panel de administración", Session.get().getNombreCompleto(), cuerpo));
        if (Session.get().isClaveInicial()) {
            addWindowListener(new WindowAdapter() {
                @Override public void windowOpened(WindowEvent e) { AdminUI.ejecutar(PanelAdminView.this, PanelAdminView.this::cambiarClave); }
            });
        }
    }

    private void cambiarClave() throws Exception {
        auth.exigirAdministradorActivo();
        new CambiarContrasenaView(this, auth).abrir();
    }

    private void agregarMenu(JPanel menu, String nombre, AdminUI.Accion accion) {
        JButton boton = UI.boton(nombre, UI.Estilo.MENU);
        boton.setHorizontalAlignment(SwingConstants.LEADING);
        boton.addActionListener(e -> AdminUI.ejecutar(this, accion));
        UI.fila(menu, boton, 4);
    }

    private void cerrarSesion() {
        auth.logout();
        dispose();
        new LoginView(auth, jdbc).setVisible(true);
    }

    private void modulo(JPanel menu, JPanel modulos, String nombre, String descripcion,
                        UI.IconoDashboard icono, AdminUI.Accion accion) {
        agregarMenu(menu, nombre, accion);
        JButton tarjeta = UI.dashboardButton(nombre, UI.iconoDashboard(icono));
        tarjeta.getAccessibleContext().setAccessibleName(nombre);
        tarjeta.getAccessibleContext().setAccessibleDescription(descripcion);
        tarjeta.setToolTipText(descripcion);
        tarjeta.addActionListener(e -> AdminUI.ejecutar(this, accion));
        modulos.add(tarjeta);
    }
}
