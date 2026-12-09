package com.example.comercializadoraangel.data;

/**
 * Unidad III: documento que se guarda en Firebase Realtime Database (nodo "solicitudes_reposicion").
 * Firebase exige un constructor público sin parámetros y campos públicos (o getters/setters).
 */
public class SolicitudReposicion {

    public String sku;
    public String producto;
    public int cantidad;
    public String prioridad;
    public String observacion;
    public String solicitadoPor;
    public String fecha;

    public SolicitudReposicion() {
        // requerido por Firebase para leer los datos
    }

    public SolicitudReposicion(String sku, String producto, int cantidad, String prioridad,
                               String observacion, String solicitadoPor, String fecha) {
        this.sku = sku;
        this.producto = producto;
        this.cantidad = cantidad;
        this.prioridad = prioridad;
        this.observacion = observacion;
        this.solicitadoPor = solicitadoPor;
        this.fecha = fecha;
    }
}
