package cl.duoc.fitcontrol.dao;

import cl.duoc.fitcontrol.conexion.ConexionBD;
import cl.duoc.fitcontrol.model.Socio;

import java.sql.Connection;
import java.sql.PreparedStatement;
import java.sql.ResultSet;
import java.sql.SQLException;
import java.util.ArrayList;
import java.util.List;

/**
 * Implementación JDBC (MySQL) de SocioDAO.
 */
public class SocioJdbcDAO implements SocioDAO {

    @Override
    public List<Socio> obtenerTodos() throws PersistenciaException {
        String sql = "SELECT rut, nombre_completo, correo FROM socio ORDER BY nombre_completo";
        List<Socio> socios = new ArrayList<>();
        try (Connection conexion = ConexionBD.getConnection();
             PreparedStatement sentencia = conexion.prepareStatement(sql);
             ResultSet resultado = sentencia.executeQuery()) {

            while (resultado.next()) {
                socios.add(new Socio(resultado.getString("rut"),
                        resultado.getString("nombre_completo"),
                        resultado.getString("correo")));
            }
        } catch (SQLException | IllegalArgumentException e) {
            throw new PersistenciaException("No se pudo obtener la lista de socios.", e);
        }
        return socios;
    }

    @Override
    public void insertar(Socio socio) throws PersistenciaException {
        String sql = "INSERT INTO socio (rut, nombre_completo, correo) VALUES (?, ?, ?)";
        try (Connection conexion = ConexionBD.getConnection();
             PreparedStatement sentencia = conexion.prepareStatement(sql)) {

            sentencia.setString(1, socio.getRut());
            sentencia.setString(2, socio.getNombreCompleto());
            sentencia.setString(3, socio.getCorreo());
            sentencia.executeUpdate();
        } catch (SQLException e) {
            throw new PersistenciaException("No se pudo registrar el socio.", e);
        }
    }
}
