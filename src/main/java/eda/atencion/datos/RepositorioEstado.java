package eda.atencion.datos;

import eda.atencion.dominio.Estudiante;
import eda.atencion.dominio.MovimientoSolicitud;
import java.io.IOException;

/** Carga los estudiantes y los movimientos con los que se reconstruyen las solicitudes. */
public interface RepositorioEstado {
    record Estado(Estudiante[] estudiantes, MovimientoSolicitud[] movimientos) {}

    Estado cargar() throws IOException;

    void guardarEstudiantes(Estudiante[] estudiantes) throws IOException;

    void guardarMovimientos(MovimientoSolicitud[] movimientos) throws IOException;
}
