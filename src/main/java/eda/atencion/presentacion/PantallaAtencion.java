package eda.atencion.presentacion;

import eda.atencion.aplicacion.ComparadorEficiencia;
import eda.atencion.aplicacion.SesionAtencion;
import eda.atencion.dominio.Dependencia;
import eda.atencion.dominio.Estudiante;
import eda.atencion.dominio.Solicitud;
import eda.atencion.estructuras.Registro.Metodo;
import java.awt.BorderLayout;
import java.awt.Color;
import java.awt.Component;
import java.awt.Dimension;
import java.awt.FlowLayout;
import java.awt.Font;
import java.awt.GridBagConstraints;
import java.awt.GridBagLayout;
import java.awt.Insets;
import java.io.IOException;
import java.time.format.DateTimeFormatter;
import java.util.Arrays;
import java.util.Comparator;
import java.util.concurrent.ExecutionException;
import javax.swing.BorderFactory;
import javax.swing.Box;
import javax.swing.BoxLayout;
import javax.swing.JButton;
import javax.swing.JComboBox;
import javax.swing.JComponent;
import javax.swing.JLabel;
import javax.swing.JOptionPane;
import javax.swing.JPanel;
import javax.swing.JPasswordField;
import javax.swing.JScrollPane;
import javax.swing.JTabbedPane;
import javax.swing.JTable;
import javax.swing.JTextArea;
import javax.swing.JTextField;
import javax.swing.SwingWorker;
import javax.swing.table.DefaultTableModel;

/** Muestra los formularios disponibles para la cuenta que inició sesión. */
public final class PantallaAtencion extends JPanel {
    private static final Color TINTA = new Color(24, 43, 39);
    private static final Color ACENTO = new Color(23, 100, 73);
    private static final Color FONDO = new Color(242, 246, 243);
    private static final DateTimeFormatter FECHA = DateTimeFormatter.ofPattern("dd/MM/yyyy HH:mm");

    private final SesionAtencion sesion;
    private final JLabel estado = new JLabel("Listo");
    private final JTextField codigo = campo("codigoEstudiante", 13);
    private final JTextField nombre = campo("nombreEstudiante", 20);
    private final JTextField carrera = campo("carreraEstudiante", 18);
    private final JTextField claveEstudiante = campo("buscarEstudiante", 12);
    private final JTextField claveSolicitud = campo("buscarSolicitud", 12);
    private final JTextArea descripcion = new JTextArea(3, 45);
    private final JComboBox<Dependencia> dependencia = new JComboBox<>(Dependencia.values());
    private final JComboBox<Metodo> metodoEstudiante = new JComboBox<>(Metodo.values());
    private final JComboBox<Metodo> metodoSolicitud = new JComboBox<>(Metodo.values());
    private final DefaultTableModel estudiantes = modelo("Código", "Nombre", "Carrera");
    private final DefaultTableModel solicitudes = modelo(
            "Solicitud", "Estudiante", "Dependencia", "Descripción", "Prioridad", "Estado", "Fecha", "Ventanilla");
    private boolean pantallaActiva = true;

    public PantallaAtencion(SesionAtencion sesion, Runnable alCerrarSesion) {
        super(new BorderLayout());
        this.sesion = sesion;
        setBackground(FONDO);
        add(encabezado(alCerrarSesion), BorderLayout.NORTH);
        JTabbedPane pestanas = new JTabbedPane();
        if (sesion.esEncargado()) {
            pestanas.addTab("Estudiantes", panelEstudiantes());
            pestanas.addTab("Cuentas", panelCuentas());
            pestanas.addTab("Solicitudes", panelSolicitudes());
            pestanas.addTab("Historial", new PanelHistorial(sesion));
            pestanas.addTab("Evaluación", panelComparacion());
        } else {
            pestanas.addTab("Mis solicitudes", panelSolicitudes());
            pestanas.addTab("Historial", new PanelHistorial(sesion));
        }
        add(pestanas, BorderLayout.CENTER);
        estado.setName("estado");
        estado.setBorder(BorderFactory.createEmptyBorder(9, 22, 10, 22));
        add(estado, BorderLayout.SOUTH);
        actualizarTablas();
        informar("Registros cargados.");
    }

    private JPanel encabezado(Runnable alCerrarSesion) {
        JPanel panel = new JPanel(new BorderLayout(16, 0));
        panel.setBackground(new Color(18, 60, 50));
        panel.setBorder(BorderFactory.createEmptyBorder(14, 22, 14, 22));
        JLabel titulo = new JLabel("Atención universitaria");
        titulo.setForeground(Color.WHITE);
        titulo.setFont(titulo.getFont().deriveFont(Font.BOLD, 22f));
        String perfil = sesion.esEncargado()
                ? sesion.usuario() + " · Encargado de " + sesion.dependencia()
                : sesion.usuario() + " · Estudiante " + sesion.codigoEstudiante();
        JLabel identidad = new JLabel(perfil);
        identidad.setForeground(new Color(214, 233, 223));
        JPanel textos = new JPanel();
        textos.setLayout(new BoxLayout(textos, BoxLayout.Y_AXIS));
        textos.setOpaque(false);
        textos.add(titulo);
        textos.add(identidad);
        panel.add(textos, BorderLayout.WEST);

        JPanel acciones = new JPanel(new FlowLayout(FlowLayout.TRAILING, 9, 3));
        acciones.setOpaque(false);
        if (sesion.esEncargado()) {
            acciones.add(selectorArreglo());
        }
        JButton salir = boton("Cerrar sesión", "cerrarSesion", () -> {
            pantallaActiva = false;
            sesion.cerrar();
            alCerrarSesion.run();
        });
        acciones.add(salir);
        panel.add(acciones, BorderLayout.EAST);
        return panel;
    }

    private JComboBox<String> selectorArreglo() {
        JComboBox<String> modo = new JComboBox<>(new String[] {"Arreglo redimensionable", "Arreglo fijo (64)"});
        modo.setSelectedIndex(sesion.usaArregloRedimensionable() ? 0 : 1);
        modo.setName("modoAlmacenamiento");
        modo.getAccessibleContext().setAccessibleName("Modo de almacenamiento");
        modo.addActionListener(e -> {
            boolean dinamico = modo.getSelectedIndex() == 0;
            if (dinamico == sesion.usaArregloRedimensionable()) return;
            try {
                sesion.cambiarModo(dinamico);
                informar("Modo de almacenamiento actualizado.");
            } catch (IllegalArgumentException error) {
                modo.setSelectedIndex(sesion.usaArregloRedimensionable() ? 0 : 1);
                avisar(error.getMessage());
            }
        });
        return modo;
    }

    private JPanel panelEstudiantes() {
        JPanel superior = zonaSuperior("Registrar estudiante",
                "El encargado registra el código, el nombre y la carrera.");
        superior.add(fila(etiqueta("Código", codigo), codigo, etiqueta("Nombre", nombre), nombre,
                etiqueta("Carrera", carrera), carrera));
        superior.add(fila(boton("Registrar estudiante", "registrarEstudiante", this::registrarEstudiante)));
        superior.add(Box.createVerticalStrut(10));
        superior.add(fila(etiqueta("Buscar por código", claveEstudiante), claveEstudiante, metodoEstudiante,
                boton("Buscar", "consultarEstudiante", this::buscarEstudiante),
                boton("Ordenar por código", "ordenarEstudiantes", () -> {
                    mostrarEstudiantes(sesion.estudiantesOrdenados(Comparator.comparing(Estudiante::codigo)));
                    informar("Estudiantes ordenados por código mediante mezcla.");
                }),
                boton("Ver todos", "todosEstudiantes", () -> {
                    mostrarEstudiantes(sesion.estudiantes());
                    informar("Estudiantes en orden de registro.");
                })));
        return conTabla(superior, estudiantes, "tablaEstudiantes");
    }

    private void registrarEstudiante() throws IOException {
        Estudiante estudiante = sesion.registrarEstudiante(codigo.getText(), nombre.getText(), carrera.getText());
        codigo.setText("");
        nombre.setText("");
        carrera.setText("");
        actualizarTablas();
        informar("Estudiante " + estudiante.codigo() + " registrado y guardado.");
    }

    private void buscarEstudiante() {
        Metodo metodo = (Metodo) metodoEstudiante.getSelectedItem();
        Estudiante encontrado = sesion.buscarEstudiante(claveEstudiante.getText(), metodo);
        mostrarEstudiantes(encontrado == null ? new Estudiante[0] : new Estudiante[] {encontrado});
        informar(encontrado == null ? "No se encontró el código." : "Estudiante encontrado.");
    }

    private JPanel panelCuentas() {
        JPanel panel = new JPanel(new BorderLayout());
        panel.setBackground(FONDO);
        panel.setBorder(BorderFactory.createEmptyBorder(15, 15, 15, 15));
        JPanel formularios = new JPanel();
        formularios.setOpaque(false);
        formularios.setLayout(new BoxLayout(formularios, BoxLayout.Y_AXIS));
        formularios.add(formularioCuentaEstudiante());
        if (sesion.puedeCrearEncargados()) {
            formularios.add(Box.createVerticalStrut(20));
            formularios.add(formularioCuentaEncargado());
        }
        JScrollPane scroll = new JScrollPane(formularios);
        scroll.setBorder(BorderFactory.createEmptyBorder());
        scroll.getViewport().setBackground(FONDO);
        panel.add(scroll, BorderLayout.CENTER);
        return panel;
    }

    private JPanel formularioCuentaEstudiante() {
        JPanel formulario = zonaSuperior("Crear acceso de estudiante",
                "Registra al estudiante primero. Elige un usuario y una contraseña de al menos 8 caracteres.");
        JTextField codigoCuenta = campo("codigoCuenta", 13);
        JTextField usuario = campo("usuarioCuenta", 20);
        JPasswordField contrasena = new JPasswordField(20);
        contrasena.setName("contrasenaCuenta");
        formulario.add(fila(etiqueta("Código de estudiante", codigoCuenta), codigoCuenta));
        formulario.add(fila(etiqueta("Usuario", usuario), usuario));
        formulario.add(fila(etiqueta("Contraseña", contrasena), contrasena));
        formulario.add(fila(boton("Crear acceso", "crearCuenta", () -> {
            char[] clave = contrasena.getPassword();
            try {
                sesion.crearCuentaEstudiante(codigoCuenta.getText(), usuario.getText(), clave);
                informar("Cuenta de estudiante creada.");
                codigoCuenta.setText("");
                usuario.setText("");
            } finally {
                Arrays.fill(clave, '\0');
                contrasena.setText("");
            }
        })));
        return formulario;
    }

    private JPanel formularioCuentaEncargado() {
        JPanel formulario = zonaSuperior("Agregar encargado",
                "Asigna una dependencia y una contraseña de al menos 8 caracteres.");
        JTextField usuario = campo("usuarioNuevoEncargado", 20);
        JPasswordField contrasena = new JPasswordField(20);
        contrasena.setName("contrasenaNuevoEncargado");
        JComboBox<Dependencia> destino = new JComboBox<>(Dependencia.values());
        destino.setName("dependenciaNuevoEncargado");
        formulario.add(fila(etiqueta("Usuario", usuario), usuario));
        formulario.add(fila(etiqueta("Contraseña", contrasena), contrasena));
        formulario.add(fila(etiqueta("Dependencia", destino), destino));
        formulario.add(fila(boton("Crear encargado", "crearEncargado", () -> {
            char[] clave = contrasena.getPassword();
            try {
                Dependencia seleccionada = (Dependencia) destino.getSelectedItem();
                sesion.crearCuentaEncargado(usuario.getText(), clave, seleccionada);
                usuario.setText("");
                informar("Cuenta de encargado creada para " + seleccionada + ".");
            } finally {
                Arrays.fill(clave, '\0');
                contrasena.setText("");
            }
        })));
        return formulario;
    }

    private JPanel panelSolicitudes() {
        JPanel superior;
        if (sesion.esEncargado()) {
            superior = zonaSuperior("Solicitudes de " + sesion.dependencia(),
                    "Escribe el ID para buscar, editar la descripción o retirar un pedido pendiente.");
        } else {
            superior = zonaSuperior("Nueva solicitud",
                    "Selecciona una dependencia. Tu pedido se registrará como pendiente con prioridad normal.");
            agregarFormularioSolicitud(superior);
        }
        superior.add(Box.createVerticalStrut(10));
        JComboBox<String> criterio = new JComboBox<>(new String[] {"Identificador", "Dependencia", "Fecha de registro"});
        superior.add(fila(etiqueta("Buscar por ID", claveSolicitud), claveSolicitud, metodoSolicitud,
                boton("Buscar", "consultarSolicitud", this::buscarSolicitud),
                criterio, boton("Ordenar", "ordenarSolicitudes", () -> ordenarSolicitudes(criterio.getSelectedIndex())),
                boton("Ver todas", "todasSolicitudes", () -> {
                    mostrarSolicitudes(sesion.solicitudes());
                    informar("Solicitudes en orden de registro.");
                })));
        if (sesion.esEncargado()) {
            superior.add(fila(boton("Editar descripción", "editarSolicitud", this::editarSolicitud),
                    boton("Retirar solicitud", "retirarSolicitud", this::retirarSolicitud)));
        }
        return conTabla(superior, solicitudes, "tablaSolicitudes");
    }

    private void editarSolicitud() throws IOException {
        Solicitud solicitud = sesion.buscarSolicitud(claveSolicitud.getText(), Metodo.HASH);
        if (solicitud == null || solicitud.estado() != Solicitud.Estado.PENDIENTE) {
            avisar("Escribe el ID de una solicitud pendiente de tu dependencia.");
            return;
        }
        JTextArea nuevaDescripcion = new JTextArea(solicitud.descripcion(), 4, 32);
        nuevaDescripcion.setLineWrap(true);
        nuevaDescripcion.setWrapStyleWord(true);
        int opcion = JOptionPane.showConfirmDialog(this, new JScrollPane(nuevaDescripcion),
                "Editar " + solicitud.numero(), JOptionPane.OK_CANCEL_OPTION);
        if (opcion == JOptionPane.OK_OPTION) {
            sesion.modificarDescripcion(solicitud.numero(), nuevaDescripcion.getText());
            actualizarTablas();
            informar("Descripción actualizada para " + solicitud.numero() + ".");
        }
    }

    private void retirarSolicitud() throws IOException {
        Solicitud solicitud = sesion.buscarSolicitud(claveSolicitud.getText(), Metodo.HASH);
        if (solicitud == null || solicitud.estado() != Solicitud.Estado.PENDIENTE) {
            avisar("Escribe el ID de una solicitud pendiente de tu dependencia.");
            return;
        }
        int opcion = JOptionPane.showConfirmDialog(this,
                "¿Retirar " + solicitud.numero() + " de las solicitudes activas?",
                "Retirar solicitud", JOptionPane.YES_NO_OPTION);
        if (opcion == JOptionPane.YES_OPTION) {
            sesion.retirarSolicitud(solicitud.numero());
            actualizarTablas();
            informar(solicitud.numero() + " retirada. Puedes consultarla en Historial.");
        }
    }

    private void agregarFormularioSolicitud(JPanel superior) {
        descripcion.setName("descripcionSolicitud");
        descripcion.setLineWrap(true);
        descripcion.setWrapStyleWord(true);
        dependencia.setName("dependenciaSolicitud");
        superior.add(fila(etiqueta("Dependencia", dependencia), dependencia));
        JScrollPane texto = new JScrollPane(descripcion);
        texto.setPreferredSize(new Dimension(430, 62));
        superior.add(fila(etiqueta("Descripción", descripcion), texto,
                boton("Enviar solicitud", "registrarSolicitud", this::enviarSolicitud)));
    }

    private void enviarSolicitud() throws IOException {
        Dependencia destino = (Dependencia) dependencia.getSelectedItem();
        Solicitud nueva = sesion.registrarSolicitud(destino, descripcion.getText());
        descripcion.setText("");
        actualizarTablas();
        informar("Solicitud " + nueva.numero() + " registrada. Ventanilla " + nueva.ventanilla() + ".");
    }

    private void buscarSolicitud() {
        Metodo metodo = (Metodo) metodoSolicitud.getSelectedItem();
        Solicitud encontrada = sesion.buscarSolicitud(claveSolicitud.getText(), metodo);
        mostrarSolicitudes(encontrada == null ? new Solicitud[0] : new Solicitud[] {encontrada});
        informar(encontrada == null ? "No se encontró la solicitud." : "Solicitud encontrada.");
    }

    private void ordenarSolicitudes(int criterio) {
        Comparator<Solicitud> orden = switch (criterio) {
            case 1 -> Comparator.comparing((Solicitud solicitud) -> solicitud.dependencia().toString())
                    .thenComparingLong(Solicitud::id);
            case 2 -> Comparator.comparing(Solicitud::fechaRegistro).thenComparingLong(Solicitud::id);
            default -> Comparator.comparingLong(Solicitud::id);
        };
        mostrarSolicitudes(sesion.solicitudesOrdenadas(orden));
        informar("Solicitudes ordenadas mediante mezcla.");
    }

    private JPanel panelComparacion() {
        JPanel panel = new JPanel(new BorderLayout(0, 12));
        panel.setBackground(FONDO);
        panel.setBorder(BorderFactory.createEmptyBorder(15, 15, 15, 15));
        JTextArea salida = new JTextArea("Ejecuta la comparación para obtener resultados en este equipo.");
        salida.setFont(new Font(Font.MONOSPACED, Font.PLAIN, 13));
        salida.setEditable(false);
        salida.setMargin(new Insets(10, 12, 10, 12));
        JButton comparar = new JButton("Ejecutar comparación");
        comparar.addActionListener(e -> {
            comparar.setEnabled(false);
            informar("Comparando búsquedas con datos de prueba…");
            new SwingWorker<String, Void>() {
                @Override protected String doInBackground() {
                    return ComparadorEficiencia.medir();
                }

                @Override protected void done() {
                    if (!pantallaActiva) return;
                    try {
                        salida.setText(get());
                        salida.setCaretPosition(0);
                        informar("Comparación terminada.");
                    } catch (InterruptedException error) {
                        Thread.currentThread().interrupt();
                        avisar("La comparación se interrumpió.");
                    } catch (ExecutionException error) {
                        avisar("La comparación falló. " + error.getCause().getMessage());
                    } finally {
                        comparar.setEnabled(true);
                    }
                }
            }.execute();
        });
        panel.add(fila(comparar, new JLabel("Conjuntos de 100, 1 000 y 10 000 registros de ejemplo.")),
                BorderLayout.NORTH);
        panel.add(new JScrollPane(salida), BorderLayout.CENTER);
        return panel;
    }

    private static JPanel zonaSuperior(String titulo, String texto) {
        JPanel zona = new JPanel();
        zona.setLayout(new BoxLayout(zona, BoxLayout.Y_AXIS));
        zona.setBackground(FONDO);
        JLabel encabezado = new JLabel(titulo);
        encabezado.setForeground(TINTA);
        encabezado.setFont(encabezado.getFont().deriveFont(Font.BOLD, 17f));
        zona.add(fila(encabezado));
        zona.add(fila(new JLabel(texto)));
        zona.add(Box.createVerticalStrut(5));
        return zona;
    }

    private static JPanel fila(Component... elementos) {
        JPanel panel = new JPanel(new GridBagLayout());
        panel.setOpaque(false);
        GridBagConstraints c = new GridBagConstraints();
        c.insets = new Insets(3, 0, 3, 8);
        c.anchor = GridBagConstraints.WEST;
        c.gridy = 0;
        for (int i = 0; i < elementos.length; i++) {
            c.gridx = i;
            panel.add(elementos[i], c);
        }
        c.gridx = elementos.length;
        c.weightx = 1;
        panel.add(Box.createHorizontalGlue(), c);
        return panel;
    }

    private static JPanel conTabla(JPanel superior, DefaultTableModel modelo, String nombre) {
        JPanel panel = new JPanel(new BorderLayout(0, 14));
        panel.setBackground(FONDO);
        panel.setBorder(BorderFactory.createEmptyBorder(15, 15, 15, 15));
        JTable tabla = new JTable(modelo) {
            @Override public String getToolTipText(java.awt.event.MouseEvent evento) {
                int fila = rowAtPoint(evento.getPoint());
                int columna = columnAtPoint(evento.getPoint());
                if (fila < 0 || columna < 0) return null;
                return String.valueOf(getValueAt(fila, columna));
            }
        };
        tabla.setName(nombre);
        tabla.setRowHeight(27);
        tabla.setFillsViewportHeight(true);
        tabla.setSelectionMode(javax.swing.ListSelectionModel.SINGLE_SELECTION);
        int[] anchos = modelo.getColumnCount() == 8
                ? new int[]{60, 90, 140, 320, 80, 90, 125, 80}
                : new int[]{100, 255, 255};
        for (int i = 0; i < anchos.length; i++) {
            tabla.getColumnModel().getColumn(i).setPreferredWidth(anchos[i]);
        }
        JScrollPane scroll = new JScrollPane(tabla);
        scroll.setColumnHeaderView(tabla.getTableHeader());
        panel.add(superior, BorderLayout.NORTH);
        panel.add(scroll, BorderLayout.CENTER);
        return panel;
    }

    private void actualizarTablas() {
        if (sesion.esEncargado()) {
            mostrarEstudiantes(sesion.estudiantes());
        }
        mostrarSolicitudes(sesion.solicitudes());
    }

    private void mostrarEstudiantes(Estudiante[] datos) {
        estudiantes.setRowCount(0);
        for (Estudiante e : datos) estudiantes.addRow(new Object[] {e.codigo(), e.nombre(), e.carrera()});
    }

    private void mostrarSolicitudes(Solicitud[] datos) {
        solicitudes.setRowCount(0);
        for (Solicitud s : datos) solicitudes.addRow(new Object[] {
                s.numero(), s.codigoEstudiante(), s.dependencia(), s.descripcion(),
                s.prioridad(), s.estado(), FECHA.format(s.fechaRegistro()), s.ventanilla() == 0 ? "—" : s.ventanilla()
        });
    }

    private void informar(String mensaje) {
        estado.setForeground(ACENTO);
        if (sesion.esEncargado()) {
            mensaje += "   ·   Capacidad de " + sesion.capacidadEstudiantes()
                    + " estudiantes.";
        }
        estado.setText(mensaje);
    }

    private void avisar(String mensaje) {
        estado.setForeground(new Color(143, 40, 33));
        estado.setText(mensaje);
    }

    private JButton boton(String texto, String id, Accion accion) {
        JButton boton = new JButton(texto);
        boton.setName(id);
        boton.addActionListener(e -> {
            try {
                accion.ejecutar();
            } catch (IllegalArgumentException | IllegalStateException | IOException error) {
                avisar(error.getMessage());
            }
        });
        return boton;
    }

    private static JTextField campo(String nombre, int columnas) {
        JTextField campo = new JTextField(columnas);
        campo.setName(nombre);
        return campo;
    }

    private static JLabel etiqueta(String texto, JComponent campo) {
        JLabel etiqueta = new JLabel(texto);
        etiqueta.setLabelFor(campo);
        return etiqueta;
    }

    private static DefaultTableModel modelo(String... encabezados) {
        return new DefaultTableModel(encabezados, 0) {
            @Override public boolean isCellEditable(int fila, int columna) { return false; }
        };
    }

    @FunctionalInterface private interface Accion {
        void ejecutar() throws IOException;
    }
}
