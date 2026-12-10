package eda.atencion.aplicacion;

import eda.atencion.datos.RepositorioEstado;
import eda.atencion.datos.RepositorioEstado.Estado;
import eda.atencion.dominio.Dependencia;
import eda.atencion.dominio.Estudiante;
import eda.atencion.dominio.Solicitud;
import eda.atencion.estructuras.Registro;
import eda.atencion.estructuras.Registro.Metodo;
import java.io.IOException;
import java.time.LocalDateTime;
import java.util.Arrays;
import java.util.Comparator;
import java.util.Locale;

/** Valida las operaciones que invocan las pantallas y conserva el estado local. */
public final class GestorAtencion {
    public static final int CAPACIDAD_FIJA = 64;
    private final RepositorioEstado repositorio;
    private Registro<Estudiante, String> estudiantes;
    private Registro<Solicitud, Long> solicitudes;
    private boolean arregloRedimensionable;
    private long ultimoId;
    private long ultimoTurno;

    public GestorAtencion(RepositorioEstado repositorio) throws IOException {
        this.repositorio = repositorio;
        Estado estado = repositorio.cargar();
        try {
            crearRegistros(estado, true);
        } catch (IllegalArgumentException error) {
            throw new IOException("El archivo tiene referencias o claves inválidas.", error);
        }
        for (Solicitud solicitud : estado.solicitudes()) {
            ultimoId = Math.max(ultimoId, solicitud.id());
            ultimoTurno = Math.max(ultimoTurno, solicitud.ordenEntradaCola());
        }
    }

    /** Permite probar ambos arreglos sobre el mismo conjunto de registros. */
    public void cambiarModo(boolean dinamico) {
        crearRegistros(new Estado(estudiantes.listar(), solicitudes.listar()), dinamico);
    }

    public boolean usaArregloRedimensionable() {
        return arregloRedimensionable;
    }

    private void crearRegistros(Estado estado, boolean dinamico) {
        if (!dinamico && (estado.estudiantes().length > CAPACIDAD_FIJA
                       || estado.solicitudes().length > CAPACIDAD_FIJA)) {
            throw new IllegalArgumentException("Algún registro supera la capacidad fija de 64.");
        }
        var registroEstudiantes = new Registro<Estudiante, String>(
                CAPACIDAD_FIJA, dinamico, Estudiante::codigo, Estudiante[]::new);
        var registroSolicitudes = new Registro<Solicitud, Long>(
                CAPACIDAD_FIJA, dinamico, Solicitud::id, Solicitud[]::new);
        for (Estudiante estudiante : estado.estudiantes()) {
            registroEstudiantes.insertar(estudiante);
        }
        for (Solicitud solicitud : estado.solicitudes()) {
            if (solicitud.id() <= 0 || solicitud.ordenEntradaCola() <= 0
                    || registroEstudiantes.buscar(solicitud.codigoEstudiante(), Metodo.HASH) == null) {
                throw new IllegalArgumentException("La solicitud tiene un identificador o estudiante inválido.");
            }
            registroSolicitudes.insertar(solicitud);
        }
        estudiantes = registroEstudiantes;
        solicitudes = registroSolicitudes;
        arregloRedimensionable = dinamico;
    }

    /** Confirma el alta en memoria después de guardar el cambio completo. */
    public Estudiante registrarEstudiante(String codigo, String nombre, String carrera) throws IOException {
        String id = normalizarCodigo(codigo);
        if (estudiantes.buscar(id, Metodo.HASH) != null) {
            throw new IllegalArgumentException("Ya existe un estudiante con ese código.");
        }
        Estudiante nuevo = new Estudiante(id, obligatorio(nombre, "nombre", 100),
                                              obligatorio(carrera, "carrera", 100));
        if (!estudiantes.admiteOtro()) throw new IllegalStateException("El registro fijo está lleno.");
        Estudiante[] estudiantesActualizados = agregarACopia(estudiantes.listar(), nuevo);
        repositorio.guardarEstudiantes(estudiantesActualizados);
        estudiantes.insertar(nuevo);
        return nuevo;
    }

    /** El estudiante elige la dependencia. La solicitud se crea pendiente y normal. */
    public Solicitud registrarSolicitud(String codigo, Dependencia dependencia,
                                         String descripcion) throws IOException {
        String idEstudiante = normalizarCodigo(codigo);
        if (estudiantes.buscar(idEstudiante, Metodo.HASH) == null) {
            throw new IllegalArgumentException("El código del estudiante no está registrado.");
        }
        if (dependencia == null) throw new IllegalArgumentException("Selecciona una dependencia.");
        if (!solicitudes.admiteOtro()) throw new IllegalStateException("El registro fijo está lleno.");
        Solicitud nueva = new Solicitud(Math.incrementExact(ultimoId), idEstudiante, dependencia,
                obligatorio(descripcion, "descripción", 500), Solicitud.Prioridad.NORMAL,
                Solicitud.Estado.PENDIENTE, LocalDateTime.now(), Math.incrementExact(ultimoTurno));
        Solicitud[] solicitudesActualizadas = agregarACopia(solicitudes.listar(), nueva);
        repositorio.guardarSolicitudes(solicitudesActualizadas);
        solicitudes.insertar(nueva);
        ultimoId = nueva.id();
        ultimoTurno = nueva.ordenEntradaCola();
        return nueva;
    }

    public Estudiante buscarEstudiante(String codigo, Metodo metodo) {
        return estudiantes.buscar(normalizarCodigo(codigo), metodo);
    }

    public Solicitud buscarSolicitud(String numero, Metodo metodo) {
        String clave = obligatorio(numero, "identificador", 24).toUpperCase(Locale.ROOT);
        if (clave.startsWith("S")) clave = clave.substring(1);
        try {
            long id = Long.parseLong(clave);
            if (id > 0) return solicitudes.buscar(id, metodo);
        } catch (NumberFormatException error) {
            throw new IllegalArgumentException("Escribe un identificador como S1.");
        }
        throw new IllegalArgumentException("El identificador debe ser positivo.");
    }

    public Estudiante[] estudiantes() { return estudiantes.listar(); }

    public Solicitud[] solicitudes() { return solicitudes.listar(); }

    public Estudiante[] estudiantesOrdenados(Comparator<Estudiante> criterio) {
        return estudiantes.listarOrdenado(criterio);
    }

    public Solicitud[] solicitudesOrdenadas(Comparator<Solicitud> criterio) {
        return solicitudes.listarOrdenado(criterio);
    }

    public int capacidadEstudiantes() { return estudiantes.capacidad(); }

    public int capacidadSolicitudes() { return solicitudes.capacidad(); }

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
