package eda.atencion.estructuras;

import java.util.NoSuchElementException;

/** El último nodo apunta de vuelta al primero. Avanzar una posición toma O(1). */
public final class ListaCircular<TipoElemento> {
    private static final class Nodo<TipoElemento> {
        private final TipoElemento elemento;
        private Nodo<TipoElemento> siguiente;

        private Nodo(TipoElemento elemento) {
            this.elemento = elemento;
        }
    }

    private Nodo<TipoElemento> ultimo;
    private Nodo<TipoElemento> actual;

    public void agregar(TipoElemento elemento) {
        Nodo<TipoElemento> nuevo = new Nodo<>(elemento);
        if (ultimo == null) {
            nuevo.siguiente = nuevo;
            actual = nuevo;
        } else {
            nuevo.siguiente = ultimo.siguiente;
            ultimo.siguiente = nuevo;
        }
        ultimo = nuevo;
    }

    public TipoElemento actual() {
        if (actual == null) {
            throw new NoSuchElementException("La lista circular está vacía.");
        }
        return actual.elemento;
    }

    public void avanzar() {
        if (actual == null) {
            throw new NoSuchElementException("La lista circular está vacía.");
        }
        actual = actual.siguiente;
    }
}
