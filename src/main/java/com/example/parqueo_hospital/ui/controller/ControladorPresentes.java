package com.example.parqueo_hospital.ui.controller;

import com.example.parqueo_hospital.model.Capacidad;
import com.example.parqueo_hospital.model.RegistroServicioParqueo;
import com.example.parqueo_hospital.model.ResumenTurno;
import com.example.parqueo_hospital.model.Turno;
import com.example.parqueo_hospital.service.ServicioParqueo;
import com.example.parqueo_hospital.structures.ListaEnlazadaVehiculos;
import com.example.parqueo_hospital.structures.NodoVehiculo;
import com.example.parqueo_hospital.ui.Columnas;
import com.example.parqueo_hospital.ui.Dialogos;
import com.example.parqueo_hospital.ui.Formatos;
import com.example.parqueo_hospital.ui.Navegador;
import com.example.parqueo_hospital.ui.Pantalla;
import com.example.parqueo_hospital.ui.Sesion;
import com.example.parqueo_hospital.ui.component.DiagramaParqueo;
import javafx.collections.FXCollections;
import javafx.collections.ObservableList;
import javafx.collections.transformation.FilteredList;
import javafx.collections.transformation.SortedList;
import javafx.css.PseudoClass;
import javafx.fxml.FXML;
import javafx.scene.control.Button;
import javafx.scene.control.Label;
import javafx.scene.control.ProgressBar;
import javafx.scene.control.ScrollPane;
import javafx.scene.control.TableColumn;
import javafx.scene.control.TableRow;
import javafx.scene.control.TableView;
import javafx.scene.control.TextField;
import javafx.scene.control.ToggleButton;
import javafx.scene.control.ToggleGroup;

import java.time.Duration;
import java.time.LocalDateTime;
import java.util.Comparator;
import java.util.Locale;
import java.util.function.Function;

/**
 * Pantalla principal del parqueador: vehículos presentes (como lista enlazada dibujada o como tabla),
 * ocupación y acciones del turno. Las dos vistas leen la misma lista enlazada y se refrescan juntas.
 */
public class ControladorPresentes {
    private static final PseudoClass MAS_DE_24 = PseudoClass.getPseudoClass("mas-24h");

    @FXML private ProgressBar barraAutos;
    @FXML private ProgressBar barraMotos;
    @FXML private Label lblAutos;
    @FXML private Label lblMotos;
    @FXML private TextField txtBuscar;
    @FXML private Label lblConsulta;
    @FXML private ToggleGroup grupoVista;
    @FXML private ToggleButton tglLista;
    @FXML private ToggleButton tglTabla;
    @FXML private Label lblResumen;
    @FXML private ScrollPane panelLista;
    @FXML private DiagramaParqueo diagrama;
    @FXML private TableView<FilaPresente> tabla;
    @FXML private TableColumn<FilaPresente, FilaPresente> colPosicion;
    @FXML private TableColumn<FilaPresente, FilaPresente> colChapa;
    @FXML private TableColumn<FilaPresente, FilaPresente> colTipo;
    @FXML private TableColumn<FilaPresente, FilaPresente> colMarca;
    @FXML private TableColumn<FilaPresente, FilaPresente> colColor;
    @FXML private TableColumn<FilaPresente, FilaPresente> colPropietario;
    @FXML private TableColumn<FilaPresente, FilaPresente> colTelefono;
    @FXML private TableColumn<FilaPresente, FilaPresente> colFecha;
    @FXML private TableColumn<FilaPresente, FilaPresente> colHora;
    @FXML private TableColumn<FilaPresente, FilaPresente> colTiempo;
    @FXML private Button btnEntrada;
    @FXML private Button btnSalida;
    @FXML private Button btnMasDe24;
    @FXML private Button btnCuadrarTurno;

    private final ServicioParqueo parqueo = Sesion.parqueo();

    // La ObservableList solo es un espejo de la lista enlazada para alimentar la tabla.
    private final ObservableList<FilaPresente> filas = FXCollections.observableArrayList();
    private final FilteredList<FilaPresente> filtradas = new FilteredList<>(filas, fila -> true);
    private final SortedList<FilaPresente> ordenadas = new SortedList<>(filtradas);
    private final Label lblSinResultados = new Label();
    private boolean soloMasDe24;
    private boolean resaltarMasDe24;
    private int totalMostrado;
    private int totalMasDe24;

    /** Una fila de la tabla: un nodo de la lista con su posición (1 = cabeza) y el instante de referencia. */
    private record FilaPresente(int posicion, RegistroServicioParqueo servicio, LocalDateTime ahora) {
        Duration permanencia() {
            return Duration.between(servicio.entradaEn(), ahora);
        }

        boolean masDe24() {
            return servicio.superaLas24Horas(ahora);
        }
    }

    @FXML
    private void initialize() {
        configurarTabla();
        configurarSelectorDeVista();
        txtBuscar.textProperty().addListener((obs, anterior, texto) -> aplicarBusqueda(texto));

        if (!Sesion.turnoAbierto()) {
            // Turno ya cuadrado: solo se pueden consultar los vehículos con más de 24 horas.
            btnEntrada.setDisable(true);
            btnSalida.setDisable(true);
            btnCuadrarTurno.setDisable(true);
            btnMasDe24.setDisable(true);
            lblConsulta.setVisible(true);
            lblConsulta.setManaged(true);
            soloMasDe24 = true;
            resaltarMasDe24 = true;
        }
        refrescar();
    }

    // ---------------------------------------------------------------- configuración

    private void configurarTabla() {
        ordenar(colPosicion, fila -> String.valueOf(fila.posicion()), Comparator.comparingInt(FilaPresente::posicion));
        texto(colChapa, fila -> fila.servicio().vehiculo().chapa());
        texto(colTipo, fila -> fila.servicio().vehiculo().tipo().toString());
        texto(colMarca, fila -> fila.servicio().vehiculo().marca());
        texto(colColor, fila -> fila.servicio().vehiculo().color());
        texto(colPropietario, fila -> fila.servicio().vehiculo().propietario());
        texto(colTelefono, fila -> fila.servicio().vehiculo().telefono());
        // Fecha, hora y tiempo se ordenan por su valor real y no por el texto mostrado.
        ordenar(colFecha, fila -> Formatos.fecha(fila.servicio().entradaEn()),
                Comparator.comparing(fila -> fila.servicio().entradaEn()));
        ordenar(colHora, fila -> Formatos.hora(fila.servicio().entradaEn()),
                Comparator.comparing(fila -> fila.servicio().entradaEn().toLocalTime()));
        ordenar(colTiempo, fila -> Formatos.duracion(fila.permanencia()) + (resaltarMasDe24 && fila.masDe24() ? "  +24 h" : ""),
                Comparator.comparing(FilaPresente::permanencia));

        lblSinResultados.getStyleClass().add("table-placeholder");
        tabla.setPlaceholder(lblSinResultados);
        ordenadas.comparatorProperty().bind(tabla.comparatorProperty());
        tabla.setItems(ordenadas);
        tabla.setRowFactory(t -> new TableRow<>() {
            @Override
            protected void updateItem(FilaPresente fila, boolean vacia) {
                super.updateItem(fila, vacia);
                pseudoClassStateChanged(MAS_DE_24, resaltarMasDe24 && !vacia && fila != null && fila.masDe24());
            }
        });
    }

    private void texto(TableColumn<FilaPresente, FilaPresente> columna, Function<FilaPresente, String> valor) {
        ordenar(columna, valor, Comparator.comparing(valor, String.CASE_INSENSITIVE_ORDER));
    }

    private void ordenar(TableColumn<FilaPresente, FilaPresente> columna, Function<FilaPresente, String> valor,
                         Comparator<FilaPresente> orden) {
        Columnas.ordenable(columna, valor, orden);
    }

    private void configurarSelectorDeVista() {
        // Siempre hay una vista elegida: pulsar la que ya está activa no la deselecciona.
        grupoVista.selectedToggleProperty().addListener((obs, anterior, actual) -> {
            if (actual == null) {
                anterior.setSelected(true);
                return;
            }
            mostrarVista(actual == tglTabla);
        });
        mostrarVista(tglTabla.isSelected());
    }

    private void mostrarVista(boolean comoTabla) {
        panelLista.setVisible(!comoTabla);
        panelLista.setManaged(!comoTabla);
        tabla.setVisible(comoTabla);
        tabla.setManaged(comoTabla);
    }

    // ---------------------------------------------------------------- acciones

    @FXML
    private void registrarEntrada() {
        Dialogos.mostrarFormulario("Registrar Entrada", "DialogoEntrada.fxml", this::refrescar);
    }

    @FXML
    private void registrarSalida() {
        // Sin vehículos presentes no tiene sentido abrir el formulario con el ComboBox vacío.
        if (parqueo.presentes().tamanio() == 0) {
            Dialogos.avisar("No hay vehículos en el parqueo.");
            return;
        }
        Dialogos.mostrarFormulario("Registrar Salida", "DialogoSalida.fxml", this::refrescar);
    }

    @FXML
    private void alternarMasDe24() {
        // Resalta en naranja, en la lista y en la tabla, los vehículos con 24 h o más; no oculta ninguno.
        resaltarMasDe24 = !resaltarMasDe24;
        btnMasDe24.setText(resaltarMasDe24 ? "Quitar Resaltado +24h" : "Mostrar Vehículos +24h");
        refrescar();
    }

    @FXML
    private void cuadrarTurno() {
        if (!Dialogos.confirmar("Cuadrar turno",
                "Se cerrará su turno y ya no podrá registrar entradas ni salidas.", "Cuadrar turno", "Cancelar")) {
            return;
        }
        Dialogos.ejecutar(() -> {
            ResumenTurno resumen = parqueo.cerrarTurno(Sesion.turno());
            Turno turno = resumen.turno();
            Sesion.establecerTurno(turno);
            String texto = "Servicios realizados: " + resumen.servicios()
                    + "\nHorario trabajado: " + Formatos.hora(turno.iniciadoEn()) + " a " + Formatos.hora(turno.finalizadoEn())
                    + "\nTotal recaudado: " + Formatos.dinero(turno.total());
            boolean salir = Dialogos.confirmar("Turno cuadrado", texto + "\n\n¿Desea cerrar sesión ahora?",
                    "Cerrar sesión", "Seguir en la aplicación");
            if (salir) {
                Navegador.cerrarSesion();
            } else {
                Navegador.mostrar(Pantalla.PRESENTES);
            }
        });
    }

    // ---------------------------------------------------------------- refresco

    /** Vuelve a leer la lista enlazada y actualiza el dibujo, la tabla, el resumen y las barras de ocupación. */
    private void refrescar() {
        actualizarOcupacion();
        LocalDateTime ahora = LocalDateTime.now();
        ListaEnlazadaVehiculos lista = soloMasDe24 ? parqueo.presentes().masDe24Horas(ahora) : parqueo.presentes();

        diagrama.mostrar(lista, ahora, soloMasDe24, resaltarMasDe24);

        FilaPresente[] nuevas = new FilaPresente[lista.tamanio()];
        int posicion = 0;
        int conMasDe24 = 0;
        for (NodoVehiculo nodo = lista.cabeza(); nodo != null; nodo = nodo.siguiente()) {
            nuevas[posicion] = new FilaPresente(posicion + 1, nodo.servicio(), ahora);
            if (nuevas[posicion].masDe24()) conMasDe24++;
            posicion++;
        }
        filas.setAll(nuevas);
        totalMostrado = nuevas.length;
        totalMasDe24 = conMasDe24;
        actualizarTextos();
    }

    private void aplicarBusqueda(String texto) {
        String buscado = texto == null ? "" : texto.trim().toLowerCase(Locale.ROOT);
        diagrama.establecerFiltro(buscado);
        filtradas.setPredicate(fila -> buscado.isEmpty()
                || fila.servicio().vehiculo().chapa().toLowerCase(Locale.ROOT).contains(buscado));
        actualizarTextos();
    }

    private void actualizarTextos() {
        boolean buscando = !txtBuscar.getText().isBlank();
        int coincidencias = filtradas.size();

        String base = totalMostrado + (totalMostrado == 1 ? " vehículo" : " vehículos")
                + (soloMasDe24 ? " con más de 24 h" : (totalMostrado == 1 ? " presente" : " presentes"));
        if (resaltarMasDe24 && !soloMasDe24) {
            base += "  ·  " + totalMasDe24 + " con más de 24 h";
        }
        if (buscando && totalMostrado > 0) {
            base += "  ·  " + coincidencias + (coincidencias == 1 ? " coincidencia" : " coincidencias");
        }
        lblResumen.setText(base);

        if (totalMostrado == 0) {
            lblSinResultados.setText(soloMasDe24 ? "No hay vehículos con más de 24 horas" : "No hay vehículos presentes");
        } else {
            lblSinResultados.setText("Ningún vehículo coincide con la chapa buscada");
        }
    }

    private void actualizarOcupacion() {
        Capacidad capacidad = parqueo.capacidad();
        actualizar(barraAutos, lblAutos, "Autos", parqueo.ocupacionAutosActual(), capacidad.autos());
        actualizar(barraMotos, lblMotos, "Motos", parqueo.ocupacionMotosActual(), capacidad.motos());
    }

    private void actualizar(ProgressBar barra, Label etiqueta, String nombre, int usados, int capacidad) {
        barra.setProgress(capacidad == 0 ? 1 : Math.min(1.0, (double) usados / capacidad));
        etiqueta.setText(nombre + ": " + usados + " de " + capacidad + " ocupados");
    }
}
