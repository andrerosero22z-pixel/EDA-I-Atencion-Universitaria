package eda.atencion.dominio;

/** Una cuenta pertenece a un estudiante o a un encargado de una dependencia. */
public record CuentaAcceso(String usuario, Rol rol, String codigoEstudiante,
                           Dependencia dependencia, String sal, String hash) {
    public enum Rol { ESTUDIANTE, ENCARGADO }

    public CuentaAcceso {
        boolean estudianteValido = rol == Rol.ESTUDIANTE && !codigoEstudiante.isBlank() && dependencia == null;
        boolean encargadoValido = rol == Rol.ENCARGADO && codigoEstudiante.isBlank() && dependencia != null;
        if (!estudianteValido && !encargadoValido) {
            throw new IllegalArgumentException("La cuenta debe tener un estudiante o una dependencia según su rol.");
        }
    }
}
