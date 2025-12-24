package com.factura.sistemafactura.controller.auth;

import com.factura.sistemafactura.config.security.CustomUserDetails;
import com.factura.sistemafactura.config.security.LegacyPasswordEncoder;
import com.factura.sistemafactura.config.security.TokenBlacklistService;
import com.factura.sistemafactura.config.security.jwt.JwtUtil;
import com.factura.sistemafactura.entity.personas.Usuario;
import com.factura.sistemafactura.repository.personas.UsuarioRepository;
import com.factura.sistemafactura.repository.seguridad.RolRepository;
import com.factura.sistemafactura.service.seguridad.LoginAttemptService;
import org.junit.jupiter.api.Test;
import org.mockito.ArgumentCaptor;
import org.springframework.core.env.Environment;
import org.springframework.security.authentication.AuthenticationManager;
import org.springframework.security.crypto.password.PasswordEncoder;

import java.lang.reflect.Method;
import java.nio.charset.StandardCharsets;
import java.security.MessageDigest;

import static org.junit.jupiter.api.Assertions.assertTrue;
import static org.mockito.Mockito.mock;
import static org.mockito.Mockito.verify;
import static org.mockito.Mockito.never;

class AuthControllerPasswordRehashTest {

    @Test
    void rehashesLegacyPlaintextToBcrypt() throws Exception {
        PasswordEncoder encoder = new LegacyPasswordEncoder();
        Usuario usuario = new Usuario();
        usuario.setPassword("plain123");
        CustomUserDetails details = new CustomUserDetails(usuario);

        UsuarioRepository usuarioRepository = mock(UsuarioRepository.class);
        AuthController controller = buildController(encoder, usuarioRepository);

        invokeUpgrade(controller, details, "plain123");

        ArgumentCaptor<Usuario> captor = ArgumentCaptor.forClass(Usuario.class);
        verify(usuarioRepository).save(captor.capture());
        assertTrue(captor.getValue().getPassword().startsWith("$2"));
    }

    @Test
    void rehashesLegacySha256ToBcrypt() throws Exception {
        PasswordEncoder encoder = new LegacyPasswordEncoder();
        Usuario usuario = new Usuario();
        usuario.setPassword(sha256Hex("secret123"));
        CustomUserDetails details = new CustomUserDetails(usuario);

        UsuarioRepository usuarioRepository = mock(UsuarioRepository.class);
        AuthController controller = buildController(encoder, usuarioRepository);

        invokeUpgrade(controller, details, "secret123");

        ArgumentCaptor<Usuario> captor = ArgumentCaptor.forClass(Usuario.class);
        verify(usuarioRepository).save(captor.capture());
        assertTrue(captor.getValue().getPassword().startsWith("$2"));
    }

    @Test
    void rehashesPrefixedSha256ToBcrypt() throws Exception {
        PasswordEncoder encoder = new LegacyPasswordEncoder();
        Usuario usuario = new Usuario();
        usuario.setPassword("{MpyN8SgakziYVYp4Ois5X4ioB27E0Y4qy+ZZMKf2VP0=}" + sha256Hex("secret123"));
        CustomUserDetails details = new CustomUserDetails(usuario);

        UsuarioRepository usuarioRepository = mock(UsuarioRepository.class);
        AuthController controller = buildController(encoder, usuarioRepository);

        invokeUpgrade(controller, details, "secret123");

        ArgumentCaptor<Usuario> captor = ArgumentCaptor.forClass(Usuario.class);
        verify(usuarioRepository).save(captor.capture());
        assertTrue(captor.getValue().getPassword().startsWith("$2"));
    }

    @Test
    void doesNotRehashWhenAlreadyBcrypt() throws Exception {
        PasswordEncoder encoder = new LegacyPasswordEncoder();
        Usuario usuario = new Usuario();
        usuario.setPassword(encoder.encode("bcrypt123"));
        CustomUserDetails details = new CustomUserDetails(usuario);

        UsuarioRepository usuarioRepository = mock(UsuarioRepository.class);
        AuthController controller = buildController(encoder, usuarioRepository);

        invokeUpgrade(controller, details, "bcrypt123");

        verify(usuarioRepository, never()).save(usuario);
    }

    private AuthController buildController(PasswordEncoder encoder, UsuarioRepository usuarioRepository) {
        return new AuthController(
                mock(AuthenticationManager.class),
                mock(JwtUtil.class),
                usuarioRepository,
                mock(RolRepository.class),
                encoder,
                new LoginAttemptService(10, 15, 15),
                new TokenBlacklistService(),
                mock(Environment.class));
    }

    private void invokeUpgrade(AuthController controller, CustomUserDetails details, String raw) throws Exception {
        Method method = AuthController.class.getDeclaredMethod(
                "upgradePasswordIfLegacy",
                CustomUserDetails.class,
                String.class);
        method.setAccessible(true);
        method.invoke(controller, details, raw);
    }

    private String sha256Hex(String value) {
        try {
            MessageDigest md = MessageDigest.getInstance("SHA-256");
            byte[] bytes = md.digest(value.getBytes(StandardCharsets.UTF_8));
            StringBuilder sb = new StringBuilder();
            for (byte b : bytes) {
                sb.append(String.format("%02x", b));
            }
            return sb.toString();
        } catch (Exception e) {
            throw new IllegalStateException(e);
        }
    }
}
