package eda.atencion;

import eda.atencion.aplicacion.GestorAcceso;
import eda.atencion.aplicacion.GestorAtencion;
import eda.atencion.aplicacion.SesionAtencion;
import eda.atencion.datos.RepositorioArchivos;
import eda.atencion.datos.RepositorioCuentas;
import eda.atencion.datos.RepositorioEstado;
import eda.atencion.dominio.Dependencia;
import eda.atencion.dominio.Estudiante;
import eda.atencion.dominio.MovimientoSolicitud;
import eda.atencion.dominio.MovimientoSolicitud.Accion;
import eda.atencion.dominio.Solicitud;
import eda.atencion.estructuras.ListaSimple;
import eda.atencion.estructuras.Registro.Metodo;
import java.io.IOException;
import java.nio.file.Files;
import java.nio.file.Path;
import org.junit.Rule;
import org.junit.Test;
import org.junit.rules.TemporaryFolder;
import static org.junit.Assert.*;

public class SemanaTresTest {
    @Rule public TemporaryFolder temporal = new TemporaryFolder();

    @Test public void laListaSimpleMantieneSusEnlacesAlModificarYEliminar() {
        ListaSimple<String> lista = new ListaSimple<>();
        assertFalse(lista.eliminar("A"::equals));
        lista.agregar("A");
        lista.agregar("B");
        lista.agregar("C");
        assertTrue(lista.modificar("B"::equals, "b"));
        assertTrue(lista.eliminar("A"::equals));
        assertTrue(lista.eliminar("C"::equals));
        lista.agregar("D");
        assertArrayEquals(new String[] {"b", "D"}, lista.copiar(String[]::new));
        assertEquals("b", lista.buscar("b"::equals));
        assertTrue(lista.eliminar("b"::equals));
        assertTrue(lista.eliminar("D"::equals));
        lista.agregar("E");
        assertArrayEquals(new String[] {"E"}, lista.copiar(String[]::new));
    }

    @Test public void seImportanLosCsvPreviosYSeRecuperaElHistorialEnAmbosSentidos() throws Exception {
        Path carpeta = temporal.newFolder().toPath();
        Files.writeString(carpeta.resolve("estudiantes.csv"), "codigo,nombre,carrera\nE20,Juan,Matemática\n");
        Files.writeString(carpeta.resolve("solicitudes.csv"),
                "\uFEFFid,codigo_estudiante,dependencia,descripcion,prioridad,estado,fecha_registro,orden_entrada_cola\n"
                        + "9,E20,BIBLIOTECA,Descripción inicial,NORMAL,PENDIENTE,2026-12-01T09:00,9\n");
        GestorAcceso acceso = abrir(carpeta);
        char[] clave = "ClaveDePrueba123".toCharArray();
        SesionAtencion biblioteca = acceso.configurarEncargado("biblioteca", clave, Dependencia.BIBLIOTECA);
        biblioteca.crearCuentaEstudiante("E20", "juan.e20", clave);
        SesionAtencion estudiante = acceso.iniciarSesion("juan.e20", clave);
        assertEquals(0, estudiante.buscarSolicitud("S9", Metodo.HASH).ventanilla());
        assertThrows(IllegalStateException.class, () -> estudiante.modificarDescripcion("S9", "Cambio"));

        biblioteca.modificarDescripcion("S9", "Descripción editada");
        for (Metodo metodo : Metodo.values()) {
            assertEquals("Descripción editada", estudiante.buscarSolicitud("S9", metodo).descripcion());
        }
        biblioteca.retirarSolicitud("S9");
        for (Metodo metodo : Metodo.values()) {
            assertNull(estudiante.buscarSolicitud("S9", metodo));
        }
        assertEquals(0, biblioteca.solicitudes().length);

        GestorAcceso reabierto = abrir(carpeta);
        SesionAtencion juan = reabierto.iniciarSesion("juan.e20", clave);
        var historial = juan.historialSolicitud("S9");
        assertFalse(historial.tieneAnterior());
        assertEquals(Accion.REGISTRADA, historial.actual().accion());
        assertEquals("Descripción inicial", historial.actual().solicitud().descripcion());
        historial.siguiente();
        assertEquals(Accion.MODIFICADA, historial.actual().accion());
        assertEquals("Descripción editada", historial.actual().solicitud().descripcion());
        historial.siguiente();
        assertEquals(Accion.RETIRADA, historial.actual().accion());
        assertEquals(Solicitud.Estado.CANCELADA, historial.actual().solicitud().estado());
        assertFalse(historial.tieneSiguiente());
        historial.anterior();
        assertEquals(Accion.MODIFICADA, historial.actual().accion());
        assertNull(juan.buscarSolicitud("S9", Metodo.LINEAL));
        Solicitud siguiente = juan.registrarSolicitud(Dependencia.BIBLIOTECA, "Otro pedido");
        assertEquals("S10", siguiente.numero());
        assertEquals(1, siguiente.ventanilla());
    }

    @Test public void cadaDependenciaGiraEnSuPropiaListaYRetomaLaRotacion() throws Exception {
        Path carpeta = temporal.newFolder().toPath();
        GestorAtencion gestor = new GestorAtencion(new RepositorioArchivos(carpeta));
        gestor.registrarEstudiante("E20", "Juan", "Matemática");
        assertEquals(1, gestor.registrarSolicitud("E20", Dependencia.BIBLIOTECA, "Primera").ventanilla());
        Solicitud secretaria = gestor.registrarSolicitud("E20", Dependencia.SECRETARIA, "Certificado");
        assertEquals(1, secretaria.ventanilla());
        assertEquals(2, gestor.registrarSolicitud("E20", Dependencia.BIBLIOTECA, "Segunda").ventanilla());

        GestorAcceso acceso = abrir(carpeta);
        char[] clave = "ClaveDePrueba123".toCharArray();
        SesionAtencion biblioteca = acceso.configurarEncargado("biblioteca", clave, Dependencia.BIBLIOTECA);
        biblioteca.crearCuentaEstudiante("E20", "juan.e20", clave);
        SesionAtencion juan = acceso.iniciarSesion("juan.e20", clave);
        assertThrows(IllegalArgumentException.class, () -> biblioteca.retirarSolicitud(secretaria.numero()));
        assertThrows(IllegalArgumentException.class, () -> biblioteca.historialSolicitud(secretaria.numero()));
        assertEquals(3, juan.registrarSolicitud(Dependencia.BIBLIOTECA, "Tercera").ventanilla());
        assertEquals(1, juan.registrarSolicitud(Dependencia.BIBLIOTECA, "Cuarta").ventanilla());
        assertEquals(2, juan.registrarSolicitud(Dependencia.SECRETARIA, "Otro certificado").ventanilla());
    }

    @Test public void unFalloDeGuardadoConservaListaHistorialYVentanilla() throws Exception {
        RepositorioArchivos archivos = new RepositorioArchivos(temporal.newFolder().toPath());
        RepositorioEstado fallaPrimeraSolicitud = new RepositorioEstado() {
            private boolean primerIntento = true;

            @Override public Estado cargar() throws IOException {
                return archivos.cargar();
            }

            @Override public void guardarEstudiantes(Estudiante[] estudiantes) throws IOException {
                archivos.guardarEstudiantes(estudiantes);
            }

            @Override public void guardarMovimientos(MovimientoSolicitud[] movimientos) throws IOException {
                if (primerIntento) {
                    primerIntento = false;
                    throw new IOException("Fallo de guardado simulado.");
                }
                archivos.guardarMovimientos(movimientos);
            }
        };
        GestorAtencion gestor = new GestorAtencion(fallaPrimeraSolicitud);
        gestor.registrarEstudiante("E20", "Juan", "Matemática");
        assertThrows(IOException.class, () -> gestor.registrarSolicitud("E20", Dependencia.BIBLIOTECA, "Pedido"));
        assertNull(gestor.buscarSolicitud("S1", Metodo.HASH));
        Solicitud confirmada = gestor.registrarSolicitud("E20", Dependencia.BIBLIOTECA, "Pedido");
        assertEquals("S1", confirmada.numero());
        assertEquals(1, confirmada.ventanilla());
        assertEquals(1, archivos.cargar().movimientos().length);
    }

    private static GestorAcceso abrir(Path carpeta) throws IOException {
        GestorAtencion atencion = new GestorAtencion(new RepositorioArchivos(carpeta));
        return new GestorAcceso(new RepositorioCuentas(carpeta), atencion);
    }
}
