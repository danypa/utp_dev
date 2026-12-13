package pe.edu.magistra.view;

import pe.edu.magistra.controller.*;
import pe.edu.magistra.dao.impl.*;
import pe.edu.magistra.model.Categoria;
import pe.edu.magistra.model.Progreso;
import pe.edu.magistra.model.Tema;
import pe.edu.magistra.util.Session;
import pe.edu.magistra.util.Jdbc;

import javax.swing.*;
import java.awt.*;
import java.awt.event.WindowAdapter;
import java.awt.event.WindowEvent;
import java.util.LinkedHashMap;
import java.util.List;
import java.util.Locale;
import java.util.Map;

public class DashboardView extends JFrame {

    private final Jdbc jdbc;
    private final AuthController auth;
    private final DashboardController dashboard;
    private final ProgresoController progreso;
    private final ReportesController reportes;
    private final JPanel contenido = UI.panel(new BorderLayout());
    private final Map<Categoria, JButton> accesos = new LinkedHashMap<>();
    private final JButton inicio = botonMenu("Inicio");
    private JButton activo;

    public DashboardView(AuthController auth, DashboardController dashboard) {
        this(auth, dashboard, new Jdbc());
    }

    DashboardView(AuthController auth, DashboardController dashboard, Jdbc jdbc) {
        this(auth, dashboard, new ProgresoController(new ProgresoDAOImpl(jdbc)), jdbc);
    }

    DashboardView(AuthController auth, DashboardController dashboard, ProgresoController progreso) {
        this(auth, dashboard, progreso, new Jdbc());
    }

    private DashboardView(AuthController auth, DashboardController dashboard, ProgresoController progreso, Jdbc jdbc) {
        this.jdbc = jdbc;
        this.auth = auth;
        this.dashboard = dashboard;
        this.progreso = progreso;
        this.reportes = new ReportesController(auth, jdbc);
        UI.base(this, "MAGISTRA · Panel de práctica", 960, 545);
        setMinimumSize(new Dimension(760, 475));
        setDefaultCloseOperation(EXIT_ON_CLOSE);
        setExtendedState(getExtendedState() | MAXIMIZED_BOTH);

        JPanel cuerpo = UI.panel(new BorderLayout(30, 0));
        cuerpo.setBorder(UI.margen(16, 14, 18, 30));
        cuerpo.add(crearMenu(), BorderLayout.WEST);
        contenido.setBorder(UI.margen(6, 0, 10, 6));
        cuerpo.add(contenido, BorderLayout.CENTER);
        setContentPane(UI.marco("Panel de práctica", Session.get().getNombreCompleto(), cuerpo));
        mostrarInicio();
    }

    private JPanel crearMenu() {
        JPanel barra = UI.superficie(new BorderLayout(0, 10), UI.MARINO, null, 16);
        barra.setPreferredSize(new Dimension(160, 0));
        barra.setBorder(UI.margen(13, 8, 13, 8));
        JPanel enlaces = UI.panel(new GridBagLayout());
        inicio.addActionListener(e -> mostrarInicio());
        UI.fila(enlaces, inicio, 0);
        try {
            for (Categoria categoria : dashboard.categorias()) {
                JButton boton = botonMenu(categoria.getNombre());
                boton.addActionListener(e -> mostrarTemas(categoria, boton));
                accesos.put(categoria, boton);
                UI.fila(enlaces, boton, 4);
            }
        } catch (Exception e) {
            UI.error(this, "No se pudieron cargar las categorías", e);
        }
        agregarEnlace(enlaces, "Historial", this::abrirHistorial);
        agregarEnlace(enlaces, "Progreso", this::abrirProgreso);
        agregarEnlace(enlaces, "Recursos", this::abrirRecursos);
        agregarEnlace(enlaces, "Cambiar contraseña", this::cambiarClave);
        JButton salir = botonMenu("Cerrar sesión");
        salir.setForeground(new Color(0xFFDFCE));
        salir.addActionListener(e -> cerrarSesion());
        UI.fila(enlaces, salir, 6);
        barra.add(UI.desplazar(enlaces), BorderLayout.CENTER);
        return barra;
    }

    private static JButton botonMenu(String nombre) {
        JButton boton = UI.boton(nombre.toUpperCase(Locale.ROOT), UI.Estilo.MENU);
        boton.setFont(UI.FONT.deriveFont(Font.BOLD, 12f));
        boton.setHorizontalAlignment(SwingConstants.LEADING);
        boton.setBorder(UI.margen(11, 12, 11, 10));
        return boton;
    }

    private void agregarEnlace(JPanel enlaces, String nombre, Runnable accion) {
        JButton boton = botonMenu(nombre);
        boton.addActionListener(e -> accion.run());
        UI.fila(enlaces, boton, 4);
    }

    private void abrirHistorial() {
        new HistorialView(this, reportes, Session.get().getIdUsuario()).setVisible(true);
    }

    private void abrirProgreso() {
        new ProgresoView(this, reportes, Session.get().getIdUsuario()).setVisible(true);
    }

    private void abrirRecursos() {
        new RecursosView(this, new RecursoController(new RecursoDAOImpl(jdbc))).setVisible(true);
    }

    private void cambiarClave() {
        new CambiarContrasenaView(this, auth).abrir();
    }

    private void cerrarSesion() {
        auth.logout();
        dispose();
        new LoginView(auth, jdbc).setVisible(true);
    }

    private void mostrar(JComponent pagina, JButton enlace) {
        if (activo != null) {
            activo.setSelected(false);
        }
        activo = enlace;
        activo.setSelected(true);
        contenido.removeAll();
        contenido.add(pagina);
        contenido.revalidate();
        contenido.repaint();
    }

    private JPanel cabecera(String titulo, String indicacion) {
        JPanel cabecera = UI.panel(new GridBagLayout());
        UI.fila(cabecera, UI.parrafo(titulo, 22, Font.BOLD, UI.TINTA), 0);
        UI.fila(cabecera, UI.parrafo(indicacion, 13, Font.PLAIN, UI.SECUNDARIO), 8);
        return cabecera;
    }

    private void mostrarInicio() {
        JPanel secciones = UI.panel(new BorderLayout(0, 18));
        secciones.add(cabecera("¿Qué deseas practicar hoy?", "Selecciona una opción para continuar."), BorderLayout.NORTH);
        JPanel tarjetas = UI.panel(new GridLayout(0, 3, 14, 14));
        for (Map.Entry<Categoria, JButton> entrada : accesos.entrySet()) {
            Categoria categoria = entrada.getKey();
            JButton tarjeta = tarjetaCategoria(categoria);
            tarjeta.addActionListener(e -> mostrarTemas(categoria, entrada.getValue()));
            tarjetas.add(tarjeta);
        }
        JButton historial = UI.dashboardButton("Historial", UI.iconoDashboard(UI.IconoDashboard.HISTORIAL));
        historial.addActionListener(e -> abrirHistorial());
        tarjetas.add(historial);
        JButton progreso = UI.dashboardButton("Progreso", UI.iconoDashboard(UI.IconoDashboard.PROGRESO));
        progreso.addActionListener(e -> abrirProgreso());
        tarjetas.add(progreso);
        JButton recursos = UI.dashboardButton("Recursos", UI.iconoDashboard(UI.IconoDashboard.RECURSOS));
        recursos.addActionListener(e -> abrirRecursos());
        tarjetas.add(recursos);
        JButton cambiarClaveTile = UI.dashboardButton("Cambiar contraseña", UI.iconoDashboard(UI.IconoDashboard.CLAVE));
        cambiarClaveTile.addActionListener(e -> cambiarClave());
        tarjetas.add(cambiarClaveTile);
        JButton cerrarSesionTile = UI.dashboardButton("Cerrar sesión", UI.iconoDashboard(UI.IconoDashboard.SALIR));
        cerrarSesionTile.addActionListener(e -> cerrarSesion());
        tarjetas.add(cerrarSesionTile);
        if (accesos.isEmpty()) {
            tarjetas.add(UI.texto("No hay categorías disponibles.", 14, Font.PLAIN, UI.SECUNDARIO));
        }
        secciones.add(tarjetas, BorderLayout.CENTER);
        secciones.add(resumenProgreso(), BorderLayout.SOUTH);
        mostrar(UI.desplazar(secciones), inicio);
    }

    private static String nombreCategoria(Categoria categoria) {
        String nombre = categoria.getNombre();
        if ("Ascenso".equalsIgnoreCase(nombre) || "Nombramiento".equalsIgnoreCase(nombre)) {
            return nombre + " docente";
        }
        return nombre;
    }

    private JButton tarjetaCategoria(Categoria categoria) {
        JButton tarjeta = UI.dashboardButton(nombreCategoria(categoria),
                UI.iconoDashboard(UI.IconoDashboard.PRACTICAR));
        tarjeta.getAccessibleContext().setAccessibleName("Ver temas de " + categoria.getNombre());
        tarjeta.setToolTipText(categoria.getDescripcion());
        return tarjeta;
    }

    private JPanel resumenProgreso() {
        JPanel resumen = UI.superficie(new GridLayout(1, 0, 12, 0), new Color(0xFFF4E8), new Color(0xF1D1AD), 15);
        resumen.setBorder(UI.margen(10, 18, 10, 18));
        try {
            int intentos = 0;
            double mejor = 0;
            double sumaPuntajes = 0;
            for (Progreso tema : progreso.listar()) {
                intentos += tema.getTotalIntentos();
                mejor = Math.max(mejor, tema.getMejorPuntaje());
                sumaPuntajes += tema.getPromedioPuntaje() * tema.getTotalIntentos();
            }
            resumen.add(UI.texto("Tu progreso", 14, Font.BOLD, UI.TINTA));
            resumen.add(indicador("Intentos", Integer.toString(intentos)));
            resumen.add(indicador("Mejor puntaje", intentos == 0 ? "—" : String.format("%.1f %%", mejor)));
            resumen.add(indicador("Promedio", intentos == 0 ? "—" : String.format("%.1f %%", sumaPuntajes / intentos)));
        } catch (Exception e) {
            resumen.add(UI.texto("No se pudo cargar tu progreso.", 14, Font.PLAIN, UI.TINTA));
            resumen.setToolTipText(e.getMessage());
        }
        return resumen;
    }

    private JPanel indicador(String nombre, String valor) {
        JPanel indicador = UI.panel(new GridLayout(2, 1));
        indicador.add(UI.texto(valor, 17, Font.BOLD, UI.TINTA));
        indicador.add(UI.texto(nombre, 12, Font.PLAIN, new Color(0x735B45)));
        return indicador;
    }

    private void mostrarTemas(Categoria categoria, JButton enlace) {
        JPanel pagina = UI.panel(new BorderLayout(0, 22));
        pagina.add(cabecera(nombreCategoria(categoria), "Elige un tema para iniciar tu práctica."), BorderLayout.NORTH);
        JPanel temas = UI.panel(new GridLayout(0, 3, 14, 14));
        try {
            List<Tema> disponibles = dashboard.temas(categoria.getIdCategoria());
            for (Tema tema : disponibles) {
                JButton tarjeta = UI.dashboardButton(tema.getNombre(),
                        UI.iconoDashboard(UI.IconoDashboard.TEMA));
                tarjeta.getAccessibleContext().setAccessibleName("Practicar " + tema.getNombre());
                tarjeta.setToolTipText(tema.getDescripcion());
                tarjeta.addActionListener(e -> practicar(tema));
                temas.add(tarjeta);
            }
            if (disponibles.isEmpty()) {
                temas.add(UI.texto("Aún no hay temas disponibles.", 14, Font.PLAIN, UI.SECUNDARIO));
            }
        } catch (Exception e) {
            UI.error(this, "No se pudieron cargar los temas", e);
            return;
        }
        pagina.add(UI.desplazar(temas), BorderLayout.CENTER);
        mostrar(pagina, enlace);
    }

    private void practicar(Tema tema) {
        PracticaController practica = new PracticaController(new PreguntaDAOImpl(jdbc), new IntentoDAOImpl(jdbc), new ProgresoDAOImpl(jdbc));
        PracticaView ventana = new PracticaView(this, practica, tema);
        ventana.addWindowListener(new WindowAdapter() {
            @Override
            public void windowClosed(WindowEvent e) {
                if (isDisplayable() && inicio.isSelected()) {
                    mostrarInicio();
                }
            }
        });
        ventana.setVisible(true);
    }
}
