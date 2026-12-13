package pe.edu.magistra.reporte;

import com.lowagie.text.Document;
import com.lowagie.text.DocumentException;
import com.lowagie.text.Element;
import com.lowagie.text.ExceptionConverter;
import com.lowagie.text.Font;
import com.lowagie.text.HeaderFooter;
import com.lowagie.text.PageSize;
import com.lowagie.text.Paragraph;
import com.lowagie.text.Phrase;
import com.lowagie.text.Rectangle;
import com.lowagie.text.pdf.PdfPCell;
import com.lowagie.text.pdf.PdfPTable;
import com.lowagie.text.pdf.PdfWriter;
import org.librepdf.openpdf.fonts.Liberation;

import java.awt.Color;
import java.io.IOException;
import java.io.OutputStream;
import java.time.LocalDateTime;
import java.time.format.DateTimeFormatter;
import java.util.List;

public final class ReportePdf {
    private static final Color MARINO = new Color(0x27315B);
    private static final Color AZUL = new Color(0x3069CE);
    private static final Color SECUNDARIO = new Color(0x526584);
    private static final Color FILA_CLARA = new Color(0xF2F6FC);
    private static final DateTimeFormatter FECHA = DateTimeFormatter.ofPattern("dd/MM/yyyy HH:mm");

    private ReportePdf() {}

    public static void escribir(OutputStream salida, String titulo, String postulante,
                                List<String> columnas, List<List<String>> filas) throws IOException {
        try (Document documento = new Document(PageSize.A4, 36, 36, 36, 32)) {
            PdfWriter escritor = PdfWriter.getInstance(documento, salida);
            escritor.setCloseStream(false);
            documento.addTitle(titulo);
            documento.addAuthor("MAGISTRA");
            Font detalle = fuente(Liberation.SANS, 10, SECUNDARIO);
            HeaderFooter pie = new HeaderFooter(new Phrase("MAGISTRA   ·   Página ", detalle), true);
            pie.setAlignment(Element.ALIGN_RIGHT);
            pie.setBorder(Rectangle.NO_BORDER);
            documento.setFooter(pie);
            documento.open();
            documento.add(new Paragraph("MAGISTRA", fuente(Liberation.SANS_BOLD, 10, AZUL)));
            Paragraph encabezado = new Paragraph(titulo, fuente(Liberation.SANS_BOLD, 22, MARINO));
            encabezado.setSpacingAfter(8);
            documento.add(encabezado);
            documento.add(new Paragraph("Postulante: " + postulante, fuente(Liberation.SANS, 12, MARINO)));
            documento.add(new Paragraph("Emitido el " + FECHA.format(LocalDateTime.now()), detalle));
            documento.add(tabla(columnas, filas));
        } catch (DocumentException | ExceptionConverter error) {
            throw new IOException("No se pudo generar el reporte PDF.", error);
        }
    }

    private static PdfPTable tabla(List<String> columnas, List<List<String>> filas) throws IOException {
        float[] anchos = new float[columnas.size()];
        for (int i = 0; i < columnas.size(); i++) {
            anchos[i] = switch (columnas.get(i)) {
                case "Tema" -> 3.4f;
                case "Fecha", "Mejor tiempo", "Mejor puntaje" -> 1.35f;
                default -> 1f;
            };
        }
        PdfPTable tabla = new PdfPTable(anchos);
        tabla.setWidthPercentage(100);
        tabla.setSpacingBefore(18);
        tabla.setHeaderRows(1);
        tabla.setSplitLate(false);
        Font etiquetas = fuente(Liberation.SANS_BOLD, 10, Color.WHITE);
        for (String columna : columnas) {
            tabla.addCell(celda(columna, etiquetas, MARINO, alineacion(columna)));
        }
        Font datos = fuente(Liberation.SANS, 10, MARINO);
        if (filas.isEmpty()) {
            PdfPCell vacia = celda("Sin registros para este reporte.", datos, FILA_CLARA, Element.ALIGN_LEFT);
            vacia.setColspan(columnas.size());
            tabla.addCell(vacia);
        }
        for (int i = 0; i < filas.size(); i++) {
            List<String> fila = filas.get(i);
            if (fila.size() != columnas.size()) throw new IOException("La fila del reporte está incompleta.");
            Color fondo = i % 2 == 0 ? Color.WHITE : FILA_CLARA;
            for (int j = 0; j < columnas.size(); j++) {
                tabla.addCell(celda(fila.get(j), datos, fondo, alineacion(columnas.get(j))));
            }
        }
        return tabla;
    }

    private static Font fuente(Liberation familia, int puntos, Color color) throws IOException {
        Font fuente = familia.create(puntos);
        fuente.setColor(color);
        return fuente;
    }

    private static int alineacion(String columna) {
        return columna.equals("Tema") || columna.equals("Fecha") ? Element.ALIGN_LEFT : Element.ALIGN_RIGHT;
    }

    private static PdfPCell celda(String texto, Font fuente, Color fondo, int alineacion) {
        PdfPCell celda = new PdfPCell(new Phrase(texto, fuente));
        celda.setUseAscender(true);
        celda.setUseDescender(true);
        celda.setBorder(Rectangle.NO_BORDER);
        celda.setPadding(6);
        celda.setBackgroundColor(fondo);
        celda.setHorizontalAlignment(alineacion);
        return celda;
    }
}
