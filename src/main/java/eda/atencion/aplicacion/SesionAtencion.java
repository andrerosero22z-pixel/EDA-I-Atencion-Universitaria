package eda.atencion.aplicacion;

import eda.atencion.dominio.CuentaAcceso;
import eda.atencion.dominio.CuentaAcceso.Rol;
import eda.atencion.dominio.Dependencia;
import eda.atencion.dominio.Estudiante;
import eda.atencion.dominio.MovimientoSolicitud;
import eda.atencion.dominio.Solicitud;
import eda.atencion.estructuras.ListaDoble;
import eda.atencion.estructuras.Registro.Metodo;
import java.io.IOException;
import java.util.ArrayList;
import java.util.Comparator;

/** Aplica los permisos de la cuenta activa antes de usar el registro general. */
public final class SesionAtencion {
    private final CuentaAcceso cuenta;
    private final GestorAcceso acceso;
    private final GestorAtencion atencion;
    private boolean activa = true;

    SesionAtencion(CuentaAcceso cuenta, GestorAcceso acceso, GestorAtencion atencion) {
        this.cuenta = cuenta;
        this.acceso = acceso;
        this.atencion = atencion;
    }

    public String usuario() {
        return cuenta.usuario();
    }

    public boolean esEncargado() {
        return cuenta.rol() == Rol.ENCARGADO;
    }

    public String codigoEstudiante() {
        return cuenta.codigoEstudiante();
    }

    public Dependencia dependencia() {
        return cuenta.dependencia();
    }

    public void cerrar() {
        activa = false;
    }

    public Estudiante registrarEstudiante(String codigo, String nombre, String carrera) throws IOException {
        exigirEncargado();
        return atencion.registrarEstudiante(codigo, nombre, carrera);
    }

    public void crearCuentaEstudiante(String codigo, String usuario, char[] contrasena) throws IOException {
        exigirEncargado();
        acceso.crearCuentaEstudiante(codigo, usuario, contrasena);
    }

    public boolean puedeCrearEncargados() {
        return activa && acceso.esEncargadoInicial(cuenta);
    }

    public void crearCuentaEncargado(String usuario, char[] contrasena, Dependencia dependencia) throws IOException {
        exigirSesionActiva();
        if (!puedeCrearEncargados()) {
            throw new IllegalStateException("Solo la cuenta inicial puede crear accesos de encargado.");
        }
        acceso.guardarEncargado(usuario, contrasena, dependencia);
    }

    public Estudiante buscarEstudiante(String codigo, Metodo metodo) {
        exigirEncargado();
        return atencion.buscarEstudiante(codigo, metodo);
    }

    public Estudiante[] estudiantes() {
        exigirEncargado();
        return atencion.estudiantes();
    }

    public Estudiante[] estudiantesOrdenados(Comparator<Estudiante> orden) {
        exigirEncargado();
        return atencion.estudiantesOrdenados(orden);
    }

    public Solicitud registrarSolicitud(Dependencia dependencia, String descripcion) throws IOException {
        exigirSesionActiva();
        if (esEncargado()) {
            throw new IllegalStateException("Esta operación es para el estudiante titular.");
        }
        return atencion.registrarSolicitud(cuenta.codigoEstudiante(), dependencia, descripcion);
    }

    public Solicitud buscarSolicitud(String numero, Metodo metodo) {
        exigirSesionActiva();
        Solicitud solicitud = atencion.buscarSolicitud(numero, metodo);
        if (solicitud != null && puedeVer(solicitud)) {
            return solicitud;
        }
        return null;
    }

    public Solicitud[] solicitudes() {
        exigirSesionActiva();
        return filtrar(atencion.solicitudes());
    }

    public Solicitud modificarDescripcion(String numero, String descripcion) throws IOException {
        return atencion.modificarDescripcion(solicitudParaGestionar(numero), descripcion);
    }

    public void retirarSolicitud(String numero) throws IOException {
        atencion.retirarSolicitud(solicitudParaGestionar(numero));
    }

    public ListaDoble.Cursor<MovimientoSolicitud> historialSolicitud(String numero) {
        exigirSesionActiva();
        ListaDoble.Cursor<MovimientoSolicitud> historial = atencion.historialSolicitud(numero);
        if (historial != null && puedeVer(historial.actual().solicitud())) {
            return historial;
        }
        throw new IllegalArgumentException("No se encontró el historial de esa solicitud.");
    }

    private Solicitud solicitudParaGestionar(String numero) {
        exigirEncargado();
        Solicitud solicitud = buscarSolicitud(numero, Metodo.HASH);
        if (solicitud == null) {
            throw new IllegalArgumentException("No se encontró la solicitud en tu dependencia.");
        }
        if (solicitud.estado() != Solicitud.Estado.PENDIENTE) {
            throw new IllegalStateException("La operación requiere una solicitud pendiente.");
        }
        return solicitud;
    }

    public Solicitud[] solicitudesOrdenadas(Comparator<Solicitud> orden) {
        exigirSesionActiva();
        return filtrar(atencion.solicitudesOrdenadas(orden));
    }

    public void cambiarModo(boolean redimensionable) {
        exigirEncargado();
        atencion.cambiarModo(redimensionable);
    }

    public boolean usaArregloRedimensionable() {
        exigirEncargado();
        return atencion.usaArregloRedimensionable();
    }

    public int capacidadEstudiantes() {
        exigirEncargado();
        return atencion.capacidadEstudiantes();
    }

    private Solicitud[] filtrar(Solicitud[] solicitudes) {
        ArrayList<Solicitud> visibles = new ArrayList<>();
        for (Solicitud solicitud : solicitudes) {
            if (puedeVer(solicitud)) {
                visibles.add(solicitud);
            }
        }
        return visibles.toArray(Solicitud[]::new);
    }

    private boolean puedeVer(Solicitud solicitud) {
        if (esEncargado()) {
            return solicitud.dependencia() == cuenta.dependencia();
        }
        return solicitud.codigoEstudiante().equals(cuenta.codigoEstudiante());
    }

    private void exigirEncargado() {
        exigirSesionActiva();
        if (!esEncargado()) {
            throw new IllegalStateException("Esta operación requiere una cuenta de encargado.");
        }
    }

    private void exigirSesionActiva() {
        if (!activa) {
            throw new IllegalStateException("La sesión está cerrada.");
        }
    }
}
