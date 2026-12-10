package eda.atencion.estructuras;

import java.util.Comparator;
import java.util.function.Function;

/** Búsquedas por clave y ordenamiento implementados sobre arreglos. */
public final class Algoritmos {
    private Algoritmos() {}

    /** Recorre el arreglo hasta hallar la clave. Toma O(n) en el peor caso. */
    public static <TipoElemento, TipoClave> TipoElemento lineal(
            TipoElemento[] datos, TipoClave claveBuscada, Function<TipoElemento, TipoClave> obtenerClave) {
        for (TipoElemento elemento : datos) {
            if (claveBuscada.equals(obtenerClave.apply(elemento))) {
                return elemento;
            }
        }
        return null;
    }

    /** Requiere que el arreglo esté ordenado por la clave. Toma O(log n). */
    public static <TipoElemento, TipoClave extends Comparable<TipoClave>> TipoElemento binaria(
            TipoElemento[] datosOrdenados, TipoClave claveBuscada, Function<TipoElemento, TipoClave> obtenerClave) {
        int inicio = 0;
        int fin = datosOrdenados.length - 1;
        while (inicio <= fin) {
            int medio = inicio + (fin - inicio) / 2;
            TipoElemento elementoCentral = datosOrdenados[medio];
            int comparacion = obtenerClave.apply(elementoCentral).compareTo(claveBuscada);
            if (comparacion == 0) {
                return elementoCentral;
            }
            if (comparacion < 0) {
                inicio = medio + 1;
            } else {
                fin = medio - 1;
            }
        }
        return null;
    }

    /** Ordena por mezcla. Usa O(n log n) en tiempo y O(n) de memoria auxiliar. */
    public static <T> void ordenarMezcla(T[] datos, Comparator<T> comparar) {
        Object[] auxiliar = new Object[datos.length];
        mezclarRango(datos, auxiliar, comparar, 0, datos.length);
    }

    @SuppressWarnings("unchecked")
    private static <T> void mezclarRango(T[] datos, Object[] auxiliar,
                                         Comparator<T> comparar, int inicio, int fin) {
        if (fin - inicio < 2) return;
        int medio = inicio + (fin - inicio) / 2;
        mezclarRango(datos, auxiliar, comparar, inicio, medio);
        mezclarRango(datos, auxiliar, comparar, medio, fin);
        int izq = inicio;
        int der = medio;
        for (int i = inicio; i < fin; i++) {
            if (izq < medio && (der == fin || comparar.compare(datos[izq], datos[der]) <= 0)) {
                auxiliar[i] = datos[izq++];
            } else {
                auxiliar[i] = datos[der++];
            }
        }
        for (int i = inicio; i < fin; i++) datos[i] = (T) auxiliar[i];
    }
}
