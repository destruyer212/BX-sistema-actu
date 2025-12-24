package com.factura.sistemafactura.controller.mantenimiento;

import com.factura.sistemafactura.dto.usuario.PermisoResponse;
import com.factura.sistemafactura.dto.usuario.RolResponse;
import com.factura.sistemafactura.dto.usuario.ActualizarPermisosRolRequest;
import com.factura.sistemafactura.service.seguridad.RolService;
import org.springframework.http.ResponseEntity;
import org.springframework.security.access.prepost.PreAuthorize;
import org.springframework.web.bind.annotation.GetMapping;
import org.springframework.web.bind.annotation.PathVariable;
import org.springframework.web.bind.annotation.PutMapping;
import org.springframework.web.bind.annotation.RequestBody;
import org.springframework.web.bind.annotation.RequestMapping;
import org.springframework.web.bind.annotation.RestController;

import java.util.List;

@RestController
@RequestMapping("/api")
public class RolController {

    private final RolService rolService;

    public RolController(RolService rolService) {
        this.rolService = rolService;
    }

    @GetMapping("/roles")
    @PreAuthorize("hasAuthority('ROL_GESTIONAR')")
    public ResponseEntity<List<RolResponse>> listarRoles() {
        return ResponseEntity.ok(rolService.listarRoles());
    }

    @GetMapping("/permisos")
    @PreAuthorize("hasAuthority('PERMISO_GESTIONAR')")
    public ResponseEntity<List<PermisoResponse>> listarPermisos() {
        return ResponseEntity.ok(rolService.listarPermisos());
    }

    @PutMapping("/roles/{id}/permisos")
    @PreAuthorize("hasAnyAuthority('ROL_GESTIONAR','PERMISO_GESTIONAR')")
    public ResponseEntity<RolResponse> actualizarPermisos(@PathVariable Long id,
            @RequestBody ActualizarPermisosRolRequest request) {
        return ResponseEntity.ok(rolService.actualizarPermisos(id, request.getPermisoIds()));
    }
}
