package eda.atencion.dominio;

/** Áreas de atención disponibles para el registro inicial. */
public enum Dependencia {
    BIBLIOTECA("Biblioteca"),
    SECRETARIA("Secretaría Académica"),
    BIENESTAR("Bienestar Estudiantil"),
    LABORATORIOS("Laboratorios"),
    SOPORTE("Soporte Tecnológico");

    private final String nombre;

    Dependencia(String nombre) {
        this.nombre = nombre;
    }

    @Override public String toString() {
        return nombre;
    }
}
