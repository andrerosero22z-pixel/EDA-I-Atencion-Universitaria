package eda.atencion.datos;

import eda.atencion.dominio.CuentaAcceso;
import eda.atencion.dominio.CuentaAcceso.Rol;
import eda.atencion.dominio.Dependencia;
import java.io.IOException;
import java.nio.file.Path;

/** Guarda los datos de acceso en un CSV separado de los registros académicos. */
public final class RepositorioCuentas {
    private static final String[] COLUMNAS = {"usuario", "rol", "codigo_estudiante", "dependencia", "sal", "hash"};
    private final Path archivo;

    public RepositorioCuentas(Path carpeta) {
        archivo = carpeta.toAbsolutePath().resolve("usuarios.csv");
    }

    public CuentaAcceso[] cargar() throws IOException {
        return ArchivoCsv.leer(archivo, COLUMNAS, CuentaAcceso[]::new, fila -> {
            Dependencia dependencia = fila[3].isEmpty() ? null : Dependencia.valueOf(fila[3]);
            return new CuentaAcceso(fila[0], Rol.valueOf(fila[1]), fila[2], dependencia, fila[4], fila[5]);
        });
    }

    public void guardar(CuentaAcceso[] cuentas) throws IOException {
        ArchivoCsv.guardar(archivo, COLUMNAS, cuentas, cuenta -> new String[] {
            cuenta.usuario(), cuenta.rol().name(), cuenta.codigoEstudiante(),
            cuenta.dependencia() == null ? "" : cuenta.dependencia().name(), cuenta.sal(), cuenta.hash()
        });
    }
}
