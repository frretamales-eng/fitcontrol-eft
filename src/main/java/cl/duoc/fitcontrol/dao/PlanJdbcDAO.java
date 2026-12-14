package cl.duoc.fitcontrol.dao;

import cl.duoc.fitcontrol.conexion.ConexionBD;
import cl.duoc.fitcontrol.model.Estado;
import cl.duoc.fitcontrol.model.Plan;
import cl.duoc.fitcontrol.model.PlanOnline;
import cl.duoc.fitcontrol.model.PlanPresencial;
import cl.duoc.fitcontrol.model.Socio;

import java.sql.Connection;
import java.sql.Date;
import java.sql.PreparedStatement;
import java.sql.ResultSet;
import java.sql.SQLException;
import java.sql.Types;
import java.util.ArrayList;
import java.util.List;

/**
 * Implementación JDBC (MySQL) de PlanDAO.
 */
public class PlanJdbcDAO implements PlanDAO {

    // Deben coincidir con los datos de la tabla tipo_plan.
    private static final int ID_TIPO_PRESENCIAL = 1;
    private static final int ID_TIPO_ONLINE = 2;

    @Override
    public List<Plan> obtenerTodos() throws PersistenciaException {
        String sql = "SELECT p.codigo, p.id_tipo, p.nombre_plan, p.meses_duracion, p.cuota_base, p.estado, "
                + "p.fecha_inicio, p.recargo_casillero, p.sede_acceso, p.cantidad_clases_vivo, p.plataforma, "
                + "s.rut, s.nombre_completo, s.correo "
                + "FROM plan p JOIN socio s ON s.rut = p.rut_socio ORDER BY p.codigo";
        List<Plan> planes = new ArrayList<>();
        try (Connection conexion = ConexionBD.getConnection();
             PreparedStatement sentencia = conexion.prepareStatement(sql);
             ResultSet resultado = sentencia.executeQuery()) {

            while (resultado.next()) {
                planes.add(crearPlan(resultado));
            }
        } catch (SQLException | IllegalArgumentException e) {
            throw new PersistenciaException("No se pudo obtener la lista de planes.", e);
        }
        return planes;
    }

    @Override
    public void insertar(Plan plan) throws PersistenciaException {
        String sql = "INSERT INTO plan (id_tipo, nombre_plan, meses_duracion, cuota_base, estado, fecha_inicio, "
                + "recargo_casillero, sede_acceso, cantidad_clases_vivo, plataforma, codigo, rut_socio) "
                + "VALUES (?, ?, ?, ?, ?, ?, ?, ?, ?, ?, ?, ?)";
        try (Connection conexion = ConexionBD.getConnection();
             PreparedStatement sentencia = conexion.prepareStatement(sql)) {

            asignarDatos(sentencia, plan);
            sentencia.setString(11, plan.getCodigo());
            sentencia.setString(12, plan.getSocio().getRut());
            sentencia.executeUpdate();
        } catch (SQLException e) {
            throw new PersistenciaException("No se pudo registrar el plan.", e);
        }
    }

    @Override
    public void actualizar(Plan plan) throws PersistenciaException {
        String sql = "UPDATE plan SET id_tipo = ?, nombre_plan = ?, meses_duracion = ?, cuota_base = ?, "
                + "estado = ?, fecha_inicio = ?, recargo_casillero = ?, sede_acceso = ?, "
                + "cantidad_clases_vivo = ?, plataforma = ? WHERE codigo = ?";
        try (Connection conexion = ConexionBD.getConnection();
             PreparedStatement sentencia = conexion.prepareStatement(sql)) {

            asignarDatos(sentencia, plan);
            sentencia.setString(11, plan.getCodigo());
            if (sentencia.executeUpdate() == 0) {
                throw new PersistenciaException("No se pudo editar: el plan ya no existe.");
            }
        } catch (SQLException e) {
            throw new PersistenciaException("No se pudo actualizar el plan.", e);
        }
    }

    @Override
    public void eliminar(String codigo) throws PersistenciaException {
        String sql = "DELETE FROM plan WHERE codigo = ?";
        try (Connection conexion = ConexionBD.getConnection();
             PreparedStatement sentencia = conexion.prepareStatement(sql)) {

            sentencia.setString(1, codigo);
            if (sentencia.executeUpdate() == 0) {
                throw new PersistenciaException("No se pudo eliminar: el plan ya no existe.");
            }
        } catch (SQLException e) {
            throw new PersistenciaException("No se pudo eliminar el plan.", e);
        }
    }

    /** Convierte la fila actual en un PlanPresencial o un PlanOnline, según su id_tipo. */
    private Plan crearPlan(ResultSet fila) throws SQLException, PersistenciaException {
        int idTipo = fila.getInt("id_tipo");
        String codigo = fila.getString("codigo");
        String nombrePlan = fila.getString("nombre_plan");
        int meses = fila.getInt("meses_duracion");
        double cuotaBase = fila.getDouble("cuota_base");
        Socio socio = new Socio(fila.getString("rut"), fila.getString("nombre_completo"), fila.getString("correo"));

        Plan plan;
        if (idTipo == ID_TIPO_PRESENCIAL) {
            plan = new PlanPresencial(codigo, nombrePlan, meses, cuotaBase,
                    fila.getDouble("recargo_casillero"),
                    fila.getString("sede_acceso"), socio);
        } else if (idTipo == ID_TIPO_ONLINE) {
            plan = new PlanOnline(codigo, nombrePlan, meses, cuotaBase,
                    fila.getInt("cantidad_clases_vivo"),
                    fila.getString("plataforma"), socio);
        } else {
            throw new PersistenciaException("Tipo de plan desconocido: " + idTipo);
        }
        plan.setEstado(Estado.valueOf(fila.getString("estado")));
        Date fechaInicio = fila.getDate("fecha_inicio");
        plan.setFechaInicio(fechaInicio == null ? null : fechaInicio.toLocalDate());
        return plan;
    }

    /** Asigna los parámetros 1 a 10, comunes a INSERT y UPDATE. */
    private void asignarDatos(PreparedStatement sentencia, Plan plan)
            throws SQLException, PersistenciaException {
        sentencia.setString(2, plan.getNombrePlan());
        sentencia.setInt(3, plan.getMesesDuracion());
        sentencia.setDouble(4, plan.getCuotaBase());
        sentencia.setString(5, plan.getEstado().name());
        if (plan.getFechaInicio() == null) {
            sentencia.setNull(6, Types.DATE);
        } else {
            sentencia.setDate(6, Date.valueOf(plan.getFechaInicio()));
        }

        if (plan instanceof PlanPresencial presencial) {
            sentencia.setInt(1, ID_TIPO_PRESENCIAL);
            sentencia.setDouble(7, presencial.getRecargoCasillero());
            sentencia.setString(8, presencial.getSedeAcceso());
            sentencia.setNull(9, Types.INTEGER);
            sentencia.setNull(10, Types.VARCHAR);
        } else if (plan instanceof PlanOnline online) {
            sentencia.setInt(1, ID_TIPO_ONLINE);
            sentencia.setNull(7, Types.DECIMAL);
            sentencia.setNull(8, Types.VARCHAR);
            sentencia.setInt(9, online.getCantidadClasesVivo());
            sentencia.setString(10, online.getPlataforma());
        } else {
            throw new PersistenciaException("Tipo de plan no soportado: " + plan.getTipo());
        }
    }
}
