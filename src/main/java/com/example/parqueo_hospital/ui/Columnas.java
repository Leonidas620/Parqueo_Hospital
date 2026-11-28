package com.example.parqueo_hospital.ui;

import javafx.beans.property.ReadOnlyStringWrapper;
import javafx.scene.control.TableColumn;

import java.util.function.Function;

/** Atajo para definir columnas de texto de una tabla. */
public final class Columnas {
    private Columnas() { }

    public static <T> void texto(TableColumn<T, String> columna, Function<T, String> valor) {
        columna.setCellValueFactory(celda -> new ReadOnlyStringWrapper(valor.apply(celda.getValue())));
    }
}
