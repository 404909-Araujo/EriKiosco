package org.example.erikiosco.services;

/**
 * Respaldo de los datos en formato abierto (un CSV por tabla dentro de un ZIP).
 *
 * <p>No reemplaza al backup de la base: en SQL Server ese lo hace el sistema y en PostgreSQL lo hace el
 * proveedor. Esto le da al dueño del kiosco una copia que puede abrir con Excel, mandarle al contador
 * o guardar en Drive, sin depender de nadie.
 */
public interface ExportacionService {

    /** Arma el ZIP en memoria y lo devuelve listo para descargar. */
    byte[] respaldoCsv();
}
