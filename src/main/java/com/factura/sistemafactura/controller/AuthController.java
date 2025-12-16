package com.factura.sistemafactura.controller;

import com.factura.sistemafactura.config.CustomUserDetails;
import com.factura.sistemafactura.config.JwtUtil;
import com.factura.sistemafactura.dto.LoginRequest;
import com.factura.sistemafactura.dto.LoginResponse;
import com.factura.sistemafactura.entity.Usuario;
import com.factura.sistemafactura.repository.UsuarioRepository;
import org.springframework.http.ResponseEntity;
import org.springframework.security.authentication.AuthenticationManager;
import org.springframework.security.authentication.BadCredentialsException;
import org.springframework.security.authentication.DisabledException;
import org.springframework.security.authentication.UsernamePasswordAuthenticationToken;
import org.springframework.security.core.Authentication;
import org.springframework.security.core.AuthenticationException;
import org.springframework.security.crypto.password.PasswordEncoder;
import org.springframework.validation.annotation.Validated;
import org.springframework.web.bind.annotation.PostMapping;
import org.springframework.web.bind.annotation.RequestBody;
import org.springframework.web.bind.annotation.RequestMapping;
import org.springframework.web.bind.annotation.RestController;

import java.time.LocalDateTime;
import java.util.Map;

@RestController
@RequestMapping("/api")
public class AuthController {

    private final AuthenticationManager authenticationManager;
    private final JwtUtil jwtUtil;
    private final UsuarioRepository usuarioRepository;
    private final PasswordEncoder passwordEncoder;

    public AuthController(AuthenticationManager authenticationManager,
                          JwtUtil jwtUtil,
                          UsuarioRepository usuarioRepository,
                          PasswordEncoder passwordEncoder) {
        this.authenticationManager = authenticationManager;
        this.jwtUtil = jwtUtil;
        this.usuarioRepository = usuarioRepository;
        this.passwordEncoder = passwordEncoder;
    }

    @PostMapping("/login")
    public ResponseEntity<?> login(@Validated @RequestBody LoginRequest request) {
        try {
            usuarioRepository.findByUsuarioIgnoreCase(request.getUsuario())
                    .filter(u -> {
                        String estado = u.getEstado();
                        if (estado == null) return false;
                        return "inactivo".equalsIgnoreCase(estado.trim());
                    })
                    .ifPresent(u -> {
                        throw new DisabledException("Usuario inactivo");
                    });

            Authentication authentication = authenticationManager.authenticate(
                    new UsernamePasswordAuthenticationToken(request.getUsuario(), request.getContrasena())
            );

            CustomUserDetails userDetails = (CustomUserDetails) authentication.getPrincipal();
            String token = jwtUtil.generateToken(userDetails);
            return ResponseEntity.ok(new LoginResponse(token));
        } catch (DisabledException e) {
            return ResponseEntity.status(401).body(Map.of("message", "Usuario inactivo"));
        } catch (BadCredentialsException e) {
            return ResponseEntity.status(401).body(Map.of("message", "Credenciales inválidas"));
        } catch (AuthenticationException e) {
            return ResponseEntity.status(401).body(Map.of("message", "No se pudo autenticar"));
        }
    }

    @PostMapping("/seed-default-user")
    public ResponseEntity<?> crearUsuarioDefault() {
        return usuarioRepository.findByUsuario("kevin1")
                .<ResponseEntity<?>>map(u -> ResponseEntity.ok().body("Ya existe usuario kevin1"))
                .orElseGet(() -> {
                    Usuario u = new Usuario();
                    u.setUsuario("kevin1");
                    u.setPersona("Kevin");
                    u.setPassword(passwordEncoder.encode("kevin1"));
                    u.setRol("Administrador");
                    u.setEstado("Activo");
                    LocalDateTime now = LocalDateTime.now();
                    u.setFechaCreacion(now);
                    u.setFechaActualizacion(now);
                    u.setUltimaActividad(now);
                    u.setUltimoLogin(now);
                    usuarioRepository.save(u);
                    return ResponseEntity.ok().body("Usuario kevin1 creado");
                });
    }
}
