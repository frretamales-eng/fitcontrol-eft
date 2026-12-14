package cl.duoc.fitcontrol.controller;

import cl.duoc.fitcontrol.App;
import cl.duoc.fitcontrol.dao.PersistenciaException;
import cl.duoc.fitcontrol.dao.PlanDAO;
import cl.duoc.fitcontrol.dao.PlanJdbcDAO;
import cl.duoc.fitcontrol.model.Estado;
import cl.duoc.fitcontrol.model.Plan;
import javafx.beans.property.SimpleStringProperty;
import javafx.collections.FXCollections;
import javafx.collections.ObservableList;
import javafx.collections.transformation.FilteredList;
import javafx.fxml.FXML;
import javafx.fxml.FXMLLoader;
import javafx.scene.Scene;
import javafx.scene.control.Alert;
import javafx.scene.control.Button;
import javafx.scene.control.ButtonType;
import javafx.scene.control.Label;
import javafx.scene.control.TableColumn;
import javafx.scene.control.TableView;
import javafx.scene.control.TextField;
import javafx.stage.Modality;
import javafx.stage.Stage;

import java.io.IOException;
import java.util.List;
import java.util.Locale;

/**
 * Controlador de la ventana principal: búsqueda, tabla y área de mensajes.
 * El formulario de registro y edición se abre en una ventana secundaria (PlanFormController).
 * Accede a los datos únicamente a través de la interfaz PlanDAO.
 */
public class MainController {

    private final PlanDAO dao = new PlanJdbcDAO();

    private static final Locale LOCALE_CL = Locale.forLanguageTag("es-CL");

    @FXML private TextField txtBuscar;
    @FXML private Button btnRenovar;

    @FXML private TableView<Plan> tabla;
    @FXML private TableColumn<Plan, String> colCodigo;
    @FXML private TableColumn<Plan, String> colTipo;
    @FXML private TableColumn<Plan, String> colSocio;
    @FXML private TableColumn<Plan, String> colEstado;
    @FXML private TableColumn<Plan, String> colCosto;

    @FXML private Label lblMensaje;

    private final ObservableList<Plan> planes = FXCollections.observableArrayList();
    private FilteredList<Plan> filtrados;

    @FXML
    private void initialize() {
        colCodigo.setCellValueFactory(c -> new SimpleStringProperty(c.getValue().getCodigo()));
        colTipo.setCellValueFactory(c -> new SimpleStringProperty(c.getValue().getTipo()));
        colSocio.setCellValueFactory(c -> new SimpleStringProperty(c.getValue().getSocio().toString()));
        colEstado.setCellValueFactory(c -> new SimpleStringProperty(c.getValue().getEstado().name()));
        colCosto.setCellValueFactory(c ->
                new SimpleStringProperty(formatearCosto(c.getValue().calcularCostoTotal())));
        tabla.setPlaceholder(new Label("No hay planes para mostrar."));

        // Búsqueda en tiempo real por código del plan o datos del socio
        filtrados = new FilteredList<>(planes, p -> true);
        tabla.setItems(filtrados);
        txtBuscar.textProperty().addListener((obs, anterior, actual) ->
                filtrados.setPredicate(p -> coincide(p, actual)));

        tabla.getSelectionModel().selectedItemProperty().addListener((obs, anterior, actual) -> actualizarBotonRenovar());

        actualizarBotonRenovar();
        cargarTabla();
    }

    // ---------------------------------------------------------------- acciones

    @FXML
    private void onRegistrar() {
        abrirFormulario(null);
    }

    @FXML
    private void onEditar() {
        Plan seleccionado = seleccionar("editar");
        if (seleccionado != null) {
            abrirFormulario(seleccionado);
        }
    }

    @FXML
    private void onEliminar() {
        Plan seleccionado = seleccionar("eliminar");
        if (seleccionado == null) {
            return;
        }
        if (!confirmar("¿Eliminar el plan " + seleccionado.getCodigo() + "? Esta acción no se puede deshacer.")) {
            return;
        }
        try {
            dao.eliminar(seleccionado.getCodigo());
            cargarTabla();
            mostrarExito(describir(seleccionado) + " eliminado correctamente.");
        } catch (PersistenciaException e) {
            mostrarError(e.getMessage());
        }
    }

    @FXML
    private void onActivar() {
        Plan seleccionado = seleccionar("activar");
        if (seleccionado != null) {
            cambiarEstado(seleccionado, seleccionado::activar, "activado");
        }
    }

    @FXML
    private void onSuspender() {
        Plan seleccionado = seleccionar("suspender");
        if (seleccionado != null) {
            cambiarEstado(seleccionado, seleccionado::suspender, "suspendido");
        }
    }

    @FXML
    private void onReactivar() {
        Plan seleccionado = seleccionar("reactivar");
        if (seleccionado != null) {
            cambiarEstado(seleccionado, seleccionado::reactivar, "reactivado");
        }
    }

    @FXML
    private void onRenovar() {
        Plan seleccionado = seleccionar("renovar");
        if (seleccionado == null) {
            return;
        }
        try {
            // Un plan Vencido no cuenta como vigente; al renovarse vuelve a contar
            if (seleccionado.getEstado() == Estado.Vencido
                    && Plan.contarVigentes(dao.obtenerTodos(), seleccionado.getSocio().getRut())
                            >= Plan.LIMITE_PLANES_VIGENTES) {
                throw new IllegalArgumentException(
                        "El socio ya tiene 3 planes vigentes; no se puede renovar este plan.");
            }
            double costo = seleccionado.calcularCostoTotal();
            double descuento = seleccionado.calcularDescuentoRenovacion();
            if (!confirmar("Costo del plan: " + formatearCosto(costo)
                    + "\nDescuento por renovación (10 %): " + formatearCosto(descuento)
                    + "\nCosto con descuento: " + formatearCosto(costo - descuento)
                    + "\n\n¿Renovar el plan " + seleccionado.getCodigo() + "?")) {
                return;
            }
            seleccionado.renovar();
            dao.actualizar(seleccionado);
            cargarTabla();
            mostrarExito(describir(seleccionado) + " renovado correctamente.");
        } catch (IllegalArgumentException | PersistenciaException e) {
            cargarTabla();
            mostrarError(e.getMessage());
        }
    }

    // ---------------------------------------------------------------- apoyo

    /** Abre la ventana secundaria para registrar (plan == null) o editar un plan. */
    private void abrirFormulario(Plan plan) {
        try {
            FXMLLoader loader = new FXMLLoader(App.class.getResource("view/plan-form-view.fxml"));
            Scene escena = new Scene(loader.load());
            PlanFormController formulario = loader.getController();
            formulario.setPlan(plan);

            Stage ventana = new Stage();
            ventana.setTitle(plan == null ? "Registrar plan" : "Editar plan");
            ventana.initModality(Modality.APPLICATION_MODAL);
            ventana.initOwner(tabla.getScene().getWindow());
            ventana.setScene(escena);
            ventana.showAndWait();

            Plan guardado = formulario.getPlanGuardado();
            cargarTabla();
            if (guardado != null) {
                mostrarExito(describir(guardado) + (plan == null ? " registrado" : " actualizado")
                        + " correctamente.");
            }
        } catch (IOException e) {
            mostrarError("No se pudo abrir el formulario.");
        }
    }

    /** Aplica el cambio de estado al plan y guarda el resultado. */
    private void cambiarEstado(Plan plan, Runnable cambio, String resultado) {
        try {
            cambio.run();
            dao.actualizar(plan);
            cargarTabla();
            mostrarExito(describir(plan) + " " + resultado + " correctamente.");
        } catch (IllegalArgumentException | PersistenciaException e) {
            cargarTabla();
            mostrarError(e.getMessage());
        }
    }

    /**
     * Vuelve a leer todos los registros desde el almacenamiento y los muestra en la tabla.
     * Los planes Activos o Suspendidos cuya fecha de vencimiento ya pasó se guardan como Vencidos.
     */
    private void cargarTabla() {
        try {
            List<Plan> lista = dao.obtenerTodos();
            for (Plan plan : lista) {
                if (plan.actualizarVencimiento()) {
                    dao.actualizar(plan);
                }
            }
            planes.setAll(lista);
        } catch (PersistenciaException e) {
            planes.clear();
            mostrarError("Error al leer la información: " + e.getMessage());
        }
    }

    private Plan seleccionar(String accion) {
        Plan seleccionado = tabla.getSelectionModel().getSelectedItem();
        if (seleccionado == null) {
            mostrarError("Selecciona un plan de la tabla para " + accion + ".");
        }
        return seleccionado;
    }

    private boolean coincide(Plan plan, String texto) {
        if (texto == null || texto.isBlank()) {
            return true;
        }
        String buscado = texto.trim().toLowerCase();
        return plan.getCodigo().toLowerCase().contains(buscado)
                || plan.getSocio().getRut().toLowerCase().contains(buscado)
                || plan.getSocio().getNombreCompleto().toLowerCase().contains(buscado);
    }

    /** El botón Renovar plan solo se habilita si el plan seleccionado puede renovarse. */
    private void actualizarBotonRenovar() {
        Plan seleccionado = tabla.getSelectionModel().getSelectedItem();
        btnRenovar.setDisable(seleccionado == null || !seleccionado.puedeRenovar());
    }

    private boolean confirmar(String mensaje) {
        Alert alerta = new Alert(Alert.AlertType.CONFIRMATION, mensaje, ButtonType.YES, ButtonType.NO);
        alerta.setHeaderText(null);
        alerta.getDialogPane().getStylesheets().add(App.class.getResource("view/style.css").toExternalForm());
        return alerta.showAndWait().filter(boton -> boton == ButtonType.YES).isPresent();
    }

    private String describir(Plan registro) {
        return registro.getCodigo() + " (" + registro.getTipo() + ")";
    }

    private String formatearCosto(double costo) {
        return String.format(LOCALE_CL, "$%,.0f", costo);
    }

    private void mostrarExito(String mensaje) {
        mostrarMensaje(mensaje, "#eef5ec", "#a9cfa1", "#1e4620");
    }

    private void mostrarError(String mensaje) {
        mostrarMensaje(mensaje, "#fbeeee", "#e0a3a3", "#8a1f1f");
    }

    private void mostrarMensaje(String mensaje, String fondo, String borde, String texto) {
        lblMensaje.setStyle("-fx-padding: 8 10 8 10; -fx-background-color: " + fondo
                + "; -fx-border-color: " + borde + "; -fx-text-fill: " + texto + ";");
        lblMensaje.setText(mensaje);
    }
}
