package com.factura.sistemafactura.controller.mantenimiento;

import com.factura.sistemafactura.dto.usuario.AsignarRolRequest;
import com.factura.sistemafactura.dto.usuario.PermisoResponse;
import com.factura.sistemafactura.dto.usuario.UsuarioRequest;
import com.factura.sistemafactura.dto.usuario.UsuarioResponse;
import com.factura.sistemafactura.dto.usuario.UsuarioRolHistorialResponse;
import com.factura.sistemafactura.service.personas.UsuarioService;
import org.springframework.data.domain.Page;
import org.springframework.data.domain.Pageable;
import org.springframework.http.ResponseEntity;
import org.springframework.security.core.Authentication;
import org.springframework.security.access.prepost.PreAuthorize;
import org.springframework.validation.annotation.Validated;
import org.springframework.web.bind.annotation.*;

import java.util.List;
import java.util.Map;

@RestController
@RequestMapping("/api/usuarios")
public class UsuarioController {

    private final UsuarioService usuarioService;

    public UsuarioController(UsuarioService usuarioService) {
        this.usuarioService = usuarioService;
    }

    @GetMapping
    @PreAuthorize("hasAuthority('USUARIO_GESTIONAR')")
    public ResponseEntity<Page<UsuarioResponse>> listar(Pageable pageable) {
        return ResponseEntity.ok(usuarioService.listarUsuarios(pageable));
    }

    @PostMapping
    @PreAuthorize("hasAuthority('USUARIO_GESTIONAR')")
    public ResponseEntity<UsuarioResponse> crear(@Validated @RequestBody UsuarioRequest request) {
        return ResponseEntity.ok(usuarioService.crearUsuario(request));
    }

    @PutMapping("/{id}")
    @PreAuthorize("hasAuthority('USUARIO_GESTIONAR')")
    public ResponseEntity<UsuarioResponse> actualizar(@PathVariable Long id,
            @Validated @RequestBody UsuarioRequest request) {
        return ResponseEntity.ok(usuarioService.actualizarUsuario(id, request));
    }

    @PostMapping("/{id}/toggle-estado")
    @PreAuthorize("hasAuthority('USUARIO_GESTIONAR')")
    public ResponseEntity<UsuarioResponse> toggleEstado(@PathVariable Long id) {
        return ResponseEntity.ok(usuarioService.toggleEstado(id));
    }

    @GetMapping("/me")
    @PreAuthorize("isAuthenticated()")
    public ResponseEntity<?> current(Authentication authentication) {
        if (authentication == null || authentication.getName() == null) {
            return ResponseEntity.status(401).body(Map.of("message", "No autenticado"));
        }
        return ResponseEntity.ok(Map.of("usuario", authentication.getName()));
    }

    @GetMapping("/me/permisos")
    @PreAuthorize("isAuthenticated()")
    public ResponseEntity<List<PermisoResponse>> permisosActuales(Authentication authentication) {
        return ResponseEntity.ok(usuarioService.obtenerPermisosDeUsuario(authentication.getName()));
    }

    @GetMapping("/existe")
    @PreAuthorize("hasAuthority('USUARIO_GESTIONAR')")
    public ResponseEntity<Map<String, Object>> existe(@RequestParam("username") String username,
                                                      @RequestParam(value = "excluirId", required = false) Long excluirId) {
        boolean existe = usuarioService.existeUsuario(username, excluirId);
        return ResponseEntity.ok(Map.of("existe", existe));
    }

    @PutMapping("/{id}/rol")
    @PreAuthorize("hasAuthority('ROL_GESTIONAR')")
    public ResponseEntity<UsuarioResponse> asignarRol(@PathVariable Long id,
            @Validated @RequestBody AsignarRolRequest request) {
        return ResponseEntity.ok(usuarioService.asignarRol(id, request.getRolId(), request.getMotivo()));
    }

    @GetMapping("/{id}/rol-historial")
    @PreAuthorize("hasAuthority('ROL_GESTIONAR')")
    public ResponseEntity<List<UsuarioRolHistorialResponse>> historialRol(@PathVariable Long id) {
        return ResponseEntity.ok(usuarioService.obtenerHistorialRol(id));
    }
}
