package eda.atencion.aplicacion;

import eda.atencion.datos.RepositorioCuentas;
import eda.atencion.dominio.CuentaAcceso;
import eda.atencion.dominio.CuentaAcceso.Rol;
import eda.atencion.dominio.Dependencia;
import eda.atencion.dominio.Estudiante;
import eda.atencion.estructuras.Registro.Metodo;
import java.io.IOException;
import java.util.Arrays;
import java.util.HashSet;
import java.util.LinkedHashMap;
import java.util.Locale;
import java.util.Map;
import java.util.Set;

/** Crea cuentas y abre sesiones tras comprobar las credenciales. */
public final class GestorAcceso {
    private static final int MINIMO_CONTRASENA = 8;
    private static final int MAXIMO_CONTRASENA = 128;
    private final RepositorioCuentas repositorio;
    private final GestorAtencion atencion;
    // Las cuentas se conservan en el orden en que fueron creadas.
    private final Map<String, CuentaAcceso> cuentas = new LinkedHashMap<>();
    private final Set<String> estudiantesConCuenta = new HashSet<>();

    public GestorAcceso(RepositorioCuentas repositorio, GestorAtencion atencion) throws IOException {
        this.repositorio = repositorio;
        this.atencion = atencion;
        cargarCuentas();
    }

    private void cargarCuentas() throws IOException {
        try {
            for (CuentaAcceso cuenta : repositorio.cargar()) {
                cargarCuenta(cuenta);
            }
            if (!cuentas.isEmpty() && primerEncargado() == null) {
                throw new IllegalArgumentException("Falta la cuenta de encargado.");
            }
        } catch (IllegalArgumentException error) {
            throw new IOException("usuarios.csv contiene cuentas inválidas. " + error.getMessage(), error);
        }
    }

    private void cargarCuenta(CuentaAcceso cuenta) {
        String usuario = normalizarUsuario(cuenta.usuario());
        ClavesAcceso.validarFormato(cuenta.sal(), cuenta.hash());
        if (cuentas.containsKey(usuario)) {
            throw new IllegalArgumentException("Hay usuarios duplicados.");
        }
        if (cuenta.rol() == Rol.ESTUDIANTE) {
            String codigo = cuenta.codigoEstudiante();
            Estudiante estudiante = atencion.buscarEstudiante(codigo, Metodo.HASH);
            if (estudiante == null || !estudiante.codigo().equals(codigo)) {
                throw new IllegalArgumentException("La cuenta apunta a un estudiante inválido.");
            }
            if (!estudiantesConCuenta.add(codigo)) {
                throw new IllegalArgumentException("Hay más de una cuenta para el mismo estudiante.");
            }
        }
        cuentas.put(usuario, cuenta);
    }

    public boolean requiereConfiguracion() {
        return cuentas.isEmpty();
    }

    /** La primera ejecución solicita al equipo su propio usuario y contraseña. */
    public SesionAtencion configurarEncargado(String usuario, char[] contrasena,
                                             Dependencia dependencia) throws IOException {
        if (!requiereConfiguracion()) {
            throw new IllegalStateException("La cuenta inicial ya fue configurada.");
        }
        CuentaAcceso cuenta = guardarEncargado(usuario, contrasena, dependencia);
        return new SesionAtencion(cuenta, this, atencion);
    }

    boolean esEncargadoInicial(CuentaAcceso cuenta) {
        return cuenta.equals(primerEncargado());
    }

    private CuentaAcceso primerEncargado() {
        for (CuentaAcceso registrada : cuentas.values()) {
            if (registrada.rol() == Rol.ENCARGADO) {
                return registrada;
            }
        }
        return null;
    }

    CuentaAcceso guardarEncargado(String usuario, char[] contrasena, Dependencia dependencia) throws IOException {
        if (dependencia == null) {
            throw new IllegalArgumentException("Selecciona la dependencia del encargado.");
        }
        CuentaAcceso cuenta = crearCuenta(usuario, contrasena, Rol.ENCARGADO, "", dependencia);
        guardarCuenta(cuenta);
        return cuenta;
    }

    public SesionAtencion iniciarSesion(String usuario, char[] contrasena) {
        String nombre = normalizarUsuario(usuario);
        CuentaAcceso cuenta = cuentas.get(nombre);
        if (cuenta == null || !longitudValida(contrasena)) {
            throw new IllegalArgumentException("Usuario o contraseña incorrectos.");
        }
        if (!ClavesAcceso.coincide(contrasena, cuenta.sal(), cuenta.hash())) {
            throw new IllegalArgumentException("Usuario o contraseña incorrectos.");
        }
        return new SesionAtencion(cuenta, this, atencion);
    }

    void crearCuentaEstudiante(String codigo, String usuario, char[] contrasena) throws IOException {
        Estudiante estudiante = atencion.buscarEstudiante(codigo, Metodo.HASH);
        if (estudiante == null) {
            throw new IllegalArgumentException("Primero registra al estudiante.");
        }
        if (estudiantesConCuenta.contains(estudiante.codigo())) {
            throw new IllegalArgumentException("El estudiante ya tiene una cuenta.");
        }

        CuentaAcceso cuenta = crearCuenta(usuario, contrasena, Rol.ESTUDIANTE, estudiante.codigo(), null);
        guardarCuenta(cuenta);
        estudiantesConCuenta.add(estudiante.codigo());
    }

    private CuentaAcceso crearCuenta(String usuario, char[] contrasena, Rol rol,
                                    String codigoEstudiante, Dependencia dependencia) {
        String nombre = normalizarUsuario(usuario);
        if (cuentas.containsKey(nombre)) {
            throw new IllegalArgumentException("Ese nombre de usuario ya existe.");
        }
        if (!longitudValida(contrasena)) {
            throw new IllegalArgumentException("La contraseña debe tener entre " + MINIMO_CONTRASENA
                    + " y " + MAXIMO_CONTRASENA + " caracteres.");
        }
        String sal = ClavesAcceso.generarSal();
        String hash = ClavesAcceso.generarHash(contrasena, sal);
        return new CuentaAcceso(nombre, rol, codigoEstudiante, dependencia, sal, hash);
    }

    private static boolean longitudValida(char[] contrasena) {
        return contrasena.length >= MINIMO_CONTRASENA && contrasena.length <= MAXIMO_CONTRASENA;
    }

    private void guardarCuenta(CuentaAcceso cuenta) throws IOException {
        CuentaAcceso[] actuales = cuentas.values().toArray(CuentaAcceso[]::new);
        CuentaAcceso[] actualizadas = Arrays.copyOf(actuales, actuales.length + 1);
        actualizadas[actuales.length] = cuenta;
        repositorio.guardar(actualizadas);
        cuentas.put(cuenta.usuario(), cuenta);
    }

    private static String normalizarUsuario(String usuario) {
        String nombre = usuario.strip().toLowerCase(Locale.ROOT);
        if (!nombre.matches("[a-z0-9][a-z0-9._-]{2,39}")) {
            throw new IllegalArgumentException("El usuario debe tener de 3 a 40 caracteres: letras, números, punto, guion o subrayado.");
        }
        return nombre;
    }
}
