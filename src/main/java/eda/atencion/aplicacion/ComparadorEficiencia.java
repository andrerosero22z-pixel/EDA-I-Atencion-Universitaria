package eda.atencion.aplicacion;

import eda.atencion.estructuras.Algoritmos;
import eda.atencion.estructuras.Arreglo;
import eda.atencion.estructuras.TablaHash;
import java.util.Comparator;
import java.util.Locale;
import java.util.Random;

/** Compara algoritmos con la misma entrada y separa el costo de preparación. */
public final class ComparadorEficiencia {
    private static final int CONSULTAS = 1000;
    private static final int REPETICIONES = 5;
    private static volatile long resultado;

    private ComparadorEficiencia() {}

    private record Dato(int id) {}

    public static String medir() {
        StringBuilder salida = new StringBuilder();
        salida.append("Comparación con 1 000 consultas y 5 repeticiones por método\n");
        salida.append("Se usa la mediana de cada serie. La mitad de las claves no existe.\n\n");
        for (int n : new int[] {100, 1000, 10000}) {
            Dato[] datos = generar(n);
            int[] claves = new int[CONSULTAS];
            Random azar = new Random(381);
            for (int i = 0; i < claves.length; i++) {
                claves[i] = azar.nextInt(n) + (i % 2 == 0 ? 0 : n);
            }
            Dato[] ordenados = datos.clone();
            TablaHash<Integer, Dato> hash = new TablaHash<>(17);
            // El costo de preparar el orden y el índice se reporta por separado.
            double tiempoOrdenar = prepararOrden(datos, ordenados);
            double tiempoCrearHash = prepararHash(datos, hash);

            // Los tres métodos buscan exactamente las mismas claves.
            double tiempoLineal = consultas(claves, id -> Algoritmos.lineal(datos, id, Dato::id));
            double tiempoBinaria = consultas(claves, id -> Algoritmos.binaria(ordenados, id, Dato::id));
            double tiempoHash = consultas(claves, hash::buscar);

            Carga cargaFija = medirCarga(datos, n, false);
            Carga cargaDinamica = medirCarga(datos, 16, true);
            salida.append(String.format(Locale.ROOT,
                    "%,d registros%n"
                    + "  Preparación         Ordenar %8.3f ms  |  Crear hash %8.3f ms%n"
                    + "  Consultas           Lineal  %8.3f ms  |  Binaria    %8.3f ms  |  Hash %8.3f ms%n"
                    + "  Cargar arreglos     Fijo    %8.3f ms  |  Dinámico   %8.3f ms%n"
                    + "  Capacidad reservada Fijo %d posiciones  |  Dinámico %d posiciones%n%n",
                    n, tiempoOrdenar, tiempoCrearHash, tiempoLineal, tiempoBinaria, tiempoHash,
                    cargaFija.tiempo(), cargaDinamica.tiempo(), cargaFija.capacidad(), cargaDinamica.capacidad()));
        }
        salida.append("Espacio auxiliar de búsqueda sobre estructuras preparadas\n");
        salida.append("Lineal O(1) · Binaria iterativa O(1) · Hash O(1).\n");
        salida.append("Preparación: mezcla O(n) auxiliar e índice hash O(n) de almacenamiento.\n");
        salida.append("Las capacidades son posiciones reservadas. Los tiempos dependen del equipo.\n");
        return salida.append('\n').append(ComparadorListas.medir()).toString();
    }

    private static Dato[] generar(int cantidad) {
        Dato[] datos = new Dato[cantidad];
        for (int i = 0; i < cantidad; i++) datos[i] = new Dato(i);
        Random azar = new Random(167);
        for (int i = cantidad - 1; i > 0; i--) {
            int j = azar.nextInt(i + 1);
            Dato auxiliar = datos[i];
            datos[i] = datos[j];
            datos[j] = auxiliar;
        }
        return datos;
    }

    private static double prepararOrden(Dato[] datos, Dato[] ordenados) {
        long inicio = System.nanoTime();
        for (int i = 0; i < datos.length; i++) ordenados[i] = datos[i];
        Algoritmos.ordenarMezcla(ordenados, Comparator.comparingInt(Dato::id));
        return milisegundos(System.nanoTime() - inicio);
    }

    private static double prepararHash(Dato[] datos, TablaHash<Integer, Dato> hash) {
        long inicio = System.nanoTime();
        for (Dato dato : datos) hash.insertar(dato.id(), dato);
        return milisegundos(System.nanoTime() - inicio);
    }

    private record Carga(double tiempo, int capacidad) {}

    private static Carga medirCarga(Dato[] datos, int inicial, boolean dinamico) {
        Long[] tiempos = new Long[REPETICIONES];
        Arreglo<Dato> arreglo = new Arreglo<>(inicial, dinamico);
        for (Dato dato : datos) arreglo.agregar(dato); // Calentamiento.
        for (int i = 0; i < tiempos.length; i++) {
            long inicio = System.nanoTime();
            arreglo = new Arreglo<>(inicial, dinamico);
            for (Dato dato : datos) arreglo.agregar(dato);
            tiempos[i] = System.nanoTime() - inicio;
            resultado = arreglo.cantidad();
        }
        Algoritmos.ordenarMezcla(tiempos, Comparator.naturalOrder());
        return new Carga(milisegundos(tiempos[tiempos.length / 2]), arreglo.capacidad());
    }

    private static double consultas(int[] claves, java.util.function.IntFunction<Dato> buscar) {
        ejecutarConsultas(claves, buscar); // Calienta la ruta antes de tomar tiempos.
        Long[] tiempos = new Long[REPETICIONES];
        for (int i = 0; i < tiempos.length; i++) {
            long inicio = System.nanoTime();
            ejecutarConsultas(claves, buscar);
            tiempos[i] = System.nanoTime() - inicio;
        }
        Algoritmos.ordenarMezcla(tiempos, Comparator.naturalOrder());
        return milisegundos(tiempos[tiempos.length / 2]);
    }

    private static void ejecutarConsultas(int[] claves, java.util.function.IntFunction<Dato> buscar) {
        long suma = 0;
        for (int id : claves) {
            Dato dato = buscar.apply(id);
            if (dato != null) suma += dato.id() + 1;
        }
        resultado = suma; // Conserva un efecto observable para el optimizador de Java.
    }

    private static double milisegundos(long nanosegundos) {
        return nanosegundos / 1_000_000.0;
    }
}
