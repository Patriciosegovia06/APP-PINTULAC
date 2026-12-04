package com.tarea.tareajpa;

import java.util.List;

// Resultado de una consulta paginada
public record Pagina<T>(List<T> filas, int numero, int tamanio, long total) {

    public int totalPaginas() {
        return (int) Math.ceil(total / (double) tamanio);
    }
}
