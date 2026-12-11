package eda.atencion.aplicacion;

import eda.atencion.datos.RepositorioEstado;
import eda.atencion.dominio.Dependencia;
import eda.atencion.dominio.MovimientoSolicitud;
import eda.atencion.dominio.MovimientoSolicitud.Accion;
import eda.atencion.dominio.Solicitud;
import eda.atencion.estructuras.Algoritmos;
import eda.atencion.estructuras.ListaCircular;
import eda.atencion.estructuras.ListaDoble;
import eda.atencion.estructuras.ListaSimple;
import eda.atencion.estructuras.Registro.Metodo;
import eda.atencion.estructuras.TablaHash;
import java.io.IOException;
import java.time.LocalDateTime;
import java.util.Arrays;
import java.util.Comparator;
import java.util.EnumMap;

/** Las solicitudes activas, el historial y las ventanillas usan las tres listas de Semana 3. */
final class GestorSolicitudes {
    private static final int VENTANILLAS_POR_DEPENDENCIA = 3;
    private final RepositorioEstado repositorio;
    private final ListaSimple<Solicitud> solicitudes = new ListaSimple<>();
    private final TablaHash<Long, Solicitud> indice = new TablaHash<>(17);
    private final TablaHash<Long, ListaDoble<MovimientoSolicitud>> historiales = new TablaHash<>(17);
    private final EnumMap<Dependencia, ListaCircular<Integer>> ventanillas = new EnumMap<>(Dependencia.class);
    private MovimientoSolicitud[] movimientosGuardados;
    private Solicitud[] copiaOrdenadaPorId;
    private long ultimoId;
    private long ultimoTurno;

    GestorSolicitudes(RepositorioEstado repositorio, MovimientoSolicitud[] movimientos) {
        this.repositorio = repositorio;
        for (Dependencia dependencia : Dependencia.values()) {
            ListaCircular<Integer> rotacion = new ListaCircular<>();
            for (int numero = 1; numero <= VENTANILLAS_POR_DEPENDENCIA; numero++) {
                rotacion.agregar(numero);
            }
            ventanillas.put(dependencia, rotacion);
        }
        for (MovimientoSolicitud movimiento : movimientos) {
            validarMovimiento(movimiento);
            aplicarMovimiento(movimiento);
        }
        movimientosGuardados = movimientos;
    }

    Solicitud registrar(String codigo, Dependencia dependencia, String descripcion) throws IOException {
        LocalDateTime fecha = LocalDateTime.now();
        int ventanilla = ventanillas.get(dependencia).actual();
        Solicitud nueva = new Solicitud(Math.incrementExact(ultimoId), codigo, dependencia, descripcion,
                Solicitud.Prioridad.NORMAL, Solicitud.Estado.PENDIENTE, fecha,
                Math.incrementExact(ultimoTurno), ventanilla);
        guardarMovimiento(new MovimientoSolicitud(nueva, Accion.REGISTRADA, fecha));
        return nueva;
    }

    Solicitud modificarDescripcion(Solicitud anterior, String descripcion) throws IOException {
        Solicitud actualizada = copiarSolicitud(anterior, descripcion, anterior.estado());
        guardarMovimiento(new MovimientoSolicitud(actualizada, Accion.MODIFICADA, LocalDateTime.now()));
        return actualizada;
    }

    void retirar(Solicitud anterior) throws IOException {
        Solicitud retirada = copiarSolicitud(anterior, anterior.descripcion(), Solicitud.Estado.CANCELADA);
        guardarMovimiento(new MovimientoSolicitud(retirada, Accion.RETIRADA, LocalDateTime.now()));
    }

    Solicitud buscar(long id, Metodo metodo) {
        return switch (metodo) {
            case LINEAL -> solicitudes.buscar(solicitud -> solicitud.id() == id);
            case BINARIA -> Algoritmos.binaria(ordenadasPorId(), id, Solicitud::id);
            case HASH -> indice.buscar(id);
        };
    }

    Solicitud[] listar() {
        return solicitudes.copiar(Solicitud[]::new);
    }

    Solicitud[] listarOrdenadas(Comparator<Solicitud> criterio) {
        Solicitud[] copia = listar();
        Algoritmos.ordenarMezcla(copia, criterio);
        return copia;
    }

    int cantidad() {
        return solicitudes.cantidad();
    }

    ListaDoble.Cursor<MovimientoSolicitud> historial(long id) {
        ListaDoble<MovimientoSolicitud> historial = historiales.buscar(id);
        return historial == null ? null : historial.desdePrimero();
    }

    private Solicitud[] ordenadasPorId() {
        if (copiaOrdenadaPorId == null) {
            copiaOrdenadaPorId = listarOrdenadas(Comparator.comparingLong(Solicitud::id));
        }
        return copiaOrdenadaPorId;
    }

    private void guardarMovimiento(MovimientoSolicitud movimiento) throws IOException {
        validarMovimiento(movimiento);
        MovimientoSolicitud[] copia = Arrays.copyOf(movimientosGuardados, movimientosGuardados.length + 1);
        copia[copia.length - 1] = movimiento;
        repositorio.guardarMovimientos(copia);
        aplicarMovimiento(movimiento);
        movimientosGuardados = copia;
    }

    private void validarMovimiento(MovimientoSolicitud movimiento) {
        Solicitud solicitud = movimiento.solicitud();
        long id = solicitud.id();
        if (id <= 0 || solicitud.ordenEntradaCola() <= 0) {
            throw new IllegalArgumentException("El identificador y el orden de la solicitud deben ser positivos.");
        }
        if (movimiento.accion() == Accion.REGISTRADA) {
            if (historiales.buscar(id) != null) {
                throw new IllegalArgumentException("Hay solicitudes con identificadores duplicados.");
            }
            int esperada = ventanillas.get(solicitud.dependencia()).actual();
            if (solicitud.ventanilla() != 0 && solicitud.ventanilla() != esperada) {
                throw new IllegalArgumentException("La ventanilla guardada no coincide con la rotación.");
            }
            return;
        }

        Solicitud anterior = indice.buscar(id);
        if (anterior == null || anterior.estado() != Solicitud.Estado.PENDIENTE) {
            throw new IllegalArgumentException("La operación requiere una solicitud pendiente.");
        }
        Solicitud esperada;
        if (movimiento.accion() == Accion.MODIFICADA) {
            esperada = copiarSolicitud(anterior, solicitud.descripcion(), anterior.estado());
        } else {
            esperada = copiarSolicitud(anterior, anterior.descripcion(), Solicitud.Estado.CANCELADA);
        }
        if (!esperada.equals(solicitud)) {
            throw new IllegalArgumentException("El movimiento contiene cambios fuera de la operación indicada.");
        }
    }

    private void aplicarMovimiento(MovimientoSolicitud movimiento) {
        Solicitud solicitud = movimiento.solicitud();
        long id = solicitud.id();
        switch (movimiento.accion()) {
            case REGISTRADA -> {
                solicitudes.agregar(solicitud);
                indice.insertar(id, solicitud);
                historiales.insertar(id, new ListaDoble<>());
                ultimoId = Math.max(ultimoId, id);
                ultimoTurno = Math.max(ultimoTurno, solicitud.ordenEntradaCola());
                // Las solicitudes de Semana 2 (ventanilla 0) no consumen un turno en la rotación.
                if (solicitud.ventanilla() != 0) {
                    ventanillas.get(solicitud.dependencia()).avanzar();
                }
            }
            case MODIFICADA -> {
                solicitudes.modificar(actual -> actual.id() == id, solicitud);
                indice.insertar(id, solicitud);
            }
            case RETIRADA -> {
                solicitudes.eliminar(actual -> actual.id() == id);
                indice.insertar(id, null);
            }
        }
        historiales.buscar(id).agregar(movimiento);
        copiaOrdenadaPorId = null;
    }

    private static Solicitud copiarSolicitud(Solicitud base, String descripcion, Solicitud.Estado estado) {
        return new Solicitud(base.id(), base.codigoEstudiante(), base.dependencia(), descripcion,
                base.prioridad(), estado, base.fechaRegistro(), base.ordenEntradaCola(), base.ventanilla());
    }
}
