package pe.edu.magistra.view;

import pe.edu.magistra.reporte.ReportePdf;
import javax.swing.*;
import javax.swing.filechooser.FileNameExtensionFilter;
import java.awt.Desktop;
import java.awt.Window;
import java.io.File;
import java.io.IOException;
import java.io.OutputStream;
import java.nio.file.*;
import java.util.List;
import java.util.Locale;
import java.util.concurrent.ExecutionException;

final class ExportacionReporte {
    private ExportacionReporte() {}

    static void elegirDestino(Window vista, JButton boton, String titulo, String postulante, String nombreArchivo,
                              List<String> columnas, List<List<String>> filas) {
        JFileChooser selector = new JFileChooser();
        selector.setDialogTitle("Guardar " + titulo);
        selector.setFileFilter(new FileNameExtensionFilter("Documento PDF (*.pdf)", "pdf"));
        selector.setAcceptAllFileFilterUsed(false);
        selector.setSelectedFile(new File(nombreArchivo + ".pdf"));
        if (selector.showSaveDialog(vista) != JFileChooser.APPROVE_OPTION) return;
        Path destino = conExtensionPdf(selector.getSelectedFile().toPath().toAbsolutePath());
        boolean reemplazar = Files.exists(destino);
        if (reemplazar && !Aviso.confirmar(vista, "Reemplazar PDF", "¿Reemplazar «" + destino.getFileName() + "»?")) return;

        boton.setEnabled(false);
        new SwingWorker<Void, Void>() {
            @Override protected Void doInBackground() throws IOException {
                guardar(destino, reemplazar, titulo, postulante, columnas, filas);
                return null;
            }

            @Override protected void done() {
                boton.setEnabled(true);
                try {
                    get();
                } catch (ExecutionException e) {
                    UI.error(vista, "No se pudo guardar el PDF", new IOException(e.getCause().getLocalizedMessage(), e.getCause()));
                    return;
                } catch (InterruptedException e) {
                    Thread.currentThread().interrupt();
                    UI.error(vista, "Se interrumpió la exportación", e);
                    return;
                }
                if (vista.isShowing()) abrirParaImprimir(vista, destino);
            }
        }.execute();
    }

    private static Path conExtensionPdf(Path archivo) {
        String nombre = archivo.getFileName().toString();
        return nombre.toLowerCase(Locale.ROOT).endsWith(".pdf") ? archivo : archivo.resolveSibling(nombre + ".pdf");
    }

    static void guardar(Path destino, boolean reemplazar, String titulo, String postulante,
                        List<String> columnas, List<List<String>> filas) throws IOException {
        Path temporal = Files.createTempFile(destino.toAbsolutePath().getParent(), ".magistra-", ".tmp");
        try {
            try (OutputStream salida = Files.newOutputStream(temporal)) {
                ReportePdf.escribir(salida, titulo, postulante, columnas, filas);
            }
            if (reemplazar) {
                Files.move(temporal, destino, StandardCopyOption.REPLACE_EXISTING);
            } else {
                Files.move(temporal, destino);
            }
        } finally {
            Files.deleteIfExists(temporal);
        }
    }

    private static void abrirParaImprimir(Window vista, Path archivo) {
        String mensaje = "El reporte se guardó en " + archivo;
        if (!Desktop.isDesktopSupported() || !Desktop.getDesktop().isSupported(Desktop.Action.OPEN)) {
            Aviso.exito(vista, "PDF guardado", mensaje);
            return;
        }
        if (Aviso.ofrecerAbrirPdf(vista, mensaje)) {
            try {
                Desktop.getDesktop().open(archivo.toFile());
            } catch (IOException | RuntimeException e) {
                UI.error(vista, "No se pudo abrir el PDF guardado", e);
            }
        }
    }
}
