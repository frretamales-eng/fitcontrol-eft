package cl.duoc.fitcontrol.model;

import java.util.regex.Pattern;

/**
 * Entidad relacionada: un socio puede tener varios planes.
 * <p>
 * Los métodos set rechazan los datos inválidos con una IllegalArgumentException
 * cuyo mensaje explica el motivo.
 */
public class Socio {

    private static final Pattern FORMATO_RUT = Pattern.compile("^\\d{7,8}-[\\dKk]$");
    private static final Pattern FORMATO_NOMBRE = Pattern.compile("^[\\p{L} ]{3,60}$");
    private static final Pattern FORMATO_CORREO = Pattern.compile("^[\\w.+-]+@[\\w-]+(\\.[\\w-]+)*\\.[A-Za-z]{2,}$");

    private String rut;
    private String nombreCompleto;
    private String correo;

    public Socio(String rut, String nombreCompleto, String correo) {
        setRut(rut);
        setNombreCompleto(nombreCompleto);
        setCorreo(correo);
    }

    public String getRut() {
        return rut;
    }

    public void setRut(String rut) {
        if (rut == null || rut.isBlank()) {
            throw new IllegalArgumentException("El campo RUT es obligatorio.");
        }
        String valor = rut.trim().toUpperCase();
        if (!FORMATO_RUT.matcher(valor).matches() || !digitoVerificadorCorrecto(valor)) {
            throw new IllegalArgumentException(
                    "RUT inválido. Ingréselo sin puntos y con guion (ej.: 12345678-5) y revise el dígito verificador.");
        }
        this.rut = valor;
    }

    public String getNombreCompleto() {
        return nombreCompleto;
    }

    public void setNombreCompleto(String nombreCompleto) {
        if (nombreCompleto == null || nombreCompleto.isBlank()) {
            throw new IllegalArgumentException("El campo nombre completo es obligatorio.");
        }
        if (!FORMATO_NOMBRE.matcher(nombreCompleto.trim()).matches()) {
            throw new IllegalArgumentException("El nombre debe tener entre 3 y 60 caracteres y solo letras.");
        }
        this.nombreCompleto = nombreCompleto.trim();
    }

    public String getCorreo() {
        return correo;
    }

    public void setCorreo(String correo) {
        if (correo == null || correo.isBlank()) {
            throw new IllegalArgumentException("El campo correo es obligatorio.");
        }
        if (!FORMATO_CORREO.matcher(correo.trim()).matches()) {
            throw new IllegalArgumentException("Correo inválido. Use el formato nombre@dominio.cl.");
        }
        this.correo = correo.trim();
    }

    /** Dígito verificador del RUT según módulo 11. */
    private static boolean digitoVerificadorCorrecto(String rut) {
        String[] partes = rut.split("-");
        String cuerpo = partes[0];
        char digito = partes[1].charAt(0);
        int suma = 0;
        int factor = 2;
        for (int i = cuerpo.length() - 1; i >= 0; i--) {
            suma += Character.getNumericValue(cuerpo.charAt(i)) * factor;
            factor = (factor == 7) ? 2 : factor + 1;
        }
        int resto = 11 - (suma % 11);
        char esperado = (resto == 11) ? '0' : (resto == 10) ? 'K' : (char) ('0' + resto);
        return digito == esperado;
    }

    @Override
    public String toString() {
        return rut + " - " + nombreCompleto;
    }
}
