package cl.duoc.fitcontrol.model;

import java.util.List;

/**
 * Plan online.
 * <p>
 * Costo total: (cuota base × meses de duración) − (clases en vivo × $200),
 * con un mínimo de una cuota base.
 */
public class PlanOnline extends Plan implements Renovable {

    public static final String TIPO = "PlanOnline";
    public static final List<String> PLATAFORMAS = List.of("Zoom", "Meet", "AppPropia");
    private static final double DESCUENTO_POR_CLASE = 200;

    private int cantidadClasesVivo;
    private String plataforma;

    public PlanOnline(String codigo, String nombrePlan, int mesesDuracion, double cuotaBase,
                      int cantidadClasesVivo, String plataforma, Socio socio) {
        super(codigo, nombrePlan, mesesDuracion, cuotaBase, socio);
        setCantidadClasesVivo(cantidadClasesVivo);
        setPlataforma(plataforma);
    }

    public int getCantidadClasesVivo() {
        return cantidadClasesVivo;
    }

    public void setCantidadClasesVivo(int cantidadClasesVivo) {
        if (cantidadClasesVivo < 1 || cantidadClasesVivo > 60) {
            throw new IllegalArgumentException("La cantidad de clases debe ser un número entero entre 1 y 60.");
        }
        this.cantidadClasesVivo = cantidadClasesVivo;
    }

    public String getPlataforma() {
        return plataforma;
    }

    public void setPlataforma(String plataforma) {
        if (plataforma == null || !PLATAFORMAS.contains(plataforma)) {
            throw new IllegalArgumentException("Seleccione una opción de la lista.");
        }
        this.plataforma = plataforma;
    }

    @Override
    public String getTipo() {
        return TIPO;
    }

    @Override
    public double calcularCostoTotal() {
        double costo = getCuotaBase() * getMesesDuracion() - cantidadClasesVivo * DESCUENTO_POR_CLASE;
        return Math.max(costo, getCuotaBase());
    }
}
