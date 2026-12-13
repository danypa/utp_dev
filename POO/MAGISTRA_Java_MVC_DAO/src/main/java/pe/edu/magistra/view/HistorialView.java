package pe.edu.magistra.view;

import pe.edu.magistra.controller.HistorialController;
import pe.edu.magistra.controller.ReportesController;
import pe.edu.magistra.model.FilaHistorial;
import pe.edu.magistra.model.Usuario;
import pe.edu.magistra.util.Session;
import javax.swing.JDialog;
import javax.swing.table.DefaultTableModel;
import java.awt.Window;
import java.time.format.DateTimeFormatter;
import java.util.List;

public class HistorialView extends JDialog {
    private static final DateTimeFormatter FECHA = DateTimeFormatter.ofPattern("dd/MM/yyyy");

    public HistorialView(HistorialController controlador) {
        this(null, controlador);
    }

    HistorialView(Window propietario, HistorialController controlador) {
        super(propietario);
        TablaPracticas.HISTORIAL.preparar(this, modelo -> {
            agregarIntentos(modelo, controlador.historial());
            return Session.get();
        });
    }

    HistorialView(Window propietario, ReportesController reportes, int idUsuario) {
        super(propietario);
        TablaPracticas.HISTORIAL.preparar(this, modelo -> {
            Usuario titular = reportes.postulante(idUsuario);
            agregarIntentos(modelo, reportes.historial(idUsuario));
            return titular;
        });
    }

    private static void agregarIntentos(DefaultTableModel modelo, List<FilaHistorial> intentos) {
        for (FilaHistorial intento : intentos) {
            modelo.addRow(new Object[]{FECHA.format(intento.fecha()), intento.tema(), intento.correctas(),
                    intento.total(), String.format("%.1f", intento.puntaje()), UI.formatoTiempo(intento.segundos())});
        }
    }
}
