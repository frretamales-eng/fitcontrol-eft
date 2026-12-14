package cl.duoc.fitcontrol.dao;

import cl.duoc.fitcontrol.model.Socio;

import java.util.List;

/**
 * Operaciones de almacenamiento de socios que utiliza la ventana.
 */
public interface SocioDAO {

    /**
     * @return todos los socios almacenados.
     */
    List<Socio> obtenerTodos() throws PersistenciaException;

    /**
     * Guarda un socio nuevo.
     */
    void insertar(Socio socio) throws PersistenciaException;
}
