package eda.atencion;

import eda.atencion.aplicacion.ComparadorEficiencia;
import eda.atencion.aplicacion.GestorAcceso;
import eda.atencion.aplicacion.GestorAtencion;
import eda.atencion.aplicacion.SesionAtencion;
import eda.atencion.datos.RepositorioArchivos;
import eda.atencion.datos.RepositorioCuentas;
import eda.atencion.datos.RepositorioEstado;
import eda.atencion.dominio.Dependencia;
import eda.atencion.dominio.Estudiante;
import eda.atencion.dominio.MovimientoSolicitud;
import eda.atencion.dominio.Solicitud;
import eda.atencion.estructuras.Arreglo;
import eda.atencion.estructuras.Registro.Metodo;
import eda.atencion.estructuras.TablaHash;
import eda.atencion.presentacion.PantallaAtencion;
import eda.atencion.presentacion.PantallaAcceso;
import java.awt.Component;
import java.awt.Container;
import java.io.IOException;
import java.nio.charset.StandardCharsets;
import java.nio.file.Files;
import java.nio.file.Path;
import java.util.Comparator;
import java.util.concurrent.atomic.AtomicReference;
import javax.swing.JButton;
import javax.swing.JComboBox;
import javax.swing.JPasswordField;
import javax.swing.JTable;
import javax.swing.JTextArea;
import javax.swing.JTextField;
import javax.swing.SwingUtilities;
import org.junit.Rule;
import org.junit.Test;
import org.junit.rules.TemporaryFolder;
import static org.junit.Assert.*;

public class SemanaDosTest {
    @Rule public TemporaryFolder temporal = new TemporaryFolder();

    @Test public void arregloFijoYRedimensionable() {
        Arreglo<String> fijo = new Arreglo<>(2, false);
        fijo.agregar("A");
        fijo.agregar("B");
        assertFalse(fijo.admiteOtro());
        assertThrows(IllegalStateException.class, () -> fijo.agregar("C"));
        Arreglo<String> variable = new Arreglo<>(2, true);
        variable.agregar("A");
        variable.agregar("B");
        variable.agregar("C");
        assertEquals(4, variable.capacidad());
        assertArrayEquals(new String[]{"A", "B", "C"}, variable.copiar(String[]::new));
    }

    @Test public void colisionesYRehash() {
        TablaHash<Integer, String> mapa = new TablaHash<>(5);
        mapa.insertar(0, "A");
        mapa.insertar(5, "B");
        mapa.insertar(10, "C");
        assertEquals("B", mapa.buscar(5));
        assertNull(mapa.buscar(15));
        mapa.insertar(15, "D"); // Obliga a ampliar y recalcular las posiciones.
        assertEquals("A", mapa.buscar(0));
        assertEquals("C", mapa.buscar(10));
        assertEquals("D", mapa.buscar(15));
    }

    @Test public void registroBusquedaOrdenYReapertura() throws Exception {
        Path carpeta = temporal.newFolder().toPath();
        var gestor = abrir(carpeta);
        gestor.cambiarModo(false);
        gestor.registrarEstudiante("E20", "Lucía Pérez", "Computación");
        gestor.registrarEstudiante("e03", "Ana Ñacato", "Matemática");
        assertThrows(IllegalArgumentException.class,
                () -> gestor.registrarEstudiante("E03", "Otra", "Computación"));
        assertThrows(IllegalArgumentException.class,
                () -> gestor.registrarSolicitud("E99", Dependencia.BIBLIOTECA, "Consulta"));
        Solicitud primera = gestor.registrarSolicitud("E03", Dependencia.BIBLIOTECA, "Renovar préstamo");
        gestor.registrarSolicitud("E20", Dependencia.LABORATORIOS, "Reservar equipo");
        assertEquals(Solicitud.Prioridad.NORMAL, primera.prioridad());
        assertEquals(Solicitud.Estado.PENDIENTE, primera.estado());
        for (Metodo metodo : Metodo.values()) {
            assertEquals("Ana Ñacato", gestor.buscarEstudiante("e03", metodo).nombre());
            assertEquals(primera, gestor.buscarSolicitud("S1", metodo));
            assertNull(gestor.buscarSolicitud("S99", metodo));
            assertNull(gestor.buscarEstudiante("E99", metodo));
        }
        assertEquals("E03", gestor.estudiantesOrdenados(Comparator.comparing(Estudiante::codigo))[0].codigo());
        assertEquals("E20", gestor.estudiantes()[0].codigo());
        gestor.registrarEstudiante("E01", "Eva Ruiz", "Física");
        assertNotNull(gestor.buscarEstudiante("E01", Metodo.BINARIA));
        var reabierto = abrir(carpeta);
        assertEquals(primera, reabierto.buscarSolicitud("1", Metodo.HASH));
        assertEquals("Ana Ñacato", reabierto.buscarEstudiante("E03", Metodo.BINARIA).nombre());
        assertEquals("S3", reabierto.registrarSolicitud("E03", Dependencia.SOPORTE, "Revisar acceso").numero());
    }

    @Test public void csvConComasComillasLineasYSinPerderAcentos() throws Exception {
        Path carpeta = temporal.newFolder().toPath();
        var gestor = abrir(carpeta);
        String nombre = "Ana Ñacato, Pérez";
        String descripcion = "Renovar «Álgebra, vol. 2»\nEl catálogo dice \"préstamo activo\".";
        gestor.registrarEstudiante("E01", nombre, "Computación");
        Solicitud guardada = gestor.registrarSolicitud("E01", Dependencia.BIBLIOTECA, descripcion);

        String estudiantes = Files.readString(carpeta.resolve("estudiantes.csv"), StandardCharsets.UTF_8);
        String solicitudes = Files.readString(carpeta.resolve("solicitudes.csv"), StandardCharsets.UTF_8);
        assertTrue(estudiantes.contains("\uFEFFcodigo,nombre,carrera"));
        assertTrue(estudiantes.contains("\"Ana Ñacato, Pérez\""));
        assertTrue(solicitudes.contains("\"\"préstamo activo\"\""));

        var reabierto = abrir(carpeta);
        assertEquals(nombre, reabierto.buscarEstudiante("E01", Metodo.HASH).nombre());
        assertEquals(guardada, reabierto.buscarSolicitud("S1", Metodo.BINARIA));
        assertEquals(descripcion, reabierto.buscarSolicitud("S1", Metodo.LINEAL).descripcion());
    }

    @Test public void resuelveOutDesdeElJarYDesdeNetBeans() throws Exception {
        Path proyecto = temporal.newFolder().toPath();
        Files.createFile(proyecto.resolve("pom.xml"));
        Path clases = Files.createDirectories(proyecto.resolve("target/classes"));
        Path jar = Files.createFile(proyecto.resolve("AtencionUniversitaria.jar"));
        Path jarCompilado = Files.createFile(proyecto.resolve("target/atencion-universitaria.jar"));
        assertEquals(proyecto.resolve("out"), Main.carpetaDeDatos(jar));
        assertEquals(proyecto.resolve("out"), Main.carpetaDeDatos(clases));
        assertEquals(proyecto.resolve("out"), Main.carpetaDeDatos(jarCompilado));
    }

    @Test public void elFalloDeGuardadoConservaLosDatosAnteriores() throws Exception {
        RepositorioEstado fallido = new RepositorioEstado() {
            @Override public Estado cargar() { return new Estado(new Estudiante[0], new MovimientoSolicitud[0]); }
            @Override public void guardarEstudiantes(Estudiante[] estudiantes) throws IOException {
                throw new IOException("Simulado");
            }
            @Override public void guardarMovimientos(MovimientoSolicitud[] movimientos) throws IOException {
                throw new IOException("Simulado");
            }
        };
        var gestor = new GestorAtencion(fallido);
        assertThrows(IOException.class, () -> gestor.registrarEstudiante("E01", "Ana", "Física"));
        assertEquals(0, gestor.estudiantes().length);
        assertNull(gestor.buscarEstudiante("E01", Metodo.HASH));
    }

    @Test public void flujoDeLaInterfazSwing() throws Exception {
        Path carpeta = temporal.newFolder().toPath();
        GestorAcceso acceso = new GestorAcceso(new RepositorioCuentas(carpeta), abrir(carpeta));
        SwingUtilities.invokeAndWait(() -> {
            AtomicReference<SesionAtencion> sesion = new AtomicReference<>();
            PantallaAcceso pantallaInicial = new PantallaAcceso(acceso, sesion::set);
            campo(pantallaInicial, "usuarioAcceso", JTextField.class).setText("biblioteca");
            campo(pantallaInicial, "contrasenaAcceso", JPasswordField.class).setText("Encargado123");
            campo(pantallaInicial, "entrar", JButton.class).doClick();
            assertTrue(sesion.get().esEncargado());

            var pantalla = new PantallaAtencion(sesion.get(), () -> sesion.set(null));
            campo(pantalla, "codigoEstudiante", JTextField.class).setText("E01");
            campo(pantalla, "nombreEstudiante", JTextField.class).setText("Ana Pérez");
            campo(pantalla, "carreraEstudiante", JTextField.class).setText("Computación");
            campo(pantalla, "registrarEstudiante", JButton.class).doClick();
            assertEquals(1, campo(pantalla, "tablaEstudiantes", JTable.class).getRowCount());
            campo(pantalla, "codigoCuenta", JTextField.class).setText("E01");
            campo(pantalla, "usuarioCuenta", JTextField.class).setText("ana.estudiante");
            campo(pantalla, "contrasenaCuenta", JPasswordField.class).setText("Estudiante123");
            campo(pantalla, "crearCuenta", JButton.class).doClick();
            campo(pantalla, "usuarioNuevoEncargado", JTextField.class).setText("secretaria");
            campo(pantalla, "contrasenaNuevoEncargado", JPasswordField.class).setText("Encargado123");
            campo(pantalla, "dependenciaNuevoEncargado", JComboBox.class).setSelectedItem(Dependencia.SECRETARIA);
            campo(pantalla, "crearEncargado", JButton.class).doClick();
            SesionAtencion secretaria = acceso.iniciarSesion("secretaria", "Encargado123".toCharArray());
            assertEquals(Dependencia.SECRETARIA, secretaria.dependencia());
            PantallaAtencion pantallaSecretaria = new PantallaAtencion(secretaria, () -> {});
            assertNull(buscar(pantallaSecretaria, "crearEncargado", JButton.class));
            campo(pantalla, "cerrarSesion", JButton.class).doClick();
            assertNull(sesion.get());

            PantallaAcceso login = new PantallaAcceso(acceso, sesion::set);
            campo(login, "usuarioAcceso", JTextField.class).setText("ana.estudiante");
            campo(login, "contrasenaAcceso", JPasswordField.class).setText("Estudiante123");
            campo(login, "entrar", JButton.class).doClick();
            assertEquals("E01", sesion.get().codigoEstudiante());
            pantalla = new PantallaAtencion(sesion.get(), () -> sesion.set(null));
            assertNull(buscar(pantalla, "codigoEstudiante", JTextField.class));
            campo(pantalla, "descripcionSolicitud", JTextArea.class).setText("Renovar préstamo");
            campo(pantalla, "registrarSolicitud", JButton.class).doClick();
            assertEquals("S1", campo(pantalla, "tablaSolicitudes", JTable.class).getValueAt(0, 0));
            campo(pantalla, "buscarSolicitud", JTextField.class).setText("S1");
            campo(pantalla, "consultarSolicitud", JButton.class).doClick();
            assertEquals(1, campo(pantalla, "tablaSolicitudes", JTable.class).getRowCount());
            campo(pantalla, "idHistorial", JTextField.class).setText("S1");
            campo(pantalla, "verHistorial", JButton.class).doClick();
            assertTrue(campo(pantalla, "detalleHistorial", JTextArea.class).getText().contains("REGISTRADA"));
        });
        assertNotNull(abrir(carpeta).buscarSolicitud("S1", Metodo.HASH));
    }

    @Test public void comparacionConTresTamanos() {
        String salida = ComparadorEficiencia.medir();
        assertTrue(salida.contains("100 registros"));
        assertTrue(salida.contains("1,000 registros"));
        assertTrue(salida.contains("10,000 registros"));
        assertTrue(salida.contains("Semana 3 · Listas enlazadas"));
    }

    private static GestorAtencion abrir(Path carpeta) throws IOException {
        return new GestorAtencion(new RepositorioArchivos(carpeta));
    }

    private static <T extends Component> T campo(Component raiz, String nombre, Class<T> tipo) {
        T encontrado = buscar(raiz, nombre, tipo);
        assertNotNull(nombre, encontrado);
        return encontrado;
    }

    private static <T extends Component> T buscar(Component raiz, String nombre, Class<T> tipo) {
        if (nombre.equals(raiz.getName()) && tipo.isInstance(raiz)) return tipo.cast(raiz);
        if (raiz instanceof Container contenedor) {
            for (Component hijo : contenedor.getComponents()) {
                T encontrado = buscar(hijo, nombre, tipo);
                if (encontrado != null) return encontrado;
            }
        }
        return null;
    }
}
