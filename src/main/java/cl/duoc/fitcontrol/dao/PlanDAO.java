package cl.duoc.fitcontrol.dao;

import cl.duoc.fitcontrol.model.Plan;

import java.util.List;

/**
 * Operaciones de almacenamiento de planes que utiliza la ventana.
 * <p>
 * Si una operación no puede completarse, lanza PersistenciaException con un
 * mensaje que indica qué operación falló; la ventana muestra ese mensaje en el
 * área de mensajes.
 */
public interface PlanDAO {

    /**
     * @return todos los planes almacenados, cada uno como objeto de su tipo
     *         (PlanPresencial o PlanOnline), con todos sus datos y su socio.
     */
    List<Plan> obtenerTodos() throws PersistenciaException;

    /**
     * Guarda un plan nuevo con todos sus datos, incluidos los propios de su tipo.
     * El socio del plan debe estar almacenado.
     */
    void insertar(Plan plan) throws PersistenciaException;

    /**
     * Modifica todos los datos del plan que tiene el mismo código (el código no cambia).
     */
    void actualizar(Plan plan) throws PersistenciaException;

    /**
     * Elimina el plan con el código indicado.
     */
    void eliminar(String codigo) throws PersistenciaException;
}
