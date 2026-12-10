package eda.atencion;

import eda.atencion.aplicacion.GestorAcceso;
import eda.atencion.aplicacion.GestorAtencion;
import eda.atencion.datos.RepositorioArchivos;
import eda.atencion.datos.RepositorioCuentas;
import eda.atencion.presentacion.PantallaAcceso;
import eda.atencion.presentacion.PantallaAtencion;
import java.awt.Dimension;
import java.awt.event.WindowAdapter;
import java.awt.event.WindowEvent;
import java.io.IOException;
import java.net.URISyntaxException;
import java.nio.channels.FileChannel;
import java.nio.file.Files;
import java.nio.file.Path;
import java.nio.file.StandardOpenOption;
import javax.swing.JFrame;
import javax.swing.JOptionPane;
import javax.swing.SwingUtilities;
import javax.swing.UIManager;

/** Inicia la aplicación de escritorio con los CSV de la carpeta del proyecto. */
public final class Main {
    private Main() {}

    public static void main(String[] args) {
        Path carpeta = Path.of("out").toAbsolutePath();
        try {
            carpeta = args.length == 0 ? carpetaDeDatos(ubicacionDelPrograma())
                                       : Path.of(args[0]).toAbsolutePath().normalize();
            Files.createDirectories(carpeta);
            Path ruta = carpeta.toRealPath();
            FileChannel bloqueo = FileChannel.open(ruta.resolve(".atencion.lock"),
                    StandardOpenOption.CREATE, StandardOpenOption.WRITE);
            try {
                if (bloqueo.tryLock() == null) {
                    throw new IOException("Ya hay otra ventana usando estos registros.");
                }
                GestorAtencion gestor = new GestorAtencion(new RepositorioArchivos(ruta));
                GestorAcceso acceso = new GestorAcceso(new RepositorioCuentas(ruta), gestor);
                SwingUtilities.invokeLater(() -> abrir(acceso, bloqueo));
            } catch (IOException | RuntimeException error) {
                bloqueo.close();
                throw error;
            }
        } catch (IOException error) {
            String detalle = "No se pudieron abrir los archivos CSV.\n" + carpeta + "\n" + error.getMessage();
            System.err.println(detalle);
            if (!java.awt.GraphicsEnvironment.isHeadless()) {
                SwingUtilities.invokeLater(() -> JOptionPane.showMessageDialog(
                        null, detalle, "Atención universitaria", JOptionPane.ERROR_MESSAGE));
            }
        }
    }

    private static Path ubicacionDelPrograma() throws IOException {
        try {
            return Path.of(Main.class.getProtectionDomain().getCodeSource().getLocation().toURI());
        } catch (URISyntaxException error) {
            throw new IOException("No se encontró la carpeta del programa.", error);
        }
    }

    /** Desde NetBeans usa la raíz del proyecto. Desde el JAR usa la carpeta del ejecutable. */
    static Path carpetaDeDatos(Path ubicacion) {
        Path origen = ubicacion.toAbsolutePath().normalize();
        Path carpeta = Files.isDirectory(origen) ? origen : origen.getParent();
        if (carpeta.endsWith(Path.of("target", "classes"))) carpeta = carpeta.getParent();
        if (carpeta.endsWith("target") && Files.isRegularFile(carpeta.getParent().resolve("pom.xml"))) {
            carpeta = carpeta.getParent();
        }
        return carpeta.resolve("out");
    }

    private static void abrir(GestorAcceso acceso, FileChannel bloqueo) {
        try {
            UIManager.setLookAndFeel(UIManager.getSystemLookAndFeelClassName());
        } catch (ReflectiveOperationException | javax.swing.UnsupportedLookAndFeelException error) {
            System.err.println("Se usará la apariencia estándar de Swing.");
        }
        JFrame ventana = new JFrame("Atención universitaria");
        ventana.setDefaultCloseOperation(JFrame.DISPOSE_ON_CLOSE);
        ventana.addWindowListener(new WindowAdapter() {
            @Override public void windowClosed(WindowEvent evento) {
                try {
                    bloqueo.close();
                } catch (IOException error) {
                    System.err.println(error.getMessage());
                }
            }
        });
        mostrarAcceso(ventana, acceso);
        ventana.setMinimumSize(new Dimension(820, 590));
        ventana.setSize(1090, 720);
        ventana.setLocationRelativeTo(null);
        ventana.setVisible(true);
    }

    private static void mostrarAcceso(JFrame ventana, GestorAcceso acceso) {
        ventana.setContentPane(new PantallaAcceso(acceso, sesion -> {
            ventana.setContentPane(new PantallaAtencion(sesion, () -> mostrarAcceso(ventana, acceso)));
            ventana.revalidate();
            ventana.repaint();
        }));
        ventana.revalidate();
        ventana.repaint();
    }
}
