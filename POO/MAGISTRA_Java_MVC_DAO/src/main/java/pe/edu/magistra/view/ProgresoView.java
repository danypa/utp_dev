package pe.edu.magistra.view;

import pe.edu.magistra.controller.ProgresoController;
import pe.edu.magistra.controller.ReportesController;
import pe.edu.magistra.model.Progreso;
import pe.edu.magistra.model.Usuario;
import pe.edu.magistra.util.Session;
import javax.swing.JDialog;
import javax.swing.table.DefaultTableModel;
import java.awt.Window;
import java.util.List;

public class ProgresoView extends JDialog {
    public ProgresoView(ProgresoController controlador) {
        this(null, controlador);
    }

    ProgresoView(Window propietario, ProgresoController controlador) {
        super(propietario);
        TablaPracticas.PROGRESO.preparar(this, modelo -> {
            agregarTemas(modelo, controlador.listar());
            return Session.get();
        });
    }

    ProgresoView(Window propietario, ReportesController reportes, int idUsuario) {
        super(propietario);
        TablaPracticas.PROGRESO.preparar(this, modelo -> {
            Usuario titular = reportes.postulante(idUsuario);
            agregarTemas(modelo, reportes.progreso(idUsuario));
            return titular;
        });
    }

    private static void agregarTemas(DefaultTableModel modelo, List<Progreso> temas) {
        for (Progreso tema : temas) {
            Integer segundos = tema.getMejorTiempoSegundos();
            modelo.addRow(new Object[]{tema.getTema(), tema.getTotalIntentos(),
                    String.format("%.1f", tema.getMejorPuntaje()), String.format("%.1f", tema.getPromedioPuntaje()),
                    segundos == null ? "—" : UI.formatoTiempo(segundos)});
        }
    }
}
