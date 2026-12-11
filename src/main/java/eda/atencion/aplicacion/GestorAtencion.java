package eda.atencion.aplicacion;

import eda.atencion.datos.RepositorioEstado;
import eda.atencion.datos.RepositorioEstado.Estado;
import eda.atencion.dominio.Dependencia;
import eda.atencion.dominio.Estudiante;
import eda.atencion.dominio.MovimientoSolicitud;
import eda.atencion.dominio.Solicitud;
import eda.atencion.estructuras.ListaDoble;
import eda.atencion.estructuras.Registro;
import eda.atencion.estructuras.Registro.Metodo;
import java.io.IOException;
import java.util.Arrays;
import java.util.Comparator;
import java.util.Locale;

/** Valida las operaciones que invocan las pantallas y conserva el estado local. */
public final class GestorAtencion {
    public static final int CAPACIDAD_FIJA = 64;
    private final RepositorioEstado repositorio;
    private Registro<Estudiante, String> estudiantes;
    private final GestorSolicitudes solicitudes;
    private boolean arregloRedimensionable;

    public GestorAtencion(RepositorioEstado repositorio) throws IOException {
        this.repositorio = repositorio;
        Estado estado = repositorio.cargar();
        try {
            cargarEstudiantes(estado.estudiantes(), true);
            for (MovimientoSolicitud movimiento : estado.movimientos()) {
                String codigo = movimiento.solicitud().codigoEstudiante();
                if (estudiantes.buscar(codigo, Metodo.HASH) == null) {
                    throw new IllegalArgumentException("La solicitud apunta a un estudiante sin registro.");
                }
            }
            solicitudes = new GestorSolicitudes(repositorio, estado.movimientos());
        } catch (IllegalArgumentException error) {
            throw new IOException("El archivo tiene referencias o claves inválidas. " + error.getMessage(), error);
        }
    }

    /** Permite probar ambos arreglos sobre el mismo conjunto de registros. */
    public void cambiarModo(boolean dinamico) {
        if (!dinamico && (estudiantes.listar().length > CAPACIDAD_FIJA || solicitudes.cantidad() > CAPACIDAD_FIJA)) {
            throw new IllegalArgumentException("Algún registro supera la capacidad fija de 64.");
        }
        cargarEstudiantes(estudiantes.listar(), dinamico);
    }

    public boolean usaArregloRedimensionable() {
        return arregloRedimensionable;
    }

    private void cargarEstudiantes(Estudiante[] datos, boolean dinamico) {
        Registro<Estudiante, String> registroEstudiantes = new Registro<>(
                CAPACIDAD_FIJA, dinamico, Estudiante::codigo, Estudiante[]::new);
        for (Estudiante estudiante : datos) {
            registroEstudiantes.insertar(estudiante);
        }
        estudiantes = registroEstudiantes;
        arregloRedimensionable = dinamico;
    }

    /** Confirma el alta en memoria después de guardar el cambio completo. */
    public Estudiante registrarEstudiante(String codigo, String nombre, String carrera) throws IOException {
        String codigoEstudiante = normalizarCodigo(codigo);
        if (estudiantes.buscar(codigoEstudiante, Metodo.HASH) != null) {
            throw new IllegalArgumentException("Ya existe un estudiante con ese código.");
        }
        String nombreValidado = obligatorio(nombre, "nombre", 100);
        String carreraValidada = obligatorio(carrera, "carrera", 100);
        if (!estudiantes.admiteOtro()) {
            throw new IllegalStateException("El registro fijo está lleno.");
        }

        Estudiante nuevo = new Estudiante(codigoEstudiante, nombreValidado, carreraValidada);
        Estudiante[] estudiantesActualizados = agregarACopia(estudiantes.listar(), nuevo);
        repositorio.guardarEstudiantes(estudiantesActualizados);
        estudiantes.insertar(nuevo);
        return nuevo;
    }

    /** El estudiante elige la dependencia. La solicitud se crea pendiente y normal. */
    public Solicitud registrarSolicitud(String codigo, Dependencia dependencia,
                                         String descripcion) throws IOException {
        String codigoEstudiante = normalizarCodigo(codigo);
        if (estudiantes.buscar(codigoEstudiante, Metodo.HASH) == null) {
            throw new IllegalArgumentException("El código del estudiante no está registrado.");
        }
        if (dependencia == null) {
            throw new IllegalArgumentException("Selecciona una dependencia.");
        }
        if (!arregloRedimensionable && solicitudes.cantidad() >= CAPACIDAD_FIJA) {
            throw new IllegalStateException("El registro fijo está lleno.");
        }
        String descripcionValidada = obligatorio(descripcion, "descripción", 500);
        return solicitudes.registrar(codigoEstudiante, dependencia, descripcionValidada);
    }

    Solicitud modificarDescripcion(Solicitud solicitud, String descripcion) throws IOException {
        return solicitudes.modificarDescripcion(solicitud, obligatorio(descripcion, "descripción", 500));
    }

    void retirarSolicitud(Solicitud solicitud) throws IOException {
        solicitudes.retirar(solicitud);
    }

    ListaDoble.Cursor<MovimientoSolicitud> historialSolicitud(String numero) {
        return solicitudes.historial(leerIdSolicitud(numero));
    }

    public Estudiante buscarEstudiante(String codigo, Metodo metodo) {
        return estudiantes.buscar(normalizarCodigo(codigo), metodo);
    }

    public Solicitud buscarSolicitud(String numero, Metodo metodo) {
        return solicitudes.buscar(leerIdSolicitud(numero), metodo);
    }

    private static long leerIdSolicitud(String numero) {
        String clave = obligatorio(numero, "identificador", 24).toUpperCase(Locale.ROOT);
        if (clave.startsWith("S")) {
            clave = clave.substring(1);
        }
        long id;
        try {
            id = Long.parseLong(clave);
        } catch (NumberFormatException error) {
            throw new IllegalArgumentException("Escribe un identificador como S1.");
        }
        if (id <= 0) {
            throw new IllegalArgumentException("El identificador debe ser positivo.");
        }
        return id;
    }

    public Estudiante[] estudiantes() { return estudiantes.listar(); }

    public Solicitud[] solicitudes() { return solicitudes.listar(); }

    public Estudiante[] estudiantesOrdenados(Comparator<Estudiante> criterio) {
        return estudiantes.listarOrdenado(criterio);
    }

    public Solicitud[] solicitudesOrdenadas(Comparator<Solicitud> criterio) {
        return solicitudes.listarOrdenadas(criterio);
    }

    public int capacidadEstudiantes() { return estudiantes.capacidad(); }

    private static String normalizarCodigo(String codigo) {
        String id = obligatorio(codigo, "código", 24).toUpperCase(Locale.ROOT);
        if (!id.matches("[A-Z0-9][A-Z0-9-]{0,23}")) {
            throw new IllegalArgumentException("El código admite letras, números y guiones.");
        }
        return id;
    }

    private static String obligatorio(String texto, String campo, int limite) {
        String limpio = texto == null ? "" : texto.strip();
        if (limpio.isEmpty() || limpio.length() > limite) {
            throw new IllegalArgumentException("Completa el campo " + campo + " (máximo " + limite + " caracteres).");
        }
        return limpio;
    }

    private static <TipoElemento> TipoElemento[] agregarACopia(TipoElemento[] datos, TipoElemento nuevo) {
        TipoElemento[] copia = Arrays.copyOf(datos, datos.length + 1);
        copia[datos.length] = nuevo;
        return copia;
    }
}
