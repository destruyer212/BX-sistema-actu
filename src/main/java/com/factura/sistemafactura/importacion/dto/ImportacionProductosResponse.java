package com.factura.sistemafactura.importacion.dto;

import java.util.ArrayList;
import java.util.List;

public class ImportacionProductosResponse {

    private int totalFilas;
    private int insertados;
    private int rechazados;
    private boolean dryRun;
    private List<ImportacionErrorItem> errores = new ArrayList<>();
    private List<ImportacionItemInsertado> itemsInsertados = new ArrayList<>();

    public int getTotalFilas() {
        return totalFilas;
    }

    public void setTotalFilas(int totalFilas) {
        this.totalFilas = totalFilas;
    }

    public int getInsertados() {
        return insertados;
    }

    public void setInsertados(int insertados) {
        this.insertados = insertados;
    }

    public int getRechazados() {
        return rechazados;
    }

    public void setRechazados(int rechazados) {
        this.rechazados = rechazados;
    }

    public boolean isDryRun() {
        return dryRun;
    }

    public void setDryRun(boolean dryRun) {
        this.dryRun = dryRun;
    }

    public List<ImportacionErrorItem> getErrores() {
        return errores;
    }

    public void setErrores(List<ImportacionErrorItem> errores) {
        this.errores = errores;
    }

    public List<ImportacionItemInsertado> getItemsInsertados() {
        return itemsInsertados;
    }

    public void setItemsInsertados(List<ImportacionItemInsertado> itemsInsertados) {
        this.itemsInsertados = itemsInsertados;
    }
}
