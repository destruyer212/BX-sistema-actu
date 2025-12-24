package com.factura.sistemafactura.entity.facturacion;

import javax.persistence.Column;
import javax.persistence.Entity;
import javax.persistence.FetchType;
import javax.persistence.GeneratedValue;
import javax.persistence.GenerationType;
import javax.persistence.Id;
import javax.persistence.JoinColumn;
import javax.persistence.ManyToOne;
import javax.persistence.Table;
import javax.persistence.UniqueConstraint;
import java.math.BigDecimal;

@Entity
@Table(name = "comprobante_pago_detalle",
        uniqueConstraints = @UniqueConstraint(name = "uk_comprobante_pago_detalle",
                columnNames = {"pago_id", "cuota_id"}))
public class ComprobantePagoDetalle {

    @Id
    @GeneratedValue(strategy = GenerationType.IDENTITY)
    private Long id;

    @ManyToOne(fetch = FetchType.LAZY, optional = false)
    @JoinColumn(name = "pago_id", nullable = false)
    private ComprobantePago pago;

    @ManyToOne(fetch = FetchType.LAZY, optional = false)
    @JoinColumn(name = "cuota_id", nullable = false)
    private ComprobanteCuota cuota;

    @Column(name = "monto_aplicado", nullable = false, precision = 12, scale = 2)
    private BigDecimal montoAplicado;

    public Long getId() {
        return id;
    }

    public void setId(Long id) {
        this.id = id;
    }

    public ComprobantePago getPago() {
        return pago;
    }

    public void setPago(ComprobantePago pago) {
        this.pago = pago;
    }

    public ComprobanteCuota getCuota() {
        return cuota;
    }

    public void setCuota(ComprobanteCuota cuota) {
        this.cuota = cuota;
    }

    public BigDecimal getMontoAplicado() {
        return montoAplicado;
    }

    public void setMontoAplicado(BigDecimal montoAplicado) {
        this.montoAplicado = montoAplicado;
    }
}
