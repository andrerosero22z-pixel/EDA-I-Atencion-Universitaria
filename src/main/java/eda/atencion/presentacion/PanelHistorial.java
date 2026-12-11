package eda.atencion.presentacion;

import eda.atencion.aplicacion.SesionAtencion;
import eda.atencion.dominio.MovimientoSolicitud;
import eda.atencion.dominio.Solicitud;
import eda.atencion.estructuras.ListaDoble;
import java.awt.BorderLayout;
import java.awt.FlowLayout;
import java.time.format.DateTimeFormatter;
import javax.swing.BorderFactory;
import javax.swing.JButton;
import javax.swing.JLabel;
import javax.swing.JPanel;
import javax.swing.JScrollPane;
import javax.swing.JTextArea;
import javax.swing.JTextField;

/** Permite recorrer los eventos de una solicitud en ambas direcciones. */
final class PanelHistorial extends JPanel {
    private static final DateTimeFormatter FECHA = DateTimeFormatter.ofPattern("dd/MM/yyyy HH:mm:ss");
    private final SesionAtencion sesion;
    private final JTextField numero = new JTextField(10);
    private final JTextArea detalle = new JTextArea("Escribe el ID de la solicitud para consultar sus movimientos.");
    private final JButton anterior = new JButton("Anterior");
    private final JButton siguiente = new JButton("Siguiente");
    private ListaDoble.Cursor<MovimientoSolicitud> historial;

    PanelHistorial(SesionAtencion sesion) {
        super(new BorderLayout(0, 10));
        this.sesion = sesion;
        setBorder(BorderFactory.createEmptyBorder(15, 15, 15, 15));
        numero.setName("idHistorial");
        detalle.setName("detalleHistorial");
        detalle.setEditable(false);
        detalle.setLineWrap(true);
        detalle.setWrapStyleWord(true);
        detalle.setBorder(BorderFactory.createEmptyBorder(12, 12, 12, 12));

        JLabel etiqueta = new JLabel("Solicitud");
        etiqueta.setLabelFor(numero);
        JButton buscar = new JButton("Ver historial");
        buscar.setName("verHistorial");
        buscar.addActionListener(evento -> buscarHistorial());
        numero.addActionListener(evento -> buscarHistorial());
        anterior.setName("eventoAnterior");
        siguiente.setName("eventoSiguiente");
        anterior.setEnabled(false);
        siguiente.setEnabled(false);
        anterior.addActionListener(evento -> {
            historial.anterior();
            mostrarEvento();
        });
        siguiente.addActionListener(evento -> {
            historial.siguiente();
            mostrarEvento();
        });

        JPanel acciones = new JPanel(new FlowLayout(FlowLayout.LEADING));
        acciones.add(etiqueta);
        acciones.add(numero);
        acciones.add(buscar);
        acciones.add(anterior);
        acciones.add(siguiente);
        add(acciones, BorderLayout.NORTH);
        add(new JScrollPane(detalle), BorderLayout.CENTER);
    }

    private void buscarHistorial() {
        try {
            historial = sesion.historialSolicitud(numero.getText());
            mostrarEvento();
        } catch (IllegalArgumentException | IllegalStateException error) {
            historial = null;
            detalle.setText(error.getMessage());
            anterior.setEnabled(false);
            siguiente.setEnabled(false);
        }
    }

    private void mostrarEvento() {
        MovimientoSolicitud movimiento = historial.actual();
        Solicitud solicitud = movimiento.solicitud();
        detalle.setText(solicitud.numero() + "   ·   " + movimiento.accion() + "\n"
                + "Fecha del movimiento: " + FECHA.format(movimiento.fecha()) + "\n"
                + "Dependencia: " + solicitud.dependencia() + "\n"
                + "Estado: " + solicitud.estado() + "\n\n"
                + solicitud.descripcion());
        detalle.setCaretPosition(0);
        anterior.setEnabled(historial.tieneAnterior());
        siguiente.setEnabled(historial.tieneSiguiente());
    }
}
