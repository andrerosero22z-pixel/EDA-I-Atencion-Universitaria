package eda.atencion.datos;

import eda.atencion.dominio.Dependencia;
import eda.atencion.dominio.Estudiante;
import eda.atencion.dominio.MovimientoSolicitud;
import eda.atencion.dominio.MovimientoSolicitud.Accion;
import eda.atencion.dominio.Solicitud;
import java.io.IOException;
import java.nio.file.Path;
import java.time.LocalDateTime;

/** Guarda en un mismo CSV cada versión de las solicitudes y su evento de historial. */
public final class RepositorioArchivos implements RepositorioEstado {
    private static final String[] CAMPOS_ESTUDIANTE = {"codigo", "nombre", "carrera"};
    private static final String[] CAMPOS_SOLICITUD_SEMANA_2 = {
        "id", "codigo_estudiante", "dependencia", "descripcion", "prioridad",
        "estado", "fecha_registro", "orden_entrada_cola"
    };
    private static final String[] CAMPOS_MOVIMIENTO = {
        "id", "codigo_estudiante", "dependencia", "descripcion", "prioridad",
        "estado", "fecha_registro", "orden_entrada_cola", "ventanilla", "accion", "fecha_accion"
    };
    private final Path archivoEstudiantes;
    private final Path archivoSolicitudes;

    public RepositorioArchivos(Path carpeta) {
        Path base = carpeta.toAbsolutePath();
        archivoEstudiantes = base.resolve("estudiantes.csv");
        archivoSolicitudes = base.resolve("solicitudes.csv");
    }

    @Override public Estado cargar() throws IOException {
        Estudiante[] estudiantes = ArchivoCsv.leer(archivoEstudiantes, CAMPOS_ESTUDIANTE, Estudiante[]::new,
                fila -> new Estudiante(fila[0], fila[1], fila[2]));
        return new Estado(estudiantes, cargarMovimientos());
    }

    private MovimientoSolicitud[] cargarMovimientos() throws IOException {
        if (ArchivoCsv.tieneEncabezado(archivoSolicitudes, CAMPOS_SOLICITUD_SEMANA_2)) {
            return ArchivoCsv.leer(archivoSolicitudes, CAMPOS_SOLICITUD_SEMANA_2, MovimientoSolicitud[]::new, fila -> {
                Solicitud solicitud = convertirSolicitud(fila, 0);
                return new MovimientoSolicitud(solicitud, Accion.REGISTRADA, solicitud.fechaRegistro());
            });
        }
        return ArchivoCsv.leer(archivoSolicitudes, CAMPOS_MOVIMIENTO, MovimientoSolicitud[]::new, fila -> {
            Solicitud solicitud = convertirSolicitud(fila, Integer.parseInt(fila[8]));
            return new MovimientoSolicitud(solicitud, Accion.valueOf(fila[9]), LocalDateTime.parse(fila[10]));
        });
    }

    private static Solicitud convertirSolicitud(String[] fila, int ventanilla) {
        return new Solicitud(Long.parseLong(fila[0]), fila[1], Dependencia.valueOf(fila[2]), fila[3],
                Solicitud.Prioridad.valueOf(fila[4]), Solicitud.Estado.valueOf(fila[5]),
                LocalDateTime.parse(fila[6]), Long.parseLong(fila[7]), ventanilla);
    }

    @Override public void guardarEstudiantes(Estudiante[] estudiantes) throws IOException {
        ArchivoCsv.guardar(archivoEstudiantes, CAMPOS_ESTUDIANTE, estudiantes,
                estudiante -> new String[]{estudiante.codigo(), estudiante.nombre(), estudiante.carrera()});
    }

    @Override public void guardarMovimientos(MovimientoSolicitud[] movimientos) throws IOException {
        ArchivoCsv.guardar(archivoSolicitudes, CAMPOS_MOVIMIENTO, movimientos, movimiento -> {
            Solicitud solicitud = movimiento.solicitud();
            return new String[]{
                Long.toString(solicitud.id()), solicitud.codigoEstudiante(), solicitud.dependencia().name(),
                solicitud.descripcion(), solicitud.prioridad().name(), solicitud.estado().name(),
                solicitud.fechaRegistro().toString(), Long.toString(solicitud.ordenEntradaCola()),
                Integer.toString(solicitud.ventanilla()), movimiento.accion().name(), movimiento.fecha().toString()
            };
        });
    }
}
