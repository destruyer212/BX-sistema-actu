package com.factura.sistemafactura.controller.mantenimiento;

import com.factura.sistemafactura.dto.catalogos.CatalogoItemResponse;
import com.factura.sistemafactura.service.ubigeo.UbigeoService;
import org.springframework.http.ResponseEntity;
import org.springframework.web.bind.annotation.GetMapping;
import org.springframework.web.bind.annotation.RequestMapping;
import org.springframework.web.bind.annotation.RequestParam;
import org.springframework.web.bind.annotation.RestController;

import java.util.List;

@RestController
@RequestMapping("/api/ubicaciones")
public class UbigeoController {

    private final UbigeoService ubigeoService;

    public UbigeoController(UbigeoService ubigeoService) {
        this.ubigeoService = ubigeoService;
    }

    @GetMapping("/departamentos")
    public ResponseEntity<List<CatalogoItemResponse>> listarDepartamentos() {
        return ResponseEntity.ok(ubigeoService.listarDepartamentos());
    }

    @GetMapping("/provincias")
    public ResponseEntity<List<CatalogoItemResponse>> listarProvincias(@RequestParam("departamentoId") Long departamentoId) {
        return ResponseEntity.ok(ubigeoService.listarProvincias(departamentoId));
    }

    @GetMapping("/distritos")
    public ResponseEntity<List<CatalogoItemResponse>> listarDistritos(@RequestParam("provinciaId") Long provinciaId) {
        return ResponseEntity.ok(ubigeoService.listarDistritos(provinciaId));
    }
}
