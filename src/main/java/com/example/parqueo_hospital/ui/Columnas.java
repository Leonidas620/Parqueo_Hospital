package com.example.parqueo_hospital.ui;

import javafx.beans.property.ReadOnlyObjectWrapper;
import javafx.beans.property.ReadOnlyStringWrapper;
import javafx.scene.control.TableCell;
import javafx.scene.control.TableColumn;

import java.util.Comparator;
import java.util.function.Function;

/** Atajo para definir columnas de texto de una tabla. */
public final class Columnas {
    private Columnas() { }

    public static <T> void texto(TableColumn<T, String> columna, Function<T, String> valor) {
        columna.setCellValueFactory(celda -> new ReadOnlyStringWrapper(valor.apply(celda.getValue())));
    }

    /**
     * Columna de texto que se ordena con un criterio propio, distinto del texto mostrado
     * (por ejemplo, por fecha real o por duración y no alfabéticamente).
     */
    public static <T> void ordenable(TableColumn<T, T> columna, Function<T, String> texto, Comparator<T> orden) {
        columna.setCellValueFactory(celda -> new ReadOnlyObjectWrapper<>(celda.getValue()));
        columna.setCellFactory(c -> new TableCell<>() {
            @Override
            protected void updateItem(T fila, boolean vacia) {
                super.updateItem(fila, vacia);
                setText(vacia || fila == null ? null : texto.apply(fila));
            }
        });
        columna.setComparator(orden);
    }
}
