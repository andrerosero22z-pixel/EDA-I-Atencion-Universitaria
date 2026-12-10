package eda.atencion.datos;

import eda.atencion.dominio.Estudiante;
import eda.atencion.dominio.Solicitud;
import java.io.IOException;

/** Carga el registro y guarda por separado cada conjunto de datos. */
public interface RepositorioEstado {
    record Estado(Estudiante[] estudiantes, Solicitud[] solicitudes) {}

    Estado cargar() throws IOException;

    void guardarEstudiantes(Estudiante[] estudiantes) throws IOException;

    void guardarSolicitudes(Solicitud[] solicitudes) throws IOException;
}
