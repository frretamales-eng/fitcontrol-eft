package cl.duoc.fitcontrol.model;

/**
 * Comportamiento asociado a: renovar el plan.
 */
public interface Renovable {

    /** @return monto de descuento por renovar el plan (10 % del costo total). */
    double calcularDescuentoRenovacion();

    boolean puedeRenovar();

    void renovar();
}
