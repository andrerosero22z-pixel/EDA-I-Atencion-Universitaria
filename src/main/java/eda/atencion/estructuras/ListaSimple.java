package eda.atencion.estructuras;

import java.util.function.IntFunction;
import java.util.function.Predicate;

/** Cada nodo apunta al siguiente. Se conserva el orden de inserción. */
public final class ListaSimple<TipoElemento> {
    private static final class Nodo<TipoElemento> {
        private TipoElemento elemento;
        private Nodo<TipoElemento> siguiente;

        private Nodo(TipoElemento elemento) {
            this.elemento = elemento;
        }
    }

    private Nodo<TipoElemento> primero;
    private Nodo<TipoElemento> ultimo;
    private int cantidad;

    public void agregar(TipoElemento elemento) {
        Nodo<TipoElemento> nuevo = new Nodo<>(elemento);
        if (ultimo == null) {
            primero = nuevo;
        } else {
            ultimo.siguiente = nuevo;
        }
        ultimo = nuevo;
        cantidad++;
    }

    public TipoElemento buscar(Predicate<TipoElemento> coincide) {
        Nodo<TipoElemento> nodo = encontrarNodo(coincide);
        return nodo == null ? null : nodo.elemento;
    }

    public boolean modificar(Predicate<TipoElemento> coincide, TipoElemento nuevoElemento) {
        Nodo<TipoElemento> nodo = encontrarNodo(coincide);
        if (nodo == null) {
            return false;
        }
        nodo.elemento = nuevoElemento;
        return true;
    }

    public boolean eliminar(Predicate<TipoElemento> coincide) {
        Nodo<TipoElemento> anterior = null;
        Nodo<TipoElemento> actual = primero;
        while (actual != null && !coincide.test(actual.elemento)) {
            anterior = actual;
            actual = actual.siguiente;
        }
        if (actual == null) {
            return false;
        }
        if (anterior == null) {
            primero = actual.siguiente;
        } else {
            anterior.siguiente = actual.siguiente;
        }
        if (actual == ultimo) {
            ultimo = anterior;
        }
        cantidad--;
        return true;
    }

    public int cantidad() {
        return cantidad;
    }

    public TipoElemento[] copiar(IntFunction<TipoElemento[]> crearArreglo) {
        TipoElemento[] copia = crearArreglo.apply(cantidad);
        int posicion = 0;
        for (Nodo<TipoElemento> nodo = primero; nodo != null; nodo = nodo.siguiente) {
            copia[posicion++] = nodo.elemento;
        }
        return copia;
    }

    private Nodo<TipoElemento> encontrarNodo(Predicate<TipoElemento> coincide) {
        for (Nodo<TipoElemento> nodo = primero; nodo != null; nodo = nodo.siguiente) {
            if (coincide.test(nodo.elemento)) {
                return nodo;
            }
        }
        return null;
    }
}
