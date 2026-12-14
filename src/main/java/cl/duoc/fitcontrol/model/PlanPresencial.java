package cl.duoc.fitcontrol.model;

import java.util.List;

/**
 * Plan presencial.
 * <p>
 * Costo total: (cuota base × meses de duración) + recargo de casillero.
 * El recargo se cobra una sola vez por todo el plan.
 */
public class PlanPresencial extends Plan implements Renovable {

    public static final String TIPO = "PlanPresencial";
    public static final List<String> SEDES = List.of("Central", "Norte", "Sur");
    private static final double RECARGO_MAXIMO = 50000;

    private double recargoCasillero;
    private String sedeAcceso;

    public PlanPresencial(String codigo, String nombrePlan, int mesesDuracion, double cuotaBase,
                          double recargoCasillero, String sedeAcceso, Socio socio) {
        super(codigo, nombrePlan, mesesDuracion, cuotaBase, socio);
        setRecargoCasillero(recargoCasillero);
        setSedeAcceso(sedeAcceso);
    }

    public double getRecargoCasillero() {
        return recargoCasillero;
    }

    public void setRecargoCasillero(double recargoCasillero) {
        if (recargoCasillero < 0 || recargoCasillero > RECARGO_MAXIMO) {
            throw new IllegalArgumentException("El recargo de casillero debe estar entre 0 y 50.000.");
        }
        this.recargoCasillero = recargoCasillero;
    }

    public String getSedeAcceso() {
        return sedeAcceso;
    }

    public void setSedeAcceso(String sedeAcceso) {
        if (sedeAcceso == null || !SEDES.contains(sedeAcceso)) {
            throw new IllegalArgumentException("Seleccione una opción de la lista.");
        }
        this.sedeAcceso = sedeAcceso;
    }

    @Override
    public String getTipo() {
        return TIPO;
    }

    @Override
    public double calcularCostoTotal() {
        return getCuotaBase() * getMesesDuracion() + recargoCasillero;
    }
}
