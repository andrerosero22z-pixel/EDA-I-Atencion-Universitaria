package eda.atencion;

import eda.atencion.aplicacion.GestorAcceso;
import eda.atencion.aplicacion.GestorAtencion;
import eda.atencion.aplicacion.SesionAtencion;
import eda.atencion.datos.RepositorioArchivos;
import eda.atencion.datos.RepositorioCuentas;
import eda.atencion.dominio.Dependencia;
import eda.atencion.dominio.Solicitud;
import eda.atencion.estructuras.Registro.Metodo;
import java.io.IOException;
import java.nio.file.Files;
import java.nio.file.Path;
import java.util.Comparator;
import org.junit.Rule;
import org.junit.Test;
import org.junit.rules.TemporaryFolder;
import static org.junit.Assert.*;

public class AccesoTest {
    @Rule public TemporaryFolder temporal = new TemporaryFolder();

    @Test public void lasCuentasPersistenYSeCompruebanLasContrasenas() throws Exception {
        Path carpeta = temporal.newFolder().toPath();
        // Simula un estudiante que ya estaba en el CSV de la versión anterior.
        new GestorAtencion(new RepositorioArchivos(carpeta)).registrarEstudiante("E20", "Juan", "Matemática");
        GestorAcceso acceso = abrir(carpeta);
        assertTrue(acceso.requiereConfiguracion());
        char[] clave = "ClaveDePrueba123".toCharArray();
        SesionAtencion encargado = acceso.configurarEncargado("biblioteca", clave, Dependencia.BIBLIOTECA);
        encargado.crearCuentaEstudiante("E20", "juan.e20", clave);
        assertThrows(IllegalArgumentException.class, () -> encargado.crearCuentaEstudiante("E20", "otro", clave));

        String csv = Files.readString(carpeta.resolve("usuarios.csv"));
        assertFalse(csv.contains("ClaveDePrueba123"));
        String[] filas = csv.split("\\R");
        assertEquals(3, filas.length);
        assertNotEquals(filas[1].split(",")[4], filas[2].split(",")[4]);
        assertNotEquals(filas[1].split(",")[5], filas[2].split(",")[5]);

        GestorAcceso reabierto = abrir(carpeta);
        assertFalse(reabierto.requiereConfiguracion());
        assertThrows(IllegalStateException.class,
                () -> reabierto.configurarEncargado("otro", clave, Dependencia.SOPORTE));
        assertThrows(IllegalArgumentException.class,
                () -> reabierto.iniciarSesion("juan.e20", "Contraseña errada".toCharArray()));
        assertEquals("E20", reabierto.iniciarSesion("JUAN.E20", clave).codigoEstudiante());
        assertEquals(Dependencia.BIBLIOTECA, reabierto.iniciarSesion("biblioteca", clave).dependencia());
    }

    @Test public void cadaSesionRespetaSuRolYElAlcanceDeLasSolicitudes() throws Exception {
        Path carpeta = temporal.newFolder().toPath();
        GestorAcceso acceso = abrir(carpeta);
        char[] clave = "ClaveDePrueba123".toCharArray();
        SesionAtencion encargado = acceso.configurarEncargado("biblioteca", clave, Dependencia.BIBLIOTECA);
        encargado.registrarEstudiante("E20", "Juan", "Matemática");
        encargado.registrarEstudiante("E30", "Ana", "Datos");
        encargado.crearCuentaEstudiante("E20", "juan.e20", clave);
        encargado.crearCuentaEstudiante("E30", "ana.e30", clave);
        SesionAtencion juan = acceso.iniciarSesion("juan.e20", clave);
        SesionAtencion ana = acceso.iniciarSesion("ana.e30", clave);

        Solicitud deJuan = juan.registrarSolicitud(Dependencia.BIBLIOTECA, "Renovar libro");
        Solicitud deAna = ana.registrarSolicitud(Dependencia.BIBLIOTECA, "Pedir un libro");
        Solicitud deSoporte = juan.registrarSolicitud(Dependencia.SOPORTE, "Recuperar cuenta del campus");
        assertEquals("E20", deJuan.codigoEstudiante());
        assertEquals(2, juan.solicitudesOrdenadas(Comparator.comparingLong(Solicitud::id)).length);
        assertEquals(1, ana.solicitudes().length);
        assertArrayEquals(new Solicitud[] {deJuan, deAna}, encargado.solicitudes());
        for (Metodo metodo : Metodo.values()) {
            assertNull(juan.buscarSolicitud(deAna.numero(), metodo));
            assertNull(encargado.buscarSolicitud(deSoporte.numero(), metodo));
            assertEquals(deJuan, encargado.buscarSolicitud(deJuan.numero(), metodo));
        }
        assertThrows(IllegalStateException.class, () -> juan.registrarEstudiante("E40", "Otro", "Datos"));
        assertThrows(IllegalStateException.class, () -> juan.crearCuentaEstudiante("E30", "otro", clave));
        assertThrows(IllegalStateException.class, () -> encargado.registrarSolicitud(Dependencia.BIBLIOTECA, "Otro"));
        juan.cerrar();
        assertThrows(IllegalStateException.class, juan::solicitudes);
        assertThrows(IllegalStateException.class, () -> juan.registrarSolicitud(Dependencia.BIBLIOTECA, "Otro"));
    }

    @Test public void soloLaCuentaInicialCreaEncargadosYElPermisoPersiste() throws Exception {
        Path carpeta = temporal.newFolder().toPath();
        char[] clave = "ClaveDePrueba123".toCharArray();
        GestorAcceso accesoOriginal = abrir(carpeta);
        SesionAtencion biblioteca = accesoOriginal.configurarEncargado("biblioteca", clave, Dependencia.BIBLIOTECA);
        biblioteca.registrarEstudiante("E20", "Juan", "Matemática");
        biblioteca.crearCuentaEstudiante("E20", "juan.e20", clave);

        GestorAcceso acceso = abrir(carpeta);
        biblioteca = acceso.iniciarSesion("biblioteca", clave);
        assertTrue(biblioteca.puedeCrearEncargados());
        biblioteca.crearCuentaEncargado("secretaria", clave, Dependencia.SECRETARIA);
        SesionAtencion cuentaInicial = biblioteca;
        assertThrows(IllegalArgumentException.class,
                () -> cuentaInicial.crearCuentaEncargado("secretaria", clave, Dependencia.SOPORTE));

        GestorAcceso reabierto = abrir(carpeta);
        SesionAtencion secretaria = reabierto.iniciarSesion("secretaria", clave);
        SesionAtencion estudiante = reabierto.iniciarSesion("juan.e20", clave);
        assertFalse(secretaria.puedeCrearEncargados());
        assertFalse(estudiante.puedeCrearEncargados());
        assertThrows(IllegalStateException.class,
                () -> secretaria.crearCuentaEncargado("soporte", clave, Dependencia.SOPORTE));
        assertThrows(IllegalStateException.class,
                () -> estudiante.crearCuentaEncargado("soporte", clave, Dependencia.SOPORTE));
        Solicitud pedidoBiblioteca = estudiante.registrarSolicitud(Dependencia.BIBLIOTECA, "Solicitar un libro");
        Solicitud pedidoSecretaria = estudiante.registrarSolicitud(Dependencia.SECRETARIA, "Solicitar certificado");
        assertNull(secretaria.buscarSolicitud(pedidoBiblioteca.numero(), Metodo.HASH));
        assertArrayEquals(new Solicitud[] {pedidoSecretaria}, secretaria.solicitudes());
        assertArrayEquals(new Solicitud[] {pedidoBiblioteca}, reabierto.iniciarSesion("biblioteca", clave).solicitudes());
    }

    private static GestorAcceso abrir(Path carpeta) throws IOException {
        GestorAtencion atencion = new GestorAtencion(new RepositorioArchivos(carpeta));
        return new GestorAcceso(new RepositorioCuentas(carpeta), atencion);
    }
}
