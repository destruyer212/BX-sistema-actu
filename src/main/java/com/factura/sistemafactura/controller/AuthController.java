package com.factura.sistemafactura.controller;

import com.factura.sistemafactura.config.CustomUserDetails;
import com.factura.sistemafactura.config.JwtUtil;
import com.factura.sistemafactura.dto.LoginRequest;
import com.factura.sistemafactura.dto.LoginResponse;
import com.factura.sistemafactura.entity.Rol;
import com.factura.sistemafactura.entity.Usuario;
import com.factura.sistemafactura.entity.EstadoRegistro;
import com.factura.sistemafactura.repository.UsuarioRepository;
import com.factura.sistemafactura.repository.RolRepository;
import com.factura.sistemafactura.service.security.LoginAttemptService;
import org.springframework.http.HttpHeaders;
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
import org.springframework.http.ResponseCookie;
import javax.servlet.http.HttpServletRequest;

@RestController
@RequestMapping("/api")
public class AuthController {

    private final AuthenticationManager authenticationManager;
    private final JwtUtil jwtUtil;
    private final UsuarioRepository usuarioRepository;
    private final RolRepository rolRepository;
    private final PasswordEncoder passwordEncoder;
    private final LoginAttemptService loginAttemptService;

    public AuthController(AuthenticationManager authenticationManager,
            JwtUtil jwtUtil,
            UsuarioRepository usuarioRepository,
            RolRepository rolRepository,
            PasswordEncoder passwordEncoder,
            LoginAttemptService loginAttemptService) {
        this.authenticationManager = authenticationManager;
        this.jwtUtil = jwtUtil;
        this.usuarioRepository = usuarioRepository;
        this.rolRepository = rolRepository;
        this.passwordEncoder = passwordEncoder;
        this.loginAttemptService = loginAttemptService;
    }

    @PostMapping("/login")
    public ResponseEntity<?> login(@Validated @RequestBody LoginRequest request,
            HttpServletRequest httpRequest) {
        String username = request.getUsuario();
        String clientIp = resolveClientIp(httpRequest);
        String key = buildAttemptKey(username, clientIp);
        try {
            if (loginAttemptService.isBlocked(key)) {
                return ResponseEntity.status(429).body(Map.of(
                        "message", "Demasiados intentos. Inténtalo en unos minutos.",
                        "blocked", true,
                        "lockMinutes", loginAttemptService.getLockMinutes()));
            }

            usuarioRepository.findByUsuarioIgnoreCase(request.getUsuario())
                    .filter(u -> EstadoRegistro.INACTIVO.equals(u.getEstado()))
                    .ifPresent(u -> {
                        throw new DisabledException("Usuario inactivo");
                    });

            Authentication authentication = authenticationManager.authenticate(
                    new UsernamePasswordAuthenticationToken(request.getUsuario(), request.getContrasena()));
            loginAttemptService.registerSuccess(key);

            CustomUserDetails userDetails = (CustomUserDetails) authentication.getPrincipal();
            String token = jwtUtil.generateToken(userDetails);
            ResponseCookie cookie = ResponseCookie.from("AUTH_TOKEN", token)
                    .httpOnly(true)
                    .secure(false) // cambiar a true si usas HTTPS
                    .sameSite("Lax")
                    .path("/")
                    .maxAge(jwtUtil.getExpirationSeconds())
                    .build();
            return ResponseEntity.ok()
                    .header(HttpHeaders.SET_COOKIE, cookie.toString())
                    .body(new LoginResponse(token));
        } catch (DisabledException e) {
            loginAttemptService.registerFailure(key);
            int remaining = loginAttemptService.getRemainingAttempts(key);
            return ResponseEntity.status(401).body(Map.of(
                    "message", "Usuario inactivo. Intentos restantes: " + remaining,
                    "remainingAttempts", remaining));
        } catch (BadCredentialsException e) {
            loginAttemptService.registerFailure(key);
            int remaining = loginAttemptService.getRemainingAttempts(key);
            return ResponseEntity.status(401).body(Map.of(
                    "message", "Credenciales inválidas. Intentos restantes: " + remaining,
                    "remainingAttempts", remaining));
        } catch (AuthenticationException e) {
            loginAttemptService.registerFailure(key);
            int remaining = loginAttemptService.getRemainingAttempts(key);
            return ResponseEntity.status(401).body(Map.of(
                    "message", "No se pudo autenticar. Intentos restantes: " + remaining,
                    "remainingAttempts", remaining));
        }
    }

    private String resolveClientIp(HttpServletRequest request) {
        String forwarded = request.getHeader("X-Forwarded-For");
        if (forwarded != null && !forwarded.isBlank()) {
            return forwarded.split(",")[0].trim();
        }
        return request.getRemoteAddr();
    }

    private String buildAttemptKey(String username, String ip) {
        String user = username == null ? "" : username.trim().toLowerCase();
        String addr = ip == null ? "unknown" : ip.trim().toLowerCase();
        return user + "|" + addr;
    }

    @PostMapping("/logout")
    public ResponseEntity<?> logout() {
        return buildLogoutResponse();
    }

    @PostMapping("/auth/logout")
    public ResponseEntity<?> logoutAuth(HttpServletRequest request) {
        String authHeader = request.getHeader(HttpHeaders.AUTHORIZATION);
        if (authHeader != null && authHeader.startsWith("Bearer ")) {
            String token = authHeader.substring(7);
            // Si existiera blacklist, invalidar aqui sin loguear el token.
        }
        return buildLogoutResponse();
    }

    private ResponseEntity<?> buildLogoutResponse() {
        ResponseCookie clear = ResponseCookie.from("AUTH_TOKEN", "")
                .httpOnly(true)
                .secure(false) // poner true en HTTPS
                .sameSite("Lax")
                .path("/")
                .maxAge(0)
                .build();
        return ResponseEntity.ok()
                .header(HttpHeaders.SET_COOKIE, clear.toString())
                .body(Map.of("message", "Sesión cerrada"));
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
            Rol adminRol = rolRepository.findByNombreIgnoreCase("ADMINISTRADOR")
                    .orElseThrow(() -> new IllegalStateException("Configura primero el rol ADMINISTRADOR"));
            u.setRol(adminRol);
            u.setEstado(EstadoRegistro.ACTIVO);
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
