package eda.atencion.datos;

import eda.atencion.dominio.Dependencia;
import eda.atencion.dominio.Estudiante;
import eda.atencion.dominio.Solicitud;
import java.io.IOException;
import java.nio.file.Path;
import java.time.LocalDateTime;

/** Persiste estudiantes y solicitudes en dos archivos CSV dentro de la carpeta indicada. */
public final class RepositorioArchivos implements RepositorioEstado {
    private static final String[] CAMPOS_ESTUDIANTE = {"codigo", "nombre", "carrera"};
    private static final String[] CAMPOS_SOLICITUD = {
        "id", "codigo_estudiante", "dependencia", "descripcion", "prioridad",
        "estado", "fecha_registro", "orden_entrada_cola"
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
        Solicitud[] solicitudes = ArchivoCsv.leer(archivoSolicitudes, CAMPOS_SOLICITUD, Solicitud[]::new,
                fila -> new Solicitud(Long.parseLong(fila[0]), fila[1], Dependencia.valueOf(fila[2]), fila[3],
                    Solicitud.Prioridad.valueOf(fila[4]), Solicitud.Estado.valueOf(fila[5]),
                    LocalDateTime.parse(fila[6]), Long.parseLong(fila[7])));
        return new Estado(estudiantes, solicitudes);
    }

    @Override public void guardarEstudiantes(Estudiante[] estudiantes) throws IOException {
        ArchivoCsv.guardar(archivoEstudiantes, CAMPOS_ESTUDIANTE, estudiantes,
                estudiante -> new String[]{estudiante.codigo(), estudiante.nombre(), estudiante.carrera()});
    }

    @Override public void guardarSolicitudes(Solicitud[] solicitudes) throws IOException {
        ArchivoCsv.guardar(archivoSolicitudes, CAMPOS_SOLICITUD, solicitudes,
                solicitud -> new String[]{
                    Long.toString(solicitud.id()), solicitud.codigoEstudiante(), solicitud.dependencia().name(),
                    solicitud.descripcion(), solicitud.prioridad().name(), solicitud.estado().name(),
                    solicitud.fechaRegistro().toString(), Long.toString(solicitud.ordenEntradaCola())
                });
    }
}
