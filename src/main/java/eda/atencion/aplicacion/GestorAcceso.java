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
    private final RepositorioCuentas repositorio;
    private final GestorAtencion atencion;
    private final Map<String, CuentaAcceso> cuentas = new LinkedHashMap<>();
    private final Set<String> estudiantesConCuenta = new HashSet<>();

    public GestorAcceso(RepositorioCuentas repositorio, GestorAtencion atencion) throws IOException {
        this.repositorio = repositorio;
        this.atencion = atencion;
        try {
            for (CuentaAcceso cuenta : repositorio.cargar()) {
                String usuario = normalizarUsuario(cuenta.usuario());
                ClavesAcceso.validarFormato(cuenta.sal(), cuenta.hash());
                if (cuentas.putIfAbsent(usuario, cuenta) != null) {
                    throw new IllegalArgumentException("Hay usuarios duplicados.");
                }
                if (cuenta.rol() == Rol.ESTUDIANTE) {
                    Estudiante estudiante = atencion.buscarEstudiante(cuenta.codigoEstudiante(), Metodo.HASH);
                    if (estudiante == null || !estudiante.codigo().equals(cuenta.codigoEstudiante())
                            || !estudiantesConCuenta.add(estudiante.codigo())) {
                        throw new IllegalArgumentException("La cuenta apunta a un estudiante inválido o duplicado.");
                    }
                }
            }
            if (!cuentas.isEmpty() && cuentas.values().stream().noneMatch(c -> c.rol() == Rol.ENCARGADO)) {
                throw new IllegalArgumentException("Falta la cuenta de encargado.");
            }
        } catch (IllegalArgumentException error) {
            throw new IOException("usuarios.csv contiene cuentas inválidas. " + error.getMessage(), error);
        }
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
        if (dependencia == null) {
            throw new IllegalArgumentException("Selecciona la dependencia del encargado.");
        }
        CuentaAcceso cuenta = crearCuenta(usuario, contrasena, Rol.ENCARGADO, "", dependencia);
        guardarCuenta(cuenta);
        return new SesionAtencion(cuenta, this, atencion);
    }

    public SesionAtencion iniciarSesion(String usuario, char[] contrasena) {
        CuentaAcceso cuenta = cuentas.get(normalizarUsuario(usuario));
        if (cuenta == null || contrasena.length < 8 || contrasena.length > 128
                || !ClavesAcceso.coincide(contrasena, cuenta.sal(), cuenta.hash())) {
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
        if (contrasena.length < 8 || contrasena.length > 128) {
            throw new IllegalArgumentException("La contraseña debe tener entre 8 y 128 caracteres.");
        }
        String sal = ClavesAcceso.generarSal();
        String hash = ClavesAcceso.generarHash(contrasena, sal);
        return new CuentaAcceso(nombre, rol, codigoEstudiante, dependencia, sal, hash);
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
