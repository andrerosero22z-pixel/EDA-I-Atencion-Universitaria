package eda.atencion.datos;

import eda.atencion.estructuras.Arreglo;
import java.io.BufferedWriter;
import java.io.IOException;
import java.io.PushbackReader;
import java.nio.charset.StandardCharsets;
import java.nio.file.Files;
import java.nio.file.Path;
import java.nio.file.StandardCopyOption;
import java.util.Arrays;
import java.util.function.Function;
import java.util.function.IntFunction;

/** Lectura y escritura de CSV en UTF-8 con campos entrecomillados. */
final class ArchivoCsv {
    private static final int MAXIMO_FILAS = 1_000_000;

    private ArchivoCsv() {}

    static boolean tieneEncabezado(Path archivo, String[] columnas) throws IOException {
        if (Files.notExists(archivo)) {
            return false;
        }
        try (var lector = Files.newBufferedReader(archivo, StandardCharsets.UTF_8)) {
            String encabezado = lector.readLine();
            return encabezado != null && encabezado.replaceFirst("^\uFEFF", "").equals(String.join(",", columnas));
        }
    }

    static <T> T[] leer(Path archivo, String[] titulos, IntFunction<T[]> crear,
                        Function<String[], T> convertir) throws IOException {
        if (Files.notExists(archivo)) return crear.apply(0);
        Arreglo<T> filas = new Arreglo<>(16, true);
        try (var lector = new PushbackReader(Files.newBufferedReader(archivo, StandardCharsets.UTF_8))) {
            int inicio = lector.read();
            if (inicio != -1 && inicio != '\uFEFF') lector.unread(inicio);
            int numero = 1;
            try {
                if (!Arrays.equals(leerFila(lector, titulos.length), titulos)) {
                    throw new IOException("Los encabezados no coinciden.");
                }
                numero++;
                String[] campos;
                while ((campos = leerFila(lector, titulos.length)) != null) {
                    if (filas.cantidad() == MAXIMO_FILAS) throw new IOException("Se superó el límite de registros.");
                    filas.agregar(convertir.apply(campos));
                    numero++;
                }
            } catch (IOException | RuntimeException error) {
                throw new IOException(archivo.getFileName() + ", fila " + numero + ": " + error.getMessage(), error);
            }
        }
        return filas.copiar(crear);
    }

    /** Una fila puede abarcar varias líneas si un campo está entre comillas. */
    private static String[] leerFila(PushbackReader lector, int columnas) throws IOException {
        int actual = lector.read();
        if (actual == -1) return null;
        String[] fila = new String[columnas];
        for (int columna = 0; columna < columnas; columna++) {
            StringBuilder campo = new StringBuilder();
            if (actual == '"') {
                while (true) {
                    actual = lector.read();
                    if (actual == -1) throw new IOException("Falta cerrar un campo entre comillas.");
                    if (actual == '"') {
                        actual = lector.read();
                        if (actual != '"') break;
                    }
                    campo.append((char) actual);
                }
            } else {
                while (actual != -1 && actual != ',' && actual != '\r' && actual != '\n') {
                    if (actual == '"') throw new IOException("Una comilla debe escribirse dentro de un campo entrecomillado.");
                    campo.append((char) actual);
                    actual = lector.read();
                }
            }
            fila[columna] = campo.toString();
            if (columna < columnas - 1) {
                if (actual != ',') throw new IOException("Faltan columnas o hay un separador inválido.");
                actual = lector.read();
            }
        }
        if (actual == '\r') {
            int siguiente = lector.read();
            if (siguiente != -1 && siguiente != '\n') lector.unread(siguiente);
        } else if (actual != '\n' && actual != -1) {
            throw new IOException("Hay columnas adicionales o un separador inválido.");
        }
        return fila;
    }

    /** Reemplaza el CSV tras escribir y cerrar completamente una copia temporal. */
    static <T> void guardar(Path archivo, String[] titulos, T[] filas,
                            Function<T, String[]> convertir) throws IOException {
        if (filas.length > MAXIMO_FILAS) throw new IOException("Se alcanzó el límite de registros del archivo.");
        Path carpeta = archivo.getParent();
        Files.createDirectories(carpeta);
        Path temporal = Files.createTempFile(carpeta, "atencion-", ".tmp");
        try {
            try (var escritor = Files.newBufferedWriter(temporal, StandardCharsets.UTF_8)) {
                escritor.write('\uFEFF'); // Identifica UTF-8 al abrir el archivo en una hoja de cálculo.
                escribirFila(escritor, titulos);
                for (T fila : filas) escribirFila(escritor, convertir.apply(fila));
            }
            Files.move(temporal, archivo, StandardCopyOption.ATOMIC_MOVE, StandardCopyOption.REPLACE_EXISTING);
        } finally {
            Files.deleteIfExists(temporal);
        }
    }

    private static void escribirFila(BufferedWriter escritor, String[] campos) throws IOException {
        for (int i = 0; i < campos.length; i++) {
            if (i > 0) escritor.write(',');
            String campo = campos[i];
            if (campo.indexOf(',') >= 0 || campo.indexOf('"') >= 0
                    || campo.indexOf('\r') >= 0 || campo.indexOf('\n') >= 0) {
                escritor.write('"');
                escritor.write(campo.replace("\"", "\"\""));
                escritor.write('"');
            } else {
                escritor.write(campo);
            }
        }
        escritor.write("\r\n");
    }
}
