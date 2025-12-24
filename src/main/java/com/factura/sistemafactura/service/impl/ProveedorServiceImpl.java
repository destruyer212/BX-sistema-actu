package com.factura.sistemafactura.service.impl;

import com.factura.sistemafactura.config.security.CustomUserDetails;
import com.factura.sistemafactura.dto.catalogos.CatalogoItemResponse;
import com.factura.sistemafactura.dto.personas.proveedores.ProveedorCatalogosResponse;
import com.factura.sistemafactura.dto.catalogos.CuentaBancariaRequest;
import com.factura.sistemafactura.dto.personas.proveedores.ProveedorRequest;
import com.factura.sistemafactura.dto.personas.proveedores.ProveedorResponse;
import com.factura.sistemafactura.entity.catalogos.Banco;
import com.factura.sistemafactura.entity.enums.EstadoRegistro;
import com.factura.sistemafactura.dto.personas.proveedores.CuentaExport;
import com.factura.sistemafactura.dto.personas.proveedores.ProveedorExportResponse;
import com.factura.sistemafactura.entity.personas.Proveedor;
import com.factura.sistemafactura.entity.personas.ProveedorCuentaBancaria;
import com.factura.sistemafactura.entity.catalogos.TipoDocumento;
import com.factura.sistemafactura.entity.catalogos.TipoPersona;
import com.factura.sistemafactura.entity.catalogos.TipoProveedor;
import com.factura.sistemafactura.entity.personas.Usuario;
import com.factura.sistemafactura.mapper.personas.ProveedorMapper;
import com.factura.sistemafactura.repository.catalogos.BancoRepository;
import com.factura.sistemafactura.repository.personas.ProveedorCuentaBancariaRepository;
import com.factura.sistemafactura.repository.personas.ProveedorRepository;
import com.factura.sistemafactura.repository.catalogos.TipoDocumentoRepository;
import com.factura.sistemafactura.repository.catalogos.TipoPersonaRepository;
import com.factura.sistemafactura.repository.catalogos.TipoProveedorRepository;
import com.factura.sistemafactura.repository.personas.UsuarioRepository;
import com.factura.sistemafactura.service.personas.ProveedorService;
import org.springframework.security.core.Authentication;
import org.springframework.security.core.context.SecurityContextHolder;
import org.springframework.stereotype.Service;
import org.springframework.transaction.annotation.Transactional;

import java.util.ArrayList;
import java.util.Collections;
import java.util.HashSet;
import java.util.List;
import java.util.Locale;
import java.util.Set;
import java.util.stream.Collectors;

@Service
public class ProveedorServiceImpl implements ProveedorService {

    private final ProveedorRepository proveedorRepository;
    private final TipoProveedorRepository tipoProveedorRepository;
    private final TipoPersonaRepository tipoPersonaRepository;
    private final TipoDocumentoRepository tipoDocumentoRepository;
    private final BancoRepository bancoRepository;
    private final ProveedorCuentaBancariaRepository proveedorCuentaBancariaRepository;
    private final UsuarioRepository usuarioRepository;

    public ProveedorServiceImpl(ProveedorRepository proveedorRepository,
                                TipoProveedorRepository tipoProveedorRepository,
                                TipoPersonaRepository tipoPersonaRepository,
                                TipoDocumentoRepository tipoDocumentoRepository,
                                BancoRepository bancoRepository,
                                UsuarioRepository usuarioRepository,
                                ProveedorCuentaBancariaRepository proveedorCuentaBancariaRepository) {
        this.proveedorRepository = proveedorRepository;
        this.tipoProveedorRepository = tipoProveedorRepository;
        this.tipoPersonaRepository = tipoPersonaRepository;
        this.tipoDocumentoRepository = tipoDocumentoRepository;
        this.bancoRepository = bancoRepository;
        this.proveedorCuentaBancariaRepository = proveedorCuentaBancariaRepository;
        this.usuarioRepository = usuarioRepository;
    }

    @Override
    @Transactional(readOnly = true)
    public List<ProveedorResponse> listar(String termino, String estado) {
        String filtro = termino == null ? "" : termino.trim().toLowerCase(Locale.ROOT);
        return proveedorRepository.findAll().stream()
                .filter(p -> matchesTexto(p, filtro))
                .filter(p -> matchesEstado(p, estado))
                .map(ProveedorMapper::toResponse)
                .collect(Collectors.toList());
    }

    @Override
    @Transactional(readOnly = true)
    public ProveedorCatalogosResponse obtenerCatalogos() {
        ProveedorCatalogosResponse response = new ProveedorCatalogosResponse();
        response.setTiposDocumento(tipoDocumentoRepository.findByEstado(EstadoRegistro.ACTIVO)
                .stream()
                .map(this::mapCatalogo)
                .collect(Collectors.toList()));
        response.setTiposPersona(tipoPersonaRepository.findByEstado(EstadoRegistro.ACTIVO)
                .stream()
                .map(this::mapCatalogo)
                .collect(Collectors.toList()));
        response.setTiposProveedor(tipoProveedorRepository.findByEstado(EstadoRegistro.ACTIVO)
                .stream()
                .map(this::mapCatalogo)
                .collect(Collectors.toList()));
        response.setBancos(bancoRepository.findByEstado(EstadoRegistro.ACTIVO)
                .stream()
                .map(this::mapCatalogo)
                .collect(Collectors.toList()));
        return response;
    }

    @Override
    @Transactional
    public ProveedorResponse crear(ProveedorRequest request) {
        Proveedor proveedor = new Proveedor();
        TipoProveedor tipoProveedor = obtenerTipoProveedor(request.getTipoProveedorId());
        TipoPersona tipoPersona = obtenerTipoPersona(request.getTipoPersonaId());
        TipoDocumento tipoDocumento = obtenerTipoDocumento(request.getTipoDocumentoId());
        ProveedorMapper.updateEntityFromRequest(request, proveedor, tipoProveedor, tipoPersona, tipoDocumento);
        validarDatosUnicos(request, null);
        Usuario actual = obtenerUsuarioActual();
        if (actual == null) {
            throw new IllegalStateException("No se pudo resolver el usuario autenticado");
        }
        proveedor.setCreadoPor(actual);
        proveedor.setEditadoPor(actual);
        sincronizarCuentas(proveedor, request.getCuentas(), actual);
        if (proveedor.getEstado() == null) {
            proveedor.setEstado(EstadoRegistro.ACTIVO);
        }
        return ProveedorMapper.toResponse(proveedorRepository.save(proveedor));
    }

    @Override
    @Transactional
    public ProveedorResponse actualizar(Long id, ProveedorRequest request) {
        Proveedor proveedor = proveedorRepository.findById(id)
                .orElseThrow(() -> new IllegalArgumentException("Proveedor no encontrado"));
        // ya no validamos duplicado de documento para permitir varias empresas por la misma identidad
        TipoProveedor tipoProveedor = obtenerTipoProveedor(request.getTipoProveedorId());
        TipoPersona tipoPersona = obtenerTipoPersona(request.getTipoPersonaId());
        TipoDocumento tipoDocumento = obtenerTipoDocumento(request.getTipoDocumentoId());
        ProveedorMapper.updateEntityFromRequest(request, proveedor, tipoProveedor, tipoPersona, tipoDocumento);
        validarDatosUnicos(request, proveedor.getId());
        Usuario actual = obtenerUsuarioActual();
        if (actual != null) {
            proveedor.setEditadoPor(actual);
        }
        sincronizarCuentas(proveedor, request.getCuentas(), actual);
        return ProveedorMapper.toResponse(proveedorRepository.save(proveedor));
    }

    @Override
    @Transactional
    public ProveedorResponse toggleEstado(Long id) {
        Proveedor proveedor = proveedorRepository.findById(id)
                .orElseThrow(() -> new IllegalArgumentException("Proveedor no encontrado"));
        EstadoRegistro nuevo = EstadoRegistro.ACTIVO.equals(proveedor.getEstado()) ? EstadoRegistro.INACTIVO : EstadoRegistro.ACTIVO;
        proveedor.setEstado(nuevo);
        Usuario actual = obtenerUsuarioActual();
        if (actual != null) {
            proveedor.setEditadoPor(actual);
        }
        return ProveedorMapper.toResponse(proveedorRepository.save(proveedor));
    }

    @Override
    @Transactional(readOnly = true)
    public List<ProveedorExportResponse> exportar() {
        return proveedorRepository.findAll().stream()
            .map(this::mapToExportResponse)
            .collect(Collectors.toList());
    }

    private void validarDatosUnicos(ProveedorRequest request, Long excluirProveedorId) {
        if (request == null) {
            return;
        }
        validarTelefonoUnico(request.getTelefono(), excluirProveedorId);
        validarCelularUnico(request.getCelular(), excluirProveedorId);
        validarCorreoUnico(request.getCorreo(), excluirProveedorId);
        validarCuentaUnica(request.getCuentas(), excluirProveedorId);
    }

    private void validarTelefonoUnico(String telefono, Long excluirId) {
        String valor = normalizarTexto(telefono);
        if (valor.isBlank()) {
            return;
        }
        proveedorRepository.findByTelefono(valor)
                .filter(p -> excluirId == null || !p.getId().equals(excluirId))
                .ifPresent(p -> {
                    throw new IllegalArgumentException("Este teléfono ya está asignado a otro proveedor");
                });
    }

    private void validarCelularUnico(String celular, Long excluirId) {
        String valor = normalizarTexto(celular);
        if (valor.isBlank()) {
            return;
        }
        proveedorRepository.findByCelular(valor)
                .filter(p -> excluirId == null || !p.getId().equals(excluirId))
                .ifPresent(p -> {
                    throw new IllegalArgumentException("Este celular ya está asignado a otro proveedor");
                });
    }

    private void validarCorreoUnico(String correo, Long excluirId) {
        String valor = normalizarTexto(correo);
        if (valor.isBlank()) {
            return;
        }
        proveedorRepository.findByCorreo(valor)
                .filter(p -> excluirId == null || !p.getId().equals(excluirId))
                .ifPresent(p -> {
                    throw new IllegalArgumentException("Este correo ya está asignado a otro proveedor");
                });
    }

    private void validarCuentaUnica(List<CuentaBancariaRequest> cuentas, Long excluirProveedorId) {
        if (cuentas == null || cuentas.isEmpty()) {
            return;
        }
        Set<String> revisadas = new HashSet<>();
        for (CuentaBancariaRequest req : cuentas) {
            String clave = normalizarTexto(req.getNumeroCuenta());
            if (clave.isBlank() || revisadas.contains(clave)) {
                continue;
            }
            revisadas.add(clave);
            proveedorCuentaBancariaRepository.findByNumeroCuenta(clave)
                    .filter(c -> c.getProveedor() != null && (excluirProveedorId == null || !c.getProveedor().getId().equals(excluirProveedorId)))
                    .ifPresent(c -> {
                        throw new IllegalArgumentException("El número de cuenta ya pertenece a otro proveedor");
                    });
        }
    }

    private String normalizarTexto(String valor) {
        return valor == null ? "" : valor.trim();
    }

    private TipoProveedor obtenerTipoProveedor(Long id) {
        return tipoProveedorRepository.findById(id)
                .orElseThrow(() -> new IllegalArgumentException("Tipo de proveedor no encontrado"));
    }

    private TipoPersona obtenerTipoPersona(Long id) {
        return tipoPersonaRepository.findById(id)
                .orElseThrow(() -> new IllegalArgumentException("Tipo de persona no encontrado"));
    }

    private TipoDocumento obtenerTipoDocumento(Long id) {
        return tipoDocumentoRepository.findById(id)
                .orElseThrow(() -> new IllegalArgumentException("Tipo de documento no encontrado"));
    }

    private Banco obtenerBanco(Long id) {
        return bancoRepository.findById(id)
                .orElseThrow(() -> new IllegalArgumentException("Banco no encontrado"));
    }

    private CatalogoItemResponse mapCatalogo(Object entidad) {
        if (entidad instanceof TipoDocumento) {
            TipoDocumento tipo = (TipoDocumento) entidad;
            return new CatalogoItemResponse(tipo.getId(), tipo.getCodigo(), tipo.getNombre());
        }
        if (entidad instanceof TipoPersona) {
            TipoPersona tipo = (TipoPersona) entidad;
            return new CatalogoItemResponse(tipo.getId(), tipo.getCodigo(), tipo.getNombre());
        }
        if (entidad instanceof TipoProveedor) {
            TipoProveedor tipo = (TipoProveedor) entidad;
            return new CatalogoItemResponse(tipo.getId(), tipo.getCodigo(), tipo.getNombre());
        }
        if (entidad instanceof Banco) {
            Banco banco = (Banco) entidad;
            return new CatalogoItemResponse(banco.getId(), null, banco.getNombre());
        }
        return new CatalogoItemResponse();
    }

    private boolean matchesTexto(Proveedor proveedor, String filtro) {
        if (filtro == null || filtro.isBlank()) {
            return true;
        }
        return contains(proveedor.getNombre(), filtro) ||
                contains(proveedor.getNumeroDocumento(), filtro) ||
                contains(proveedor.getResponsable(), filtro);
    }

    private boolean matchesEstado(Proveedor proveedor, String estado) {
        if (estado == null || estado.isBlank()) {
            return true;
        }
        EstadoRegistro registro = proveedor.getEstado();
        if (registro == null) {
            return false;
        }
        String valor = registro.getValue();
        return valor.equalsIgnoreCase(estado) || registro.name().equalsIgnoreCase(estado);
    }

    private boolean contains(String value, String filtro) {
        return value != null && value.toLowerCase(Locale.ROOT).contains(filtro);
    }

    private Usuario obtenerUsuarioActual() {
        Authentication auth = SecurityContextHolder.getContext().getAuthentication();
        if (auth == null) return null;
        Object principal = auth.getPrincipal();
        if (principal instanceof CustomUserDetails) {
            Usuario usuario = ((CustomUserDetails) principal).getUsuario();
            if (usuario != null && usuario.getId() != null) {
                return usuarioRepository.findById(usuario.getId()).orElse(usuario);
            }
            return usuario;
        }
        return null;
    }

    private void sincronizarCuentas(Proveedor proveedor, List<CuentaBancariaRequest> cuentasReq, Usuario auditor) {
        if (proveedor.getCuentas() == null) {
            proveedor.setCuentas(new ArrayList<>());
        }
        if (!hayCambiosEnCuentas(proveedor, cuentasReq)) {
            return;
        }
        proveedor.getCuentas().clear();
        if (cuentasReq == null || cuentasReq.isEmpty()) {
            return;
        }
        Set<String> llaves = new HashSet<>();
        Set<Long> bancosAgregados = new HashSet<>();
        Set<String> numerosAgregados = new HashSet<>();
        for (CuentaBancariaRequest req : cuentasReq) {
            if (req.getBancoId() == null) {
                continue;
            }
            Banco banco = obtenerBanco(req.getBancoId());
            String key = cuentaKey(req.getBancoId(), req.getNumeroCuenta(), req.getNumeroCci());
            if (!llaves.add(key)) {
                throw new IllegalArgumentException("Cada cuenta bancaria debe ser única (banco + número).");
            }
            if (!bancosAgregados.add(req.getBancoId())) {
                throw new IllegalArgumentException("Solo se puede asignar un único banco por proveedor.");
            }
            String numeroCuenta = req.getNumeroCuenta() == null ? "" : req.getNumeroCuenta().trim();
            if (!numeroCuenta.isBlank()) {
                if (!numerosAgregados.add(numeroCuenta)) {
                    throw new IllegalArgumentException("El número de cuenta ya fue registrado para este proveedor.");
                }
            }
            ProveedorCuentaBancaria cuenta = new ProveedorCuentaBancaria();
            cuenta.setProveedor(proveedor);
            cuenta.setBanco(banco);
            cuenta.setNumeroCuenta(req.getNumeroCuenta());
            cuenta.setNumeroCci(req.getNumeroCci());
            if (auditor != null) {
                cuenta.setCreadoPor(auditor);
                cuenta.setEditadoPor(auditor);
            }
            proveedor.getCuentas().add(cuenta);
        }
    }

    private ProveedorExportResponse mapToExportResponse(Proveedor proveedor) {
        ProveedorExportResponse response = new ProveedorExportResponse();
        response.setId(proveedor.getId());
        response.setNombre(proveedor.getNombre());
        response.setTipoDocumento(proveedor.getTipoDocumento() != null ? proveedor.getTipoDocumento().getNombre() : null);
        response.setNumeroDocumento(proveedor.getNumeroDocumento());
        response.setDireccion(proveedor.getDireccion());
        response.setTelefono(proveedor.getTelefono());
        response.setCelular(proveedor.getCelular());
        response.setCorreo(proveedor.getCorreo());
        List<CuentaExport> cuentasExport = proveedor.getCuentas().stream()
                .map(this::mapCuentaExport)
                .collect(Collectors.toList());
        response.setCuentas(cuentasExport);
        return response;
    }

    private CuentaExport mapCuentaExport(ProveedorCuentaBancaria cuenta) {
        CuentaExport export = new CuentaExport();
        export.setBanco(cuenta.getBanco() != null ? cuenta.getBanco().getNombre() : null);
        export.setNumeroCuenta(cuenta.getNumeroCuenta());
        export.setNumeroCci(cuenta.getNumeroCci());
        return export;
    }

    private boolean hayCambiosEnCuentas(Proveedor proveedor, List<CuentaBancariaRequest> cuentasReq) {
        List<String> existentes = proveedor.getCuentas().stream()
                .map(c -> cuentaKey(c.getBanco().getId(), c.getNumeroCuenta(), c.getNumeroCci()))
                .sorted()
                .collect(Collectors.toList());
        List<String> nuevas = cuentasReq == null ? Collections.emptyList() : cuentasReq.stream()
                .filter(req -> req.getBancoId() != null)
                .map(req -> cuentaKey(req.getBancoId(), req.getNumeroCuenta(), req.getNumeroCci()))
                .sorted()
                .collect(Collectors.toList());
        return !existentes.equals(nuevas);
    }

    private String cuentaKey(Long bancoId, String numeroCuenta, String numeroCci) {
        return (bancoId == null ? "" : bancoId.toString()) + "|" +
                (numeroCuenta == null ? "" : numeroCuenta.trim()) + "|" +
                (numeroCci == null ? "" : numeroCci.trim());
    }
}
