package eda.atencion.presentacion;

import eda.atencion.aplicacion.GestorAcceso;
import eda.atencion.aplicacion.SesionAtencion;
import eda.atencion.dominio.Dependencia;
import java.awt.BorderLayout;
import java.awt.Color;
import java.awt.Font;
import java.awt.GridBagConstraints;
import java.awt.GridBagLayout;
import java.awt.Insets;
import java.io.IOException;
import java.util.Arrays;
import java.util.function.Consumer;
import javax.swing.BorderFactory;
import javax.swing.JButton;
import javax.swing.JComboBox;
import javax.swing.JComponent;
import javax.swing.JLabel;
import javax.swing.JPanel;
import javax.swing.JPasswordField;
import javax.swing.JTextField;

/** Formulario compartido por los dos roles. La primera vez configura al encargado. */
public final class PantallaAcceso extends JPanel {
    private final JTextField usuario = new JTextField(25);
    private final JPasswordField contrasena = new JPasswordField(25);
    private final JComboBox<Dependencia> dependencia = new JComboBox<>(Dependencia.values());
    private final JLabel mensaje = new JLabel(" ");

    public PantallaAcceso(GestorAcceso acceso, Consumer<SesionAtencion> alIngresar) {
        super(new BorderLayout());
        setBackground(new Color(242, 246, 243));

        JLabel titulo = new JLabel("Atención universitaria");
        titulo.setOpaque(true);
        titulo.setBackground(new Color(18, 60, 50));
        titulo.setForeground(Color.WHITE);
        titulo.setFont(titulo.getFont().deriveFont(Font.BOLD, 24f));
        titulo.setBorder(BorderFactory.createEmptyBorder(20, 28, 20, 28));
        add(titulo, BorderLayout.NORTH);

        boolean configurar = acceso.requiereConfiguracion();
        JPanel formulario = new JPanel(new GridBagLayout());
        formulario.setBackground(Color.WHITE);
        formulario.setBorder(BorderFactory.createCompoundBorder(
                BorderFactory.createLineBorder(new Color(199, 219, 209)),
                BorderFactory.createEmptyBorder(22, 26, 22, 26)));
        GridBagConstraints c = new GridBagConstraints();
        c.gridx = 0;
        c.gridy = 0;
        c.anchor = GridBagConstraints.WEST;
        c.fill = GridBagConstraints.HORIZONTAL;
        c.insets = new Insets(4, 0, 4, 0);

        JLabel encabezado = new JLabel(configurar ? "Configurar cuenta de encargado" : "Iniciar sesión");
        encabezado.setFont(encabezado.getFont().deriveFont(Font.BOLD, 20f));
        formulario.add(encabezado, c);
        c.gridy++;
        if (configurar) {
            formulario.add(new JLabel("Elige tu usuario y una contraseña de al menos 8 caracteres."), c);
            c.gridy++;
        }
        usuario.setName("usuarioAcceso");
        contrasena.setName("contrasenaAcceso");
        dependencia.setName("dependenciaEncargado");
        agregarCampo(formulario, c, "Usuario", usuario);
        agregarCampo(formulario, c, "Contraseña", contrasena);
        if (configurar) {
            agregarCampo(formulario, c, "Dependencia del encargado", dependencia);
        }

        JButton entrar = new JButton(configurar ? "Crear cuenta e ingresar" : "Ingresar");
        entrar.setName("entrar");
        entrar.addActionListener(evento -> ingresar(acceso, configurar, alIngresar));
        contrasena.addActionListener(evento -> entrar.doClick());
        formulario.add(entrar, c);
        c.gridy++;
        mensaje.setName("mensajeAcceso");
        mensaje.setForeground(new Color(143, 40, 33));
        formulario.add(mensaje, c);
        JPanel centro = new JPanel(new GridBagLayout());
        centro.setOpaque(false);
        centro.add(formulario);
        add(centro, BorderLayout.CENTER);
    }

    private void ingresar(GestorAcceso acceso, boolean configurar, Consumer<SesionAtencion> alIngresar) {
        char[] clave = contrasena.getPassword();
        try {
            SesionAtencion sesion;
            if (configurar) {
                sesion = acceso.configurarEncargado(usuario.getText(), clave, (Dependencia) dependencia.getSelectedItem());
            } else {
                sesion = acceso.iniciarSesion(usuario.getText(), clave);
            }
            alIngresar.accept(sesion);
        } catch (IOException | IllegalArgumentException | IllegalStateException error) {
            mensaje.setText(error.getMessage());
        } finally {
            Arrays.fill(clave, '\0');
            contrasena.setText("");
        }
    }

    private static void agregarCampo(JPanel formulario, GridBagConstraints c, String texto, JComponent campo) {
        JLabel etiqueta = new JLabel(texto);
        etiqueta.setLabelFor(campo);
        formulario.add(etiqueta, c);
        c.gridy++;
        formulario.add(campo, c);
        c.gridy++;
    }
}
