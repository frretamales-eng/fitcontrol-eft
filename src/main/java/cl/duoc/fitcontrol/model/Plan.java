package cl.duoc.fitcontrol.model;

import java.time.LocalDate;
import java.util.List;
import java.util.regex.Pattern;

/**
 * Datos comunes de todos los registros de tipo plan.
 * <p>
 * El código (PLN-###) se define al crear el plan y no se puede modificar después.
 * Los métodos set rechazan los datos inválidos con una IllegalArgumentException
 * cuyo mensaje explica el motivo.
 */
public abstract class Plan {

    /** Máximo de planes vigentes (Registrado, Activo o Suspendido) por socio. */
    public static final int LIMITE_PLANES_VIGENTES = 3;

    private static final Pattern FORMATO_CODIGO = Pattern.compile("^PLN-\\d{3}$");
    private static final Pattern FORMATO_NOMBRE = Pattern.compile("^[\\p{L} ]{3,60}$");
    private static final double DESCUENTO_RENOVACION = 0.10;

    private final String codigo;
    private String nombrePlan;
    private int mesesDuracion;
    private double cuotaBase;
    private Estado estado = Estado.Registrado;
    private LocalDate fechaInicio;
    private Socio socio;

    protected Plan(String codigo, String nombrePlan, int mesesDuracion, double cuotaBase, Socio socio) {
        if (codigo == null || codigo.isBlank()) {
            throw new IllegalArgumentException("El campo código es obligatorio.");
        }
        if (!FORMATO_CODIGO.matcher(codigo.trim()).matches()) {
            throw new IllegalArgumentException("Código inválido. Use PLN- seguido de 3 dígitos (ej.: PLN-101).");
        }
        this.codigo = codigo.trim();
        setNombrePlan(nombrePlan);
        setMesesDuracion(mesesDuracion);
        setCuotaBase(cuotaBase);
        setSocio(socio);
    }

    /** @return código del plan (no se puede modificar). */
    public String getCodigo() {
        return codigo;
    }

    public String getNombrePlan() {
        return nombrePlan;
    }

    public void setNombrePlan(String nombrePlan) {
        if (nombrePlan == null || nombrePlan.isBlank()) {
            throw new IllegalArgumentException("El campo nombre del plan es obligatorio.");
        }
        if (!FORMATO_NOMBRE.matcher(nombrePlan.trim()).matches()) {
            throw new IllegalArgumentException("El nombre debe tener entre 3 y 60 caracteres y solo letras.");
        }
        this.nombrePlan = nombrePlan.trim();
    }

    public int getMesesDuracion() {
        return mesesDuracion;
    }

    public void setMesesDuracion(int mesesDuracion) {
        if (mesesDuracion < 1 || mesesDuracion > 24) {
            throw new IllegalArgumentException("La duración debe ser un número entero entre 1 y 24 meses.");
        }
        this.mesesDuracion = mesesDuracion;
    }

    public double getCuotaBase() {
        return cuotaBase;
    }

    public void setCuotaBase(double cuotaBase) {
        if (cuotaBase <= 0) {
            throw new IllegalArgumentException("La cuota base debe ser un número mayor a 0.");
        }
        this.cuotaBase = cuotaBase;
    }

    public Estado getEstado() {
        return estado;
    }

    public void setEstado(Estado estado) {
        if (estado == null) {
            throw new IllegalArgumentException("El estado no puede estar vacío.");
        }
        this.estado = estado;
    }

    /** @return fecha de inicio (null mientras el plan está Registrado). */
    public LocalDate getFechaInicio() {
        return fechaInicio;
    }

    public void setFechaInicio(LocalDate fechaInicio) {
        this.fechaInicio = fechaInicio;
    }

    public Socio getSocio() {
        return socio;
    }

    public void setSocio(Socio socio) {
        if (socio == null) {
            throw new IllegalArgumentException("El plan debe estar asociado a un socio.");
        }
        this.socio = socio;
    }

    /** @return fecha de inicio + meses de duración (null si el plan aún no tiene fecha de inicio). */
    public LocalDate getFechaVencimiento() {
        return fechaInicio == null ? null : fechaInicio.plusMonths(mesesDuracion);
    }

    /** @return true si el plan está Registrado, Activo o Suspendido (los Vencidos no cuentan). */
    public boolean esVigente() {
        return estado != Estado.Vencido;
    }

    /** @return tipo del registro: "PlanPresencial" o "PlanOnline". */
    public abstract String getTipo();

    /** @return costo total del plan, en pesos. */
    public abstract double calcularCostoTotal();

    // ---------------------------------------------------------------- estados

    /** Registrado → Activo; asigna la fecha de inicio con la fecha del día. */
    public void activar() {
        if (estado != Estado.Registrado) {
            throw new IllegalArgumentException("Solo se puede activar un plan en estado Registrado.");
        }
        estado = Estado.Activo;
        fechaInicio = LocalDate.now();
    }

    /** Activo → Suspendido; la fecha de vencimiento no cambia. */
    public void suspender() {
        if (estado != Estado.Activo) {
            throw new IllegalArgumentException("Solo se puede suspender un plan en estado Activo.");
        }
        estado = Estado.Suspendido;
    }

    /** Suspendido → Activo, siempre que el plan no haya vencido. */
    public void reactivar() {
        if (estado != Estado.Suspendido) {
            throw new IllegalArgumentException("Solo se puede reactivar un plan en estado Suspendido.");
        }
        if (getFechaVencimiento().isBefore(LocalDate.now())) {
            throw new IllegalArgumentException("El plan ya venció; solo puede volver a Activo mediante renovación.");
        }
        estado = Estado.Activo;
    }

    /**
     * Pasa a Vencido un plan Activo o Suspendido cuya fecha de vencimiento es anterior a hoy.
     *
     * @return true si el estado cambió.
     */
    public boolean actualizarVencimiento() {
        if ((estado == Estado.Activo || estado == Estado.Suspendido)
                && getFechaVencimiento().isBefore(LocalDate.now())) {
            estado = Estado.Vencido;
            return true;
        }
        return false;
    }

    // ---------------------------------------------------------------- renovación

    public double calcularDescuentoRenovacion() {
        return calcularCostoTotal() * DESCUENTO_RENOVACION;
    }

    /** Solo se puede renovar un plan Activo o Vencido. */
    public boolean puedeRenovar() {
        return estado == Estado.Activo || estado == Estado.Vencido;
    }

    /**
     * Deja el plan Activo con la misma duración. Si estaba Activo, el nuevo período parte
     * en su fecha de vencimiento actual; si estaba Vencido, parte en la fecha del día.
     */
    public void renovar() {
        if (!puedeRenovar()) {
            throw new IllegalArgumentException("Solo se puede renovar un plan Activo o Vencido.");
        }
        fechaInicio = (estado == Estado.Activo) ? getFechaVencimiento() : LocalDate.now();
        estado = Estado.Activo;
    }

    /** @return cantidad de planes vigentes que tiene el socio con ese RUT en la lista. */
    public static long contarVigentes(List<Plan> planes, String rutSocio) {
        return planes.stream()
                .filter(p -> p.getSocio().getRut().equals(rutSocio) && p.esVigente())
                .count();
    }
}
