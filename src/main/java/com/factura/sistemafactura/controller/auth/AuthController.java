package com.factura.sistemafactura.controller.auth;

import com.factura.sistemafactura.config.security.CustomUserDetails;
import com.factura.sistemafactura.config.security.TokenBlacklistService;
import com.factura.sistemafactura.config.security.jwt.JwtUtil;
import com.factura.sistemafactura.dto.auth.LoginRequest;
import com.factura.sistemafactura.dto.auth.LoginResponse;
import com.factura.sistemafactura.entity.seguridad.Rol;
import com.factura.sistemafactura.entity.personas.Usuario;
import com.factura.sistemafactura.entity.enums.EstadoRegistro;
import com.factura.sistemafactura.repository.personas.UsuarioRepository;
import com.factura.sistemafactura.repository.seguridad.RolRepository;
import com.factura.sistemafactura.service.seguridad.LoginAttemptService;
import org.slf4j.Logger;
import org.slf4j.LoggerFactory;
import org.springframework.core.env.Environment;
import org.springframework.core.env.Profiles;
import org.springframework.http.HttpHeaders;
import org.springframework.http.ResponseEntity;
import org.springframework.security.access.prepost.PreAuthorize;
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
import javax.servlet.http.Cookie;

@RestController
@RequestMapping("/api")
public class AuthController {

    private static final Logger log = LoggerFactory.getLogger(AuthController.class);

    private final AuthenticationManager authenticationManager;
    private final JwtUtil jwtUtil;
    private final UsuarioRepository usuarioRepository;
    private final RolRepository rolRepository;
    private final PasswordEncoder passwordEncoder;
    private final LoginAttemptService loginAttemptService;
    private final TokenBlacklistService tokenBlacklistService;
    private final Environment environment;

    public AuthController(AuthenticationManager authenticationManager,
            JwtUtil jwtUtil,
            UsuarioRepository usuarioRepository,
            RolRepository rolRepository,
            PasswordEncoder passwordEncoder,
            LoginAttemptService loginAttemptService,
            TokenBlacklistService tokenBlacklistService,
            Environment environment) {
        this.authenticationManager = authenticationManager;
        this.jwtUtil = jwtUtil;
        this.usuarioRepository = usuarioRepository;
        this.rolRepository = rolRepository;
        this.passwordEncoder = passwordEncoder;
        this.loginAttemptService = loginAttemptService;
        this.tokenBlacklistService = tokenBlacklistService;
        this.environment = environment;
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
                        "message", "Demasiados intentos. Inténtalo más tarde."));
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
            upgradePasswordIfLegacy(userDetails, request.getContrasena());
            String token = jwtUtil.generateToken(userDetails);
            boolean secureCookie = resolveSecureCookie(httpRequest);
            String sameSite = secureCookie ? "Strict" : "Lax";
            ResponseCookie cookie = ResponseCookie.from("AUTH_TOKEN", token)
                    .httpOnly(true)
                    .secure(secureCookie)
                    .sameSite(sameSite)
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
    public ResponseEntity<?> logout(HttpServletRequest request) {
        blacklistIfPresent(request);
        return buildLogoutResponse(request);
    }

    @PostMapping("/auth/logout")
    public ResponseEntity<?> logoutAuth(HttpServletRequest request) {
        blacklistIfPresent(request);
        return buildLogoutResponse(request);
    }

    private ResponseEntity<?> buildLogoutResponse(HttpServletRequest request) {
        boolean secureCookie = resolveSecureCookie(request);
        String sameSite = secureCookie ? "Strict" : "Lax";
        ResponseCookie clear = ResponseCookie.from("AUTH_TOKEN", "")
                .httpOnly(true)
                .secure(secureCookie)
                .sameSite(sameSite)
                .path("/")
                .maxAge(0)
                .build();
        return ResponseEntity.ok()
                .header(HttpHeaders.SET_COOKIE, clear.toString())
                .body(Map.of("message", "Sesión cerrada"));
    }

    @PostMapping("/seed-default-user")
    @PreAuthorize("hasAuthority('ROLE_ADMINISTRADOR') or hasAuthority('ADMINISTRADOR')")
    public ResponseEntity<?> crearUsuarioDefault() {
        if (!isSeedEnabled()) {
            return ResponseEntity.status(404).body("Not Found");
        }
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

    private boolean isSeedEnabled() {
        String raw = environment.getProperty("app.security.seed.enabled");
        if (raw == null) {
            return false;
        }
        return Boolean.parseBoolean(raw);
    }

    private boolean resolveSecureCookie(HttpServletRequest request) {
        String raw = environment.getProperty("app.security.cookie.secure");
        if (raw != null) {
            return Boolean.parseBoolean(raw);
        }
        if (request != null) {
            return request.isSecure();
        }
        return !environment.acceptsProfiles(Profiles.of("dev"));
    }

    private void blacklistIfPresent(HttpServletRequest request) {
        String token = resolveToken(request);
        if (token == null) {
            return;
        }
        try {
            tokenBlacklistService.blacklist(token, jwtUtil.extractExpiration(token));
        } catch (Exception ignored) {
            // token invalido o expirado
        }
    }

    private String resolveToken(HttpServletRequest request) {
        if (request == null) {
            return null;
        }
        String authHeader = request.getHeader(HttpHeaders.AUTHORIZATION);
        if (authHeader != null && authHeader.startsWith("Bearer ")) {
            return authHeader.substring(7);
        }
        if (request.getCookies() == null) {
            return null;
        }
        for (Cookie cookie : request.getCookies()) {
            if ("AUTH_TOKEN".equals(cookie.getName())) {
                return cookie.getValue();
            }
        }
        return null;
    }

    private void upgradePasswordIfLegacy(CustomUserDetails userDetails, String rawPassword) {
        if (userDetails == null || rawPassword == null) {
            return;
        }
        Usuario usuario = userDetails.getUsuario();
        if (usuario == null || usuario.getPassword() == null) {
            return;
        }
        Long userId = usuario.getId();
        if (!isActivo(usuario)) {
            log.info("[AUTH_REHASH_SKIP] userId={} reason=INACTIVO", userId);
            return;
        }
        String current = usuario.getPassword();
        if (isBcryptHash(current)) {
            log.info("[AUTH_REHASH_SKIP] userId={} reason=ALREADY_BCRYPT", userId);
            return;
        }
        if (!passwordEncoder.matches(rawPassword, current)) {
            log.info("[AUTH_REHASH_SKIP] userId={} reason=LEGACY_NO_MATCH", userId);
            return;
        }
        try {
            usuario.setPassword(passwordEncoder.encode(rawPassword));
            usuarioRepository.save(usuario);
            log.info("[AUTH_REHASH] userId={} from=LEGACY to=BCRYPT", userId);
        } catch (Exception e) {
            String ex = e.getClass().getSimpleName();
            log.error("[AUTH_REHASH_FAIL] userId={} reason=SAVE_FAILED ex={}", userId, ex);
        }
    }

    private boolean isBcryptHash(String value) {
        if (value == null) {
            return false;
        }
        return value.startsWith("$2a$") || value.startsWith("$2b$") || value.startsWith("$2y$");
    }

    private boolean isActivo(Usuario usuario) {
        if (usuario == null) {
            return false;
        }
        EstadoRegistro estado = usuario.getEstado();
        return estado == EstadoRegistro.ACTIVO;
    }
}
