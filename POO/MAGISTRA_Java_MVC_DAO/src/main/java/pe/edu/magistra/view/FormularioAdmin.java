package pe.edu.magistra.view;

import java.awt.*;
import java.awt.event.KeyEvent;
import javax.swing.*;

class FormularioAdmin extends JDialog {
    private final JPanel campos = UI.panel(new GridBagLayout());
    private final JPanel botones = UI.panel(new FlowLayout(FlowLayout.TRAILING));
    private boolean guardado;

    FormularioAdmin(Window propietario, String titulo, int ancho, int alto) {
        super(propietario, "MAGISTRA · " + titulo);
        AdminUI.preparar(this, ancho, alto);
        JPanel contenido = UI.panel(new BorderLayout(0, 12));
        contenido.setBorder(UI.margen(16, 24, 14, 24));
        contenido.add(UI.desplazar(campos));
        botones.add(AdminUI.boton(this, "Cancelar", false, this::dispose));
        contenido.add(botones, BorderLayout.SOUTH);
        setContentPane(UI.marco(titulo, "", contenido));
        getRootPane().registerKeyboardAction(e -> dispose(), KeyStroke.getKeyStroke(KeyEvent.VK_ESCAPE, 0),
                JComponent.WHEN_IN_FOCUSED_WINDOW);
    }

    void agregar(JComponent componente) { UI.fila(campos, componente, campos.getComponentCount() == 0 ? 0 : 10); }

    JTextField texto(String etiqueta, String valor) {
        JTextField campo = new JTextField(valor == null ? "" : valor);
        agregar(UI.campo(etiqueta, campo));
        return campo;
    }

    JPasswordField clave(String etiqueta) {
        JPasswordField campo = new JPasswordField();
        agregar(UI.campo(etiqueta, campo));
        return campo;
    }

    JTextArea area(String etiqueta, String valor, int filas) {
        JTextArea campo = new JTextArea(valor, filas, 25);
        campo.setFont(UI.FONT);
        campo.setLineWrap(true);
        campo.setWrapStyleWord(true);
        campo.setBorder(UI.margen(6, 9, 6, 9));
        JScrollPane scroll = new JScrollPane(campo);
        scroll.setBorder(BorderFactory.createLineBorder(UI.LINEA));
        campo.getAccessibleContext().setAccessibleName(etiqueta);
        agregar(AdminUI.etiqueta(etiqueta, scroll));
        return campo;
    }

    boolean mostrar(String accion, AdminUI.Accion guardar) {
        JButton aceptar = AdminUI.boton(this, accion, true, () -> {
            guardar.ejecutar();
            guardado = true;
            dispose();
        });
        botones.add(aceptar);
        getRootPane().setDefaultButton(aceptar);
        setVisible(true);
        return guardado;
    }
}
