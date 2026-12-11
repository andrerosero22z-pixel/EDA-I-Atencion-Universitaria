package eda.atencion.dominio;

import java.time.LocalDateTime;

/** Guarda la versión resultante de la solicitud y el momento del cambio. */
public record MovimientoSolicitud(Solicitud solicitud, Accion accion, LocalDateTime fecha) {
    public enum Accion { REGISTRADA, MODIFICADA, RETIRADA }
}
