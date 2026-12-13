package pe.edu.magistra;

import pe.edu.magistra.controller.*;
import pe.edu.magistra.dao.impl.*;
import pe.edu.magistra.model.*;
import pe.edu.magistra.util.Jdbc;
import pe.edu.magistra.util.Session;
import java.sql.SQLException;
import java.util.*;
import java.util.concurrent.*;

/** Ejecutar sobre una copia desechable y migrada. Requiere que admin conserve su clave inicial. */
public final class AdministracionIT {
    @FunctionalInterface interface Accion { void ejecutar() throws Exception; }
    private final Jdbc jdbc;
    private final UsuarioDAOImpl usuarios;
    private final CategoriaDAOImpl categorias;
    private final TemaDAOImpl temas;
    private final PreguntaDAOImpl preguntas;
    private final RecursoDAOImpl recursos;
    private final IntentoDAOImpl intentos;
    private final ProgresoDAOImpl progreso;
    private final AuthController auth;
    private final AdminUsuariosController cuentas;
    private final BancoPreguntasController banco;
    private final AdminRecursosController materiales;
    private final String marca = "QA" + UUID.randomUUID().toString().substring(0, 8);
    private final String correo = marca.toLowerCase(Locale.ROOT) + "@example.test";
    private final String claveAdmin = "ClavePrueba-" + marca;
    private int verificaciones;
    private int idAdmin, idUsuario, idCategoria;
    private Tema tema;

    private AdministracionIT(Jdbc jdbc) {
        this.jdbc = jdbc;
        usuarios = new UsuarioDAOImpl(jdbc);
        categorias = new CategoriaDAOImpl(jdbc);
        temas = new TemaDAOImpl(jdbc);
        preguntas = new PreguntaDAOImpl(jdbc);
        recursos = new RecursoDAOImpl(jdbc);
        intentos = new IntentoDAOImpl(jdbc);
        progreso = new ProgresoDAOImpl(jdbc);
        auth = new AuthController(usuarios);
        cuentas = new AdminUsuariosController(auth, usuarios);
        banco = new BancoPreguntasController(auth, categorias, temas, preguntas);
        materiales = new AdminRecursosController(auth, recursos, categorias);
    }

    public static void main(String[] args) throws Exception {
        if (args.length != 1) throw new IllegalArgumentException("Indica el esquema de pruebas.");
        AdministracionIT prueba = new AdministracionIT(BasePruebas.abrir(args[0]));
        prueba.accesoYClave();
        prueba.usuarios();
        prueba.catalogo();
        prueba.practicaAbierta();
        prueba.reportes();
        prueba.recursos();
        prueba.datosDemostrativos();
        System.out.println("Verificaciones de negocio aprobadas: " + prueba.verificaciones);
    }

    private void comprobar(boolean cumple, String regla) {
        if (!cumple) throw new AssertionError(regla);
        verificaciones++;
    }

    private void rechaza(Class<? extends Exception> tipo, String regla, Accion accion) throws Exception {
        try {
            accion.ejecutar();
        } catch (Exception e) {
            if (!tipo.isInstance(e)) throw new AssertionError(regla, e);
            verificaciones++;
            return;
        }
        throw new AssertionError(regla);
    }

    private int numero(String sql, Object... parametros) throws SQLException {
        return jdbc.uno(sql, fila -> fila.getInt(1), parametros).orElseThrow();
    }

    private void accesoYClave() throws Exception {
        Usuario admin = auth.login(" ADMIN ", "admin");
        idAdmin = admin.getIdUsuario();
        comprobar(admin instanceof Administrador && admin.getRol() == RolUsuario.ADMIN && admin.isClaveInicial(), "Cuenta inicial");
        comprobar(admin.getPasswordHash() == null && numero("SELECT COUNT(*) FROM usuarios WHERE nombre_usuario='admin'") == 1,
                "Sesión sin hash y alta única");
        rechaza(IllegalArgumentException.class, "Contraseña actual", () -> auth.cambiarMiContrasena("otra", claveAdmin, claveAdmin));
        rechaza(IllegalArgumentException.class, "Confirmación", () -> auth.cambiarMiContrasena("admin", claveAdmin, "distinta"));
        rechaza(IllegalArgumentException.class, "Longitud", () -> auth.cambiarMiContrasena("admin", "abc", "abc"));
        String hashAnterior = usuarios.buscarActivoPorIdentificador("admin").orElseThrow().getPasswordHash();
        auth.cambiarMiContrasena("admin", claveAdmin, claveAdmin);
        comprobar(!admin.isClaveInicial(), "Indicador actualizado");
        comprobar(!usuarios.cambiarClave(idAdmin, hashAnterior, hashAnterior), "Actualización simultánea rechazada");
        rechaza(IllegalArgumentException.class, "Se rechaza la clave anterior", () -> auth.login("admin", "admin"));
        BasePruebas.ejecutarScript(jdbc, "04_administracion.sql");
        admin = auth.login("admin", claveAdmin);
        comprobar(admin.getIdUsuario() == idAdmin && !admin.isClaveInicial(), "La migración respeta la nueva contraseña");
        rechaza(IllegalArgumentException.class, "Contraseña distinta", () -> auth.cambiarMiContrasena(claveAdmin, claveAdmin, claveAdmin));
        rechaza(IllegalArgumentException.class, "Autodesactivación", () -> cuentas.cambiarEstado(idAdmin, false));
        jdbc.ejecutar("UPDATE usuarios SET estado=0 WHERE id_usuario=?", idAdmin);
        try {
            rechaza(SecurityException.class, "Permisos reevaluados", () -> banco.categorias());
            BasePruebas.ejecutarScript(jdbc, "04_administracion.sql");
            comprobar(!usuarios.administradorActivo(idAdmin), "La migración conserva la baja");
        } finally { jdbc.ejecutar("UPDATE usuarios SET estado=1 WHERE id_usuario=?", idAdmin); }
        System.out.println("OK acceso, permisos y contraseña");
    }

    private void usuarios() throws Exception {
        cuentas.crear("Prueba", marca, "  " + correo.toUpperCase(Locale.ROOT) + " ", "secreto1", "Inicial", "Lima");
        Usuario usuario = cuentas.buscar(marca.substring(0, 5), true).stream().filter(u -> correo.equals(u.getCorreo())).findFirst().orElseThrow();
        idUsuario = usuario.getIdUsuario();
        comprobar(usuario.getRol() == RolUsuario.POSTULANTE && usuario.getPasswordHash() == null, "Alta y listado sin credenciales");
        comprobar(cuentas.buscar("admin", null).stream().anyMatch(u -> u.getIdUsuario() == idAdmin), "Búsqueda por usuario");
        cuentas.editar(idUsuario, "Nombre editado", marca, correo, "Matemáticas", "Piura");
        comprobar(((Postulante) usuarios.buscarPorId(idUsuario).orElseThrow()).getRegion().equals("Piura"), "Edición por ID");
        rechaza(IllegalArgumentException.class, "Longitud de contraseña administrativa", () -> cuentas.editar(
                idUsuario, "Nombre editado", marca, correo, "Matemáticas", "Piura", "abc", "abc"));
        cuentas.editar(idUsuario, "Nombre editado", marca, correo, "Matemáticas", "Piura", "secreto2", "secreto2");
        comprobar(auth.login(correo, "secreto2") instanceof Postulante, "Administrador puede actualizar contraseña");
        auth.login("admin", claveAdmin);
        cuentas.cambiarEstado(idUsuario, false);
        comprobar(cuentas.buscar(correo, false).size() == 1 && cuentas.buscar(correo, true).isEmpty(), "Filtros por estado");
        rechaza(IllegalArgumentException.class, "Correo inactivo reservado", () -> auth.registrar("Otro", marca, correo, "secreto2", "", ""));
        rechaza(IllegalArgumentException.class, "Alias reservado", () -> auth.registrar("Otro", marca, " ADMIN ", "secreto2", "", ""));
        rechaza(IllegalArgumentException.class, "Cuenta inactiva", () -> auth.login(correo, "secreto1"));
        rechaza(SecurityException.class, "Sesión cerrada", () -> cuentas.buscar("", null));
        auth.login("admin", claveAdmin);
        cuentas.cambiarEstado(idUsuario, true);
        comprobar(auth.login(correo, "secreto2") instanceof Postulante, "Reactivación con clave administrada");
        rechaza(SecurityException.class, "Postulante no administra cuentas", () -> cuentas.crear("A", "B", "x", "secreto2", "", ""));
        rechaza(SecurityException.class, "Postulante no administra el banco", () -> banco.guardarCategoria(0, marca, ""));
        rechaza(SecurityException.class, "Postulante no administra recursos", () -> materiales.cambiarEstado(1, false));
        auth.cambiarMiContrasena("secreto2", "secreto3", "secreto3");
        comprobar(auth.login(correo, "secreto3") instanceof Postulante, "Postulante cambia su contraseña");
        auth.cambiarMiContrasena("secreto3", "secreto1", "secreto1");
        auth.login("admin", claveAdmin);
        System.out.println("OK CRUD, búsqueda, baja, reactivación y separación de roles");
    }

    private void catalogo() throws Exception {
        banco.guardarCategoria(0, marca, "");
        idCategoria = banco.categorias().stream().filter(c -> c.getNombre().equals(marca)).findFirst().orElseThrow().getIdCategoria();
        rechaza(IllegalArgumentException.class, "Categoría única", () -> banco.guardarCategoria(0, marca, ""));
        banco.guardarCategoria(idCategoria, marca, "Descripción actualizada");
        banco.guardarTema(0, idCategoria, marca, "Descripción");
        tema = banco.temas(idCategoria).get(0);
        banco.guardarTema(tema.getIdTema(), idCategoria, marca, "Actualizado");
        rechaza(IllegalArgumentException.class, "Tema único por categoría", () -> banco.guardarTema(0, idCategoria, marca, ""));
        rechaza(IllegalArgumentException.class, "Tema obligatorio", () -> guardar(0, 0, opciones(true)));
        rechaza(IllegalArgumentException.class, "Una alternativa", () -> guardar(0, tema.getIdTema(), List.of(opciones(true).get(0))));
        for (boolean correcta : List.of(true, false)) {
            List<Alternativa> invalidas = List.of(new Alternativa(0,0,"A",correcta,1), new Alternativa(0,0,"B",correcta,2));
            rechaza(IllegalArgumentException.class, "Exactamente una correcta", () -> guardar(0, tema.getIdTema(), invalidas));
        }
        rechaza(IllegalArgumentException.class, "Orden único", () -> guardar(0, tema.getIdTema(), List.of(
                new Alternativa(0,0,"A",true,1), new Alternativa(0,0,"B",false,1))));
        rechaza(IllegalArgumentException.class, "Texto de alternativa", () -> guardar(0, tema.getIdTema(), List.of(
                new Alternativa(0,0,"",true,1), new Alternativa(0,0,"B",false,2))));
        int total = numero("SELECT COUNT(*) FROM preguntas");
        Pregunta fallo = new PreguntaOpcionMultiple(0, tema.getIdTema(), marca, "", "BASICA", true);
        fallo.setAlternativas(List.of(new Alternativa(0,0,"A",true,1), new Alternativa(0,0,"B",false,1)));
        rechaza(SQLException.class, "Rollback si falla la segunda alternativa", () -> preguntas.guardar(fallo));
        comprobar(numero("SELECT COUNT(*) FROM preguntas") == total, "Se revierte la pregunta incompleta");
        guardar(0, tema.getIdTema(), opciones(true));
        comprobar(banco.buscar(idCategoria, tema.getIdTema(), marca, true).size() == 1, "Filtros del banco");
        System.out.println("OK categorías, temas, validaciones y rollback");
    }

    private List<Alternativa> opciones(boolean primeraCorrecta) {
        return List.of(new Alternativa(0,0,"Primera",primeraCorrecta,1), new Alternativa(0,0,"Segunda",!primeraCorrecta,2));
    }

    private int guardar(int id, int tema, List<Alternativa> valores) throws Exception {
        return banco.guardarPregunta(id, tema, marca, "Explicación", "BASICA", valores);
    }

    private void practicaAbierta() throws Exception {
        Usuario sesionPostulante = auth.login(correo, "secreto1");
        PracticaController practica = new PracticaController(preguntas, intentos, progreso);
        Pregunta vista = practica.iniciar(tema, 10).get(0);
        int seleccion = vista.getAlternativas().get(0).getIdAlternativa();
        auth.login("admin", claveAdmin);
        // Dos conexiones intentan corregir la misma versión.
        ExecutorService trabajos = Executors.newFixedThreadPool(2);
        int idNuevo;
        try {
            Callable<Integer> corregir = () -> {
                try { return guardar(vista.getIdPregunta(), tema.getIdTema(), opciones(false)); }
                catch (IllegalStateException obsoleta) { return 0; }
            };
            List<Future<Integer>> ediciones = trabajos.invokeAll(List.of(corregir, corregir));
            int primero = ediciones.get(0).get(), segundo = ediciones.get(1).get();
            comprobar((primero == 0) != (segundo == 0), "Una única versión tras dos ediciones simultáneas");
            idNuevo = Math.max(primero, segundo);
        } finally { trabajos.shutdownNow(); }
        rechaza(IllegalStateException.class, "Versión sustituida inmutable", () -> banco.cambiarEstadoPregunta(vista.getIdPregunta(), true));
        cuentas.cambiarEstado(idUsuario, false);
        // Recuperar la sesión que el primer cliente ya tenía abierta al iniciarse la práctica.
        Session.iniciar(sesionPostulante);
        practica.responder(vista, seleccion, 5);
        Resultado resultado = practica.finalizar();
        comprobar(resultado.getCorrectas() == 1 && practica.alternativasMarcadas().get(vista.getIdPregunta()) == seleccion,
                "Se conserva la respuesta marcada y su clave original");
        comprobar(numero("SELECT COUNT(*) FROM respuestas_usuario WHERE id_intento=? AND id_pregunta=? AND id_alternativa=? AND correcta=1",
                resultado.getIdIntento(), vista.getIdPregunta(), seleccion) == 1, "Respuesta histórica original");
        auth.login("admin", claveAdmin);
        cuentas.cambiarEstado(idUsuario, true);
        banco.cambiarEstadoTema(tema.getIdTema(), false);
        comprobar(preguntas.listarAleatoriasPorTema(tema.getIdTema(),10).isEmpty(), "Tema inactivo excluido");
        banco.cambiarEstadoTema(tema.getIdTema(), true);
        banco.cambiarEstadoCategoria(idCategoria, false);
        comprobar(temas.listarPorCategoria(idCategoria).isEmpty() && preguntas.listarAleatoriasPorTema(tema.getIdTema(),10).isEmpty(), "Categoría inactiva excluida");
        banco.cambiarEstadoPregunta(idNuevo, false);
        banco.cambiarEstadoCategoria(idCategoria, true);
        comprobar(preguntas.listarAleatoriasPorTema(tema.getIdTema(),10).isEmpty(), "Se respeta la baja individual");
        banco.cambiarEstadoPregunta(idNuevo, true);
        auth.login(correo,"secreto1");
        Pregunta siguiente = practica.iniciar(tema,10).get(0);
        comprobar(siguiente.getIdPregunta() == idNuevo && siguiente.getAlternativas().get(1).isCorrecta(), "La práctica nueva usa la corrección");
        practica.responder(siguiente, siguiente.getAlternativas().get(0).getIdAlternativa(), 2);
        comprobar(practica.finalizar().getCorrectas() == 0, "La nueva clave se aplica a la calificación");
        comprobar(intentos.listarPorUsuario(idUsuario).size() == 2 && progreso.listarPorUsuario(idUsuario).get(0).getTotalIntentos() == 2,
                "Historial y progreso conservados");
        auth.login("admin", claveAdmin);
        System.out.println("OK concurrencia, práctica abierta, resumen, historial y progreso");
    }

    private void reportes() throws Exception {
        ReportesController reportes = new ReportesController(auth, jdbc);
        String segundoCorreo = "otro-" + correo;
        cuentas.crear("Segundo", marca, segundoCorreo, "secreto2", "", "");
        int segundoId = reportes.buscarPostulantes(segundoCorreo).get(0).getIdUsuario();
        comprobar(reportes.buscarPostulantes("").stream().allMatch(u -> u.getRol() == RolUsuario.POSTULANTE),
                "Solo se ofrecen postulantes en los reportes");
        comprobar(reportes.historial(segundoId).isEmpty() && reportes.progreso(segundoId).isEmpty(),
                "El usuario nuevo tiene ambos reportes vacíos");
        rechaza(IllegalArgumentException.class, "La cuenta admin no es titular de reportes", () -> reportes.historial(idAdmin));
        List<FilaHistorial> historial = reportes.historial(idUsuario);
        comprobar(historial.size() == 2 && historial.get(0).correctas() == 0 && historial.get(1).correctas() == 1,
                "El administrador obtiene los intentos del postulante en orden");
        comprobar(reportes.progreso(idUsuario).get(0).getTotalIntentos() == 2, "Progreso del postulante seleccionado");
        Usuario postulante = auth.login(correo, "secreto1");
        comprobar(reportes.historial(idUsuario).equals(historial), "Ambos roles consultan el mismo historial");
        rechaza(SecurityException.class, "Postulante no busca usuarios", () -> reportes.buscarPostulantes(""));
        rechaza(SecurityException.class, "Historial ajeno protegido", () -> reportes.historial(segundoId));
        rechaza(SecurityException.class, "Progreso ajeno protegido", () -> reportes.progreso(segundoId));
        auth.login("admin", claveAdmin);
        cuentas.cambiarEstado(idUsuario, false);
        comprobar(reportes.buscarPostulantes(correo).stream().anyMatch(u -> u.getIdUsuario() == idUsuario && !u.isEstado())
                && reportes.historial(idUsuario).equals(historial), "Reportes administrativos de usuarios inactivos");
        Session.iniciar(postulante);
        rechaza(SecurityException.class, "La sesión del postulante inactivo pierde acceso", () -> reportes.progreso(idUsuario));
        auth.logout();
        rechaza(SecurityException.class, "Sesión cerrada", () -> reportes.historial(idUsuario));
        auth.login("admin", claveAdmin);
        cuentas.cambiarEstado(idUsuario, true);
        System.out.println("OK permisos, aislamiento y contenido de los reportes");
    }

    private void recursos() throws Exception {
        String url = "https://example.test/material";
        materiales.guardar(0,null,marca+" General","Guía de muestra","PDF",url);
        materiales.guardar(0,idCategoria,marca+" Categoría","Material docente","GUIA",url);
        Recurso general = materiales.buscar(marca,0,"PDF",true).get(0);
        Recurso porCategoria = materiales.buscar("Material docente",idCategoria,"GUIA",true).get(0);
        comprobar(general.getIdCategoria() == null && porCategoria.getIdCategoria() == idCategoria, "Filtros y recurso general");
        materiales.guardar(general.getIdRecurso(),idCategoria,marca+" Editado","Actualizado","VIDEO",url+"/2");
        comprobar(materiales.ver(general.getIdRecurso()).getUrl().endsWith("/2"), "Edición del enlace");
        for (String invalida : List.of("documento.pdf","file:///archivo","https:///ruta","http:")) {
            rechaza(IllegalArgumentException.class,"URL inválida",() -> materiales.guardar(0,null,marca,"","PDF",invalida));
        }
        materiales.cambiarEstado(general.getIdRecurso(), false);
        comprobar(materiales.buscar(marca,idCategoria,"VIDEO",false).size() == 1 &&
                recursos.listarActivos().stream().noneMatch(r -> r.getIdRecurso() == general.getIdRecurso()), "Baja y visibilidad del recurso");
        materiales.cambiarEstado(general.getIdRecurso(), true);
        comprobar(recursos.listarActivos().stream().anyMatch(r -> r.getIdRecurso() == general.getIdRecurso()), "Reactivación del recurso");
        System.out.println("OK CRUD y visibilidad de recursos");
    }

    private void datosDemostrativos() throws Exception {
        Tema original = temas.listar().stream().filter(t -> t.getNombre().equals("Conocimientos Curriculares y Pedagógicos")).findFirst().orElseThrow();
        banco.guardarTema(0,idCategoria,original.getNombre(),"Tema homónimo");
        Tema homonimo = banco.temas(idCategoria).stream().filter(t -> t.getNombre().equals(original.getNombre())).findFirst().orElseThrow();
        Pregunta semilla = banco.buscar(original.getIdCategoria(),original.getIdTema(),"Al planificar una experiencia",true).get(0);
        int nueva = banco.guardarPregunta(semilla.getIdPregunta(), original.getIdTema(), semilla.getEnunciado(), "Corregida", "AVANZADA", opciones(false));
        int total = numero("SELECT COUNT(*) FROM preguntas");
        BasePruebas.ejecutarScript(jdbc, "03_preguntas_adicionales.sql");
        comprobar(numero("SELECT COUNT(*) FROM preguntas") == total && banco.verPregunta(nueva).getAlternativas().size() == 2,
                "La carga demo respeta las versiones editadas");
        comprobar(banco.buscar(idCategoria,homonimo.getIdTema(),"",null).isEmpty(), "La semilla no confunde dos categorías");
        System.out.println("OK segunda carga de datos demo");
    }
}
