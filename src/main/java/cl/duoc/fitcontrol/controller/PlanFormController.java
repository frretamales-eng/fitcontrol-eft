package cl.duoc.fitcontrol.controller;

import cl.duoc.fitcontrol.dao.PersistenciaException;
import cl.duoc.fitcontrol.dao.PlanDAO;
import cl.duoc.fitcontrol.dao.PlanJdbcDAO;
import cl.duoc.fitcontrol.dao.SocioDAO;
import cl.duoc.fitcontrol.dao.SocioJdbcDAO;
import cl.duoc.fitcontrol.model.Plan;
import cl.duoc.fitcontrol.model.PlanOnline;
import cl.duoc.fitcontrol.model.PlanPresencial;
import cl.duoc.fitcontrol.model.Socio;
import javafx.collections.FXCollections;
import javafx.fxml.FXML;
import javafx.scene.control.Button;
import javafx.scene.control.CheckBox;
import javafx.scene.control.ComboBox;
import javafx.scene.control.Label;
import javafx.scene.control.TextField;
import javafx.stage.Stage;

import java.util.List;

/**
 * Controlador de la ventana secundaria: formulario para registrar o editar un plan.
 * Accede a los datos únicamente a través de las interfaces PlanDAO y SocioDAO.
 */
public class PlanFormController {

    private final PlanDAO dao = new PlanJdbcDAO();
    private final SocioDAO socioDao = new SocioJdbcDAO();

    @FXML private Label lblTitulo;
    @FXML private TextField txtCodigo;
    @FXML private ComboBox<String> cbTipo;
    @FXML private TextField txtNombrePlan;
    @FXML private TextField txtMesesDuracion;
    @FXML private TextField txtCuotaBase;
    @FXML private TextField txtRecargoCasillero;
    @FXML private ComboBox<String> cbSedeAcceso;
    @FXML private TextField txtCantidadClases;
    @FXML private ComboBox<String> cbPlataforma;
    @FXML private ComboBox<Socio> cbSocio;
    @FXML private CheckBox chkSocioNuevo;
    @FXML private TextField txtRut;
    @FXML private TextField txtNombreSocio;
    @FXML private TextField txtCorreo;
    @FXML private Button btnGuardar;

    @FXML private Label lblMensaje;

    /** Plan que se está editando; null cuando el formulario registra uno nuevo. */
    private Plan enEdicion;

    /** Plan guardado al presionar Guardar; null si se cerró sin guardar. */
    private Plan planGuardado;

    @FXML
    private void initialize() {
        cbTipo.setItems(FXCollections.observableArrayList(PlanPresencial.TIPO, PlanOnline.TIPO));
        cbTipo.valueProperty().addListener((obs, anterior, actual) -> actualizarCamposPorTipo());
        cbSedeAcceso.setItems(FXCollections.observableArrayList(PlanPresencial.SEDES));
        cbPlataforma.setItems(FXCollections.observableArrayList(PlanOnline.PLATAFORMAS));
        chkSocioNuevo.selectedProperty().addListener((obs, anterior, actual) -> actualizarCamposSocio());

        try {
            cbSocio.setItems(FXCollections.observableArrayList(socioDao.obtenerTodos()));
        } catch (PersistenciaException e) {
            mostrarError("Error al leer la información: " + e.getMessage());
        }

        actualizarCamposPorTipo();
        actualizarCamposSocio();
    }

    /** Indica el plan a editar; con null el formulario registra un plan nuevo. */
    public void setPlan(Plan plan) {
        enEdicion = plan;
        if (plan == null) {
            return;
        }
        lblTitulo.setText("Editar plan");
        txtCodigo.setText(plan.getCodigo());
        txtCodigo.setDisable(true);
        cbTipo.setValue(plan.getTipo());
        cbTipo.setDisable(true);
        txtNombrePlan.setText(plan.getNombrePlan());
        txtMesesDuracion.setText(String.valueOf(plan.getMesesDuracion()));
        txtCuotaBase.setText(formatearNumero(plan.getCuotaBase()));
        if (plan instanceof PlanPresencial presencial) {
            txtRecargoCasillero.setText(formatearNumero(presencial.getRecargoCasillero()));
            cbSedeAcceso.setValue(presencial.getSedeAcceso());
        } else if (plan instanceof PlanOnline online) {
            txtCantidadClases.setText(String.valueOf(online.getCantidadClasesVivo()));
            cbPlataforma.setValue(online.getPlataforma());
        }
        cbSocio.setItems(FXCollections.observableArrayList(plan.getSocio()));
        cbSocio.setValue(plan.getSocio());
        cbSocio.setDisable(true);
        chkSocioNuevo.setDisable(true);
    }

    /** @return el plan guardado, o null si no se guardó nada. */
    public Plan getPlanGuardado() {
        return planGuardado;
    }

    // ---------------------------------------------------------------- acciones

    @FXML
    private void onGuardar() {
        try {
            Plan plan = crearDesdeFormulario();

            if (enEdicion == null) {
                List<Plan> existentes = dao.obtenerTodos();
                if (existentes.stream().anyMatch(p -> p.getCodigo().equals(plan.getCodigo()))) {
                    throw new IllegalArgumentException("El código ingresado ya está registrado.");
                }
                if (Plan.contarVigentes(existentes, plan.getSocio().getRut()) >= Plan.LIMITE_PLANES_VIGENTES) {
                    throw new IllegalArgumentException(
                            "El socio ya tiene 3 planes vigentes; no se puede registrar otro plan.");
                }
                if (chkSocioNuevo.isSelected()) {
                    if (socioDao.obtenerTodos().stream().anyMatch(s -> s.getRut().equals(plan.getSocio().getRut()))) {
                        throw new IllegalArgumentException(
                                "El RUT ya está registrado. Selecciónelo de la lista de socios.");
                    }
                    socioDao.insertar(plan.getSocio());
                }
                dao.insertar(plan);
            } else {
                plan.setEstado(enEdicion.getEstado());
                plan.setFechaInicio(enEdicion.getFechaInicio());
                dao.actualizar(plan);
            }
            planGuardado = plan;
            cerrar();
        } catch (IllegalArgumentException | PersistenciaException e) {
            mostrarError(e.getMessage());
        }
    }

    @FXML
    private void onCancelar() {
        cerrar();
    }

    // ---------------------------------------------------------------- apoyo

    private Plan crearDesdeFormulario() {
        String tipo = cbTipo.getValue();
        if (tipo == null) {
            throw new IllegalArgumentException("Selecciona el tipo.");
        }
        String codigo = (enEdicion == null) ? txtCodigo.getText() : enEdicion.getCodigo();
        String nombrePlan = txtNombrePlan.getText();
        int meses = leerEntero(txtMesesDuracion.getText(), "duración",
                "La duración debe ser un número entero entre 1 y 24 meses.");
        double cuotaBase = leerDecimal(txtCuotaBase.getText(), "cuota base",
                "La cuota base debe ser un número mayor a 0.");
        Socio socio = obtenerSocio();

        if (PlanPresencial.TIPO.equals(tipo)) {
            double recargo = leerDecimal(txtRecargoCasillero.getText(), "recargo de casillero",
                    "El recargo de casillero debe estar entre 0 y 50.000.");
            return new PlanPresencial(codigo, nombrePlan, meses, cuotaBase, recargo, cbSedeAcceso.getValue(), socio);
        }
        int clases = leerEntero(txtCantidadClases.getText(), "cantidad de clases",
                "La cantidad de clases debe ser un número entero entre 1 y 60.");
        return new PlanOnline(codigo, nombrePlan, meses, cuotaBase, clases, cbPlataforma.getValue(), socio);
    }

    /** @return el socio elegido de la lista o el socio nuevo ingresado en el formulario. */
    private Socio obtenerSocio() {
        if (chkSocioNuevo.isSelected()) {
            return new Socio(txtRut.getText(), txtNombreSocio.getText(), txtCorreo.getText());
        }
        Socio socio = cbSocio.getValue();
        if (socio == null) {
            throw new IllegalArgumentException("Seleccione un socio de la lista o registre uno nuevo.");
        }
        return socio;
    }

    private int leerEntero(String texto, String campo, String mensajeError) {
        if (texto == null || texto.isBlank()) {
            throw new IllegalArgumentException("El campo " + campo + " es obligatorio.");
        }
        try {
            return Integer.parseInt(texto.trim());
        } catch (NumberFormatException e) {
            throw new IllegalArgumentException(mensajeError);
        }
    }

    private double leerDecimal(String texto, String campo, String mensajeError) {
        if (texto == null || texto.isBlank()) {
            throw new IllegalArgumentException("El campo " + campo + " es obligatorio.");
        }
        try {
            return Double.parseDouble(texto.trim().replace(',', '.'));
        } catch (NumberFormatException e) {
            throw new IllegalArgumentException(mensajeError);
        }
    }

    /** Habilita solo los campos propios del tipo elegido. */
    private void actualizarCamposPorTipo() {
        boolean esTipo1 = PlanPresencial.TIPO.equals(cbTipo.getValue());
        boolean esTipo2 = PlanOnline.TIPO.equals(cbTipo.getValue());
        txtRecargoCasillero.setDisable(!esTipo1);
        cbSedeAcceso.setDisable(!esTipo1);
        txtCantidadClases.setDisable(!esTipo2);
        cbPlataforma.setDisable(!esTipo2);
    }

    /** Socio existente (lista) o socio nuevo (campos de texto). */
    private void actualizarCamposSocio() {
        boolean nuevo = chkSocioNuevo.isSelected();
        cbSocio.setDisable(nuevo);
        txtRut.setDisable(!nuevo);
        txtNombreSocio.setDisable(!nuevo);
        txtCorreo.setDisable(!nuevo);
    }

    private String formatearNumero(double numero) {
        return numero == Math.rint(numero) ? String.valueOf((long) numero) : String.valueOf(numero);
    }

    private void cerrar() {
        ((Stage) btnGuardar.getScene().getWindow()).close();
    }

    private void mostrarError(String mensaje) {
        lblMensaje.setStyle("-fx-padding: 8 10 8 10; -fx-background-color: #fbeeee; "
                + "-fx-border-color: #e0a3a3; -fx-text-fill: #8a1f1f;");
        lblMensaje.setText(mensaje);
    }
}
