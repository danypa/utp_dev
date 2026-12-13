package pe.edu.magistra.view;

import pe.edu.magistra.controller.ReportesController;
import pe.edu.magistra.model.Usuario;

import javax.swing.*;
import java.awt.*;
import java.util.List;

final class ReportesAdminView extends JDialog {
    private final ReportesController reportes;
    private final JTextField busqueda = new JTextField(26);
    private final JList<Usuario> postulantes = new JList<>();
    private final JLabel cantidad = UI.texto("", 13, Font.PLAIN, UI.SECUNDARIO);

    ReportesAdminView(Window propietario, ReportesController reportes) throws Exception {
        super(propietario, "MAGISTRA · Reportes por postulante");
        this.reportes = reportes;
        AdminUI.preparar(this, 760, 460);

        postulantes.setSelectionMode(ListSelectionModel.SINGLE_SELECTION);
        postulantes.setFont(UI.FONT);
        postulantes.setFixedCellHeight(40);
        postulantes.setSelectionBackground(UI.AZUL_CLARO);
        postulantes.setSelectionForeground(UI.TINTA);
        postulantes.getAccessibleContext().setAccessibleName("Postulantes");
        DefaultListCellRenderer celda = new DefaultListCellRenderer();
        celda.putClientProperty("html.disable", true);
        postulantes.setCellRenderer((lista, usuario, indice, seleccionado, foco) -> {
            String texto = usuario.getNombreCompleto() + "  ·  " + usuario.getCorreo()
                    + "  ·  " + AdminUI.estado(usuario.isEstado());
            celda.getListCellRendererComponent(lista, texto, indice, seleccionado, foco);
            celda.setBorder(UI.margen(4, 10, 4, 10));
            return celda;
        });

        JButton historial = AdminUI.boton(this, "Ver historial", true, () ->
                new HistorialView(this, reportes, postulantes.getSelectedValue().getIdUsuario()).setVisible(true));
        JButton progreso = AdminUI.boton(this, "Ver progreso", true, () ->
                new ProgresoView(this, reportes, postulantes.getSelectedValue().getIdUsuario()).setVisible(true));
        historial.setEnabled(false);
        progreso.setEnabled(false);
        postulantes.addListSelectionListener(e -> {
            boolean seleccionado = !postulantes.isSelectionEmpty();
            historial.setEnabled(seleccionado);
            progreso.setEnabled(seleccionado);
        });

        JButton buscar = AdminUI.boton(this, "Buscar", true, this::buscar);
        busqueda.addActionListener(e -> buscar.doClick());
        JPanel filtros = AdminUI.filaConAcciones(UI.campo("Nombre o correo del postulante", busqueda), buscar);
        JScrollPane lista = new JScrollPane(postulantes);
        lista.setBorder(BorderFactory.createLineBorder(UI.LINEA));
        JPanel acciones = AdminUI.filaConAcciones(cantidad, AdminUI.barraDerecha(historial, progreso));
        setContentPane(UI.marco("Reportes por postulante", "", AdminUI.listado(filtros, lista, acciones)));
        buscar();
    }

    private void buscar() throws Exception {
        postulantes.setListData(new Usuario[0]);
        cantidad.setText("");
        List<Usuario> resultados = reportes.buscarPostulantes(busqueda.getText().strip());
        postulantes.setListData(resultados.toArray(Usuario[]::new));
        cantidad.setText(resultados.isEmpty() ? "Sin resultados" : "Postulantes encontrados: " + resultados.size());
        if (resultados.size() == 1) postulantes.setSelectedIndex(0);
    }
}
