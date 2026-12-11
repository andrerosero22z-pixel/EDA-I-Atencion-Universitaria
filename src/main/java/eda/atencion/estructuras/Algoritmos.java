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
    public static <TipoElemento> void ordenarMezcla(TipoElemento[] datos, Comparator<TipoElemento> comparar) {
        Object[] auxiliar = new Object[datos.length];
        mezclarRango(datos, auxiliar, comparar, 0, datos.length);
    }

    @SuppressWarnings("unchecked")
    private static <TipoElemento> void mezclarRango(TipoElemento[] datos, Object[] auxiliar,
                                                   Comparator<TipoElemento> comparar, int inicio, int fin) {
        if (fin - inicio < 2) {
            return;
        }
        int medio = inicio + (fin - inicio) / 2;
        mezclarRango(datos, auxiliar, comparar, inicio, medio);
        mezclarRango(datos, auxiliar, comparar, medio, fin);

        // Las dos mitades ya están ordenadas. Elegimos el menor elemento que queda.
        int izquierda = inicio;
        int derecha = medio;
        for (int posicion = inicio; posicion < fin; posicion++) {
            boolean tomarIzquierda = izquierda < medio
                    && (derecha == fin || comparar.compare(datos[izquierda], datos[derecha]) <= 0);
            if (tomarIzquierda) {
                auxiliar[posicion] = datos[izquierda];
                izquierda++;
            } else {
                auxiliar[posicion] = datos[derecha];
                derecha++;
            }
        }
        for (int posicion = inicio; posicion < fin; posicion++) {
            datos[posicion] = (TipoElemento) auxiliar[posicion];
        }
    }
}
