package com.example.parqueo_hospital.ui.controller;

import com.example.parqueo_hospital.model.ResumenSalida;
import com.example.parqueo_hospital.model.RegistroServicioParqueo;
import com.example.parqueo_hospital.structures.ListaEnlazadaVehiculos;
import com.example.parqueo_hospital.structures.NodoVehiculo;
import com.example.parqueo_hospital.ui.Dialogos;
import com.example.parqueo_hospital.ui.Formatos;
import com.example.parqueo_hospital.ui.Sesion;
import javafx.fxml.FXML;
import javafx.scene.control.ComboBox;

import java.time.Duration;

/** La chapa se elige de la lista de vehículos presentes, por lo que no puede escribirse una inexistente. */
public class ControladorDialogoSalida extends ControladorDialogo {
    @FXML private ComboBox<String> cmbChapa;

    @FXML
    private void initialize() {
        ListaEnlazadaVehiculos presentes = Sesion.parqueo().presentes();
        for (NodoVehiculo nodo = presentes.cabeza(); nodo != null; nodo = nodo.siguiente()) {
            cmbChapa.getItems().add(nodo.servicio().vehiculo().chapa());
        }
    }

    @FXML
    private void confirmar() {
        String chapa = cmbChapa.getValue();
        if (chapa == null) {
            Dialogos.avisar(cmbChapa.getItems().isEmpty()
                    ? "No hay vehículos en el parqueo."
                    : "Seleccione la chapa del vehículo que sale.");
            return;
        }
        if (!Dialogos.confirmar("Registrar salida", "¿Registrar la salida del vehículo " + chapa + "?",
                "Registrar salida", "Cancelar")) {
            return;
        }
        Dialogos.ejecutar(() -> {
            ResumenSalida resultado = Sesion.parqueo().registrarSalida(chapa, Sesion.turno());
            completar(describir(resultado));
        });
    }

    private String describir(ResumenSalida resultado) {
        RegistroServicioParqueo servicio = resultado.servicio();
        Duration estancia = Duration.between(servicio.entradaEn(), servicio.salidaEn());
        StringBuilder texto = new StringBuilder("Servicio " + servicio.id() + " registrado.\n")
                .append("Tiempo en el parqueo: ").append(estancia.toHours()).append(" h ")
                .append(estancia.toMinutesPart()).append(" min\n");
        if (resultado.cobro().totalHoras() == 0) {
            texto.append("Sin cobro: el vehículo tiene el abono vigente.\n");
        } else {
            texto.append("Horas cobradas: ").append(resultado.cobro().horasDiurnas()).append(" diurnas y ")
                    .append(resultado.cobro().horasNocturnas()).append(" nocturnas\n");
        }
        texto.append("Tarifa por hora: ").append(Formatos.dinero(servicio.tarifaHora())).append('\n')
                .append("Importe: ").append(Formatos.dinero(servicio.importe()));
        if (resultado.recibo() == null) {
            texto.append("\n\nNo se pudo guardar el archivo del recibo.");
        }
        return texto.toString();
    }
}
