package eda.atencion.dominio;

import java.time.LocalDateTime;

/** Pedido universitario y los datos de su registro. */
public record Solicitud(long id, String codigoEstudiante, Dependencia dependencia,
                        String descripcion, Prioridad prioridad, Estado estado,
                        LocalDateTime fechaRegistro, long ordenEntradaCola, int ventanilla) {
    public enum Prioridad { NORMAL, ALTA }
    public enum Estado { PENDIENTE, ATENDIDA, CANCELADA }

    public String numero() {
        return "S" + id;
    }
}
