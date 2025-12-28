package com.factura.sistemafactura.dto.dashboard;

import java.math.BigDecimal;
import java.util.List;

public class DashboardSeriesResponse {

    private List<String> labels;
    private List<BigDecimal> values;
    private String message;

    public DashboardSeriesResponse() {
    }

    public DashboardSeriesResponse(List<String> labels, List<BigDecimal> values) {
        this.labels = labels;
        this.values = values;
    }

    public DashboardSeriesResponse(List<String> labels, List<BigDecimal> values, String message) {
        this.labels = labels;
        this.values = values;
        this.message = message;
    }

    public List<String> getLabels() {
        return labels;
    }

    public void setLabels(List<String> labels) {
        this.labels = labels;
    }

    public List<BigDecimal> getValues() {
        return values;
    }

    public void setValues(List<BigDecimal> values) {
        this.values = values;
    }

    public String getMessage() {
        return message;
    }

    public void setMessage(String message) {
        this.message = message;
    }
}
