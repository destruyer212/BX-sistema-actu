package com.factura.sistemafactura.controller.view;

import com.factura.sistemafactura.entity.facturacion.ComprobanteVenta;
import com.factura.sistemafactura.repository.facturacion.ComprobanteVentaRepository;
import org.springframework.stereotype.Controller;
import org.springframework.ui.Model;
import org.springframework.web.bind.annotation.GetMapping;
import org.springframework.web.bind.annotation.PathVariable;
import org.springframework.web.bind.annotation.RequestMapping;

@Controller
@RequestMapping("/facturas")
public class FacturaViewController {

    private final ComprobanteVentaRepository repository;

    public FacturaViewController(ComprobanteVentaRepository repository) {
        this.repository = repository;
    }

    @GetMapping("/{id}")
    public String verFactura(@PathVariable Long id, Model model) {

        ComprobanteVenta comp = repository.findById(id)
                .orElseThrow(() -> new RuntimeException("Comprobante no encontrado"));

        model.addAttribute("comp", comp);
        return "frontend/pages/factura/factura";
    }
}
