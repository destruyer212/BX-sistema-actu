package com.factura.sistemafactura.config.security;

import com.factura.sistemafactura.entity.personas.Usuario;
import com.factura.sistemafactura.entity.enums.EstadoRegistro;
import org.springframework.security.core.GrantedAuthority;
import org.springframework.security.core.authority.SimpleGrantedAuthority;
import org.springframework.security.core.userdetails.UserDetails;

import java.util.Collection;
import java.util.HashSet;
import java.util.Objects;
import java.util.Set;

public class CustomUserDetails implements UserDetails {

    private final Usuario usuario;
    private final Set<GrantedAuthority> authorities;

    public CustomUserDetails(Usuario usuario) {
        this.usuario = usuario;
        this.authorities = buildAuthorities(usuario);
    }

    @Override
    public Collection<? extends GrantedAuthority> getAuthorities() {
        return authorities;
    }

    @Override
    public String getPassword() {
        return usuario.getPassword();
    }

    @Override
    public String getUsername() {
        return usuario.getUsuario();
    }

    @Override
    public boolean isAccountNonExpired() {
        return true;
    }

    @Override
    public boolean isAccountNonLocked() {
        return true;
    }

    @Override
    public boolean isCredentialsNonExpired() {
        return true;
    }

    @Override
    public boolean isEnabled() {
        EstadoRegistro estado = usuario.getEstado();
        if (estado == null) return true;
        return !EstadoRegistro.INACTIVO.equals(estado);
    }

    public Usuario getUsuario() {
        return usuario;
    }

    private Set<GrantedAuthority> buildAuthorities(Usuario usuario) {
        Set<GrantedAuthority> result = new HashSet<>();
        if (usuario == null || usuario.getRol() == null) {
            return result;
        }
        usuario.getRol().getPermisos()
                .stream()
                .filter(Objects::nonNull)
                .forEach(p -> result.add(new SimpleGrantedAuthority(p.getCodigo())));
        String roleName = usuario.getRol().getNombre();
        if (roleName != null && !roleName.isBlank()) {
            result.add(new SimpleGrantedAuthority("ROLE_" + roleName));
            result.add(new SimpleGrantedAuthority(roleName));
        }
        return result;
    }
}
