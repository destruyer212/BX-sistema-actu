package com.factura.sistemafactura.service.impl;

import com.factura.sistemafactura.config.security.CustomUserDetails;
import com.factura.sistemafactura.dto.catalogos.CatalogoItemResponse;
import com.factura.sistemafactura.dto.personas.conductores.ConductorRequest;
import com.factura.sistemafactura.dto.personas.conductores.ConductorResponse;
import com.factura.sistemafactura.entity.personas.Conductor;
import com.factura.sistemafactura.entity.enums.EstadoRegistro;
import com.factura.sistemafactura.entity.catalogos.TipoDocumento;
import com.factura.sistemafactura.entity.catalogos.TipoPersona;
import com.factura.sistemafactura.entity.personas.Usuario;
import com.factura.sistemafactura.mapper.personas.ConductorMapper;
import com.factura.sistemafactura.exception.business.ValidationException;
import com.factura.sistemafactura.repository.personas.ConductorRepository;
import com.factura.sistemafactura.repository.catalogos.TipoDocumentoRepository;
import com.factura.sistemafactura.repository.catalogos.TipoPersonaRepository;
import com.factura.sistemafactura.repository.personas.UsuarioRepository;
import com.factura.sistemafactura.service.personas.ConductorService;
import org.slf4j.Logger;
import org.slf4j.LoggerFactory;
import org.springframework.data.domain.Sort;
import org.springframework.security.core.Authentication;
import org.springframework.security.core.context.SecurityContextHolder;
import org.springframework.stereotype.Service;
import org.springframework.transaction.annotation.Transactional;

import java.time.LocalDate;
import java.time.LocalDateTime;
import java.util.List;
import java.util.Map;
import java.util.LinkedHashMap;
import java.util.Locale;
import java.util.regex.Pattern;
import java.util.stream.Collectors;

@Service
public class ConductorServiceImpl implements ConductorService {

    private static final Logger log = LoggerFactory.getLogger(ConductorServiceImpl.class);
    private static final Pattern EMAIL_PATTERN = Pattern.compile("^[^\\s@]+@[^\\s@]+\\.[^\\s@]+$");
    private static final Pattern SOLO_DIGITOS = Pattern.compile("^\\d+$");
    private static final Pattern ALFANUM_6_20 = Pattern.compile("^[A-Za-z0-9]{6,20}$");
    private static final Pattern ALFANUM_5_15 = Pattern.compile("^[A-Za-z0-9]{5,15}$");
    private static final List<String> CATEGORIAS_LICENCIA = List.of(
            "A-I", "A-IIA", "A-IIB", "A-IIIA", "A-IIIB", "A-IIIC",
            "B-I", "B-IIA", "B-IIB", "B-IIC"
    );

    private final ConductorRepository conductorRepository;
    private final TipoPersonaRepository tipoPersonaRepository;
    private final TipoDocumentoRepository tipoDocumentoRepository;
    private final UsuarioRepository usuarioRepository;

    public ConductorServiceImpl(ConductorRepository conductorRepository,
                                TipoPersonaRepository tipoPersonaRepository,
                                TipoDocumentoRepository tipoDocumentoRepository,
                                UsuarioRepository usuarioRepository) {
        this.conductorRepository = conductorRepository;
        this.tipoPersonaRepository = tipoPersonaRepository;
        this.tipoDocumentoRepository = tipoDocumentoRepository;
        this.usuarioRepository = usuarioRepository;
    }

    @Override
    @Transactional(readOnly = true)
    public List<ConductorResponse> listar() {
        return conductorRepository.findAll(Sort.by(Sort.Direction.DESC, "fechaCreacion", "id"))
                .stream()
                .map(ConductorMapper::toResponse)
                .collect(Collectors.toList());
    }

    @Override
    @Transactional(readOnly = true)
    public List<ConductorResponse> listarActivos() {
        return conductorRepository.findByEstado(EstadoRegistro.ACTIVO)
                .stream()
                .map(ConductorMapper::toResponse)
                .collect(Collectors.toList());
    }

    @Override
    @Transactional(readOnly = true)
    public ConductorResponse obtener(Long id) {
        Conductor conductor = conductorRepository.findById(id)
                .orElseThrow(() -> new IllegalArgumentException("Conductor no encontrado"));
        return ConductorMapper.toResponse(conductor);
    }

    @Override
    @Transactional
    public ConductorResponse crear(ConductorRequest request) {
        validarRequest(request, null);
        Conductor conductor = new Conductor();
        TipoPersona tipoPersona = obtenerTipoPersona(request.getTipoPersonaId());
        TipoDocumento tipoDocumento = obtenerTipoDocumento(request.getTipoDocumentoId());
        ConductorMapper.updateEntityFromRequest(request, conductor, tipoPersona, tipoDocumento);
        Usuario usuario = obtenerUsuarioActual();
        if (usuario == null) {
            throw new IllegalStateException("No se pudo resolver el usuario autenticado");
        }
        conductor.setCreadoPor(usuario);
        conductor.setEditadoPor(usuario);
        if (conductor.getEstado() == null) {
            conductor.setEstado(EstadoRegistro.ACTIVO);
        }
        return ConductorMapper.toResponse(conductorRepository.save(conductor));
    }

    @Override
    @Transactional
    public ConductorResponse actualizar(Long id, ConductorRequest request) {
        Conductor conductor = conductorRepository.findById(id)
                .orElseThrow(() -> new IllegalArgumentException("Conductor no encontrado"));
        validarRequest(request, conductor.getId());
        TipoPersona tipoPersona = obtenerTipoPersona(request.getTipoPersonaId());
        TipoDocumento tipoDocumento = obtenerTipoDocumento(request.getTipoDocumentoId());
        ConductorMapper.updateEntityFromRequest(request, conductor, tipoPersona, tipoDocumento);
        if (request.getEstado() != null) {
            EstadoRegistro estado = EstadoRegistro.from(request.getEstado());
            conductor.setEstado(estado);
            if (EstadoRegistro.INACTIVO.equals(estado) && conductor.getFechaBaja() == null) {
                conductor.setFechaBaja(LocalDateTime.now());
            }
        }
        Usuario usuario = obtenerUsuarioActual();
        if (usuario != null) {
            conductor.setEditadoPor(usuario);
        }
        return ConductorMapper.toResponse(conductorRepository.save(conductor));
    }

    @Override
    @Transactional
    public ConductorResponse inactivar(Long id) {
        Conductor conductor = conductorRepository.findById(id)
                .orElseThrow(() -> new IllegalArgumentException("Conductor no encontrado"));
        if (!EstadoRegistro.INACTIVO.equals(conductor.getEstado())) {
            conductor.setEstado(EstadoRegistro.INACTIVO);
            conductor.setFechaBaja(LocalDateTime.now());
            Usuario usuario = obtenerUsuarioActual();
            if (usuario != null) {
                conductor.setInactivadoPor(usuario);
                conductor.setEditadoPor(usuario);
            }
        }
        return ConductorMapper.toResponse(conductorRepository.save(conductor));
    }

    @Override
    @Transactional
    public ConductorResponse activar(Long id) {
        Conductor conductor = conductorRepository.findById(id)
                .orElseThrow(() -> new IllegalArgumentException("Conductor no encontrado"));
        if (!EstadoRegistro.ACTIVO.equals(conductor.getEstado())) {
            conductor.setEstado(EstadoRegistro.ACTIVO);
            conductor.setFechaBaja(null);
            conductor.setInactivadoPor(null);
            Usuario usuario = obtenerUsuarioActual();
            if (usuario != null) {
                conductor.setEditadoPor(usuario);
            }
        }
        return ConductorMapper.toResponse(conductorRepository.save(conductor));
    }

    @Override
    @Transactional(readOnly = true)
    public List<CatalogoItemResponse> listarTiposPersona() {
        return tipoPersonaRepository.findByEstado(EstadoRegistro.ACTIVO)
                .stream()
                .map(tp -> new CatalogoItemResponse(tp.getId(), tp.getCodigo(), tp.getNombre()))
                .collect(Collectors.toList());
    }

    @Override
    @Transactional(readOnly = true)
    public List<CatalogoItemResponse> listarTiposDocumento() {
        return tipoDocumentoRepository.findByEstado(EstadoRegistro.ACTIVO)
                .stream()
                .map(td -> new CatalogoItemResponse(td.getId(), td.getCodigo(), td.getNombre()))
                .collect(Collectors.toList());
    }

    private void validarRequest(ConductorRequest request, Long excluirId) {
        if (request == null) {
            throw new ValidationException(Map.of("conductor", "Datos del conductor obligatorios"));
        }
        Map<String, String> errors = new LinkedHashMap<>();
        TipoPersona tipoPersona = null;
        if (request.getTipoPersonaId() == null) {
            errors.put("tipo_persona_id", "Tipo de persona es obligatorio");
        } else {
            try {
                tipoPersona = obtenerTipoPersona(request.getTipoPersonaId());
            } catch (IllegalArgumentException ex) {
                errors.put("tipo_persona_id", ex.getMessage());
            }
        }
        TipoDocumento tipoDocumento = null;
        if (request.getTipoDocumentoId() == null) {
            errors.put("tipo_documento_id", "Tipo de documento es obligatorio");
        } else {
            try {
                tipoDocumento = obtenerTipoDocumento(request.getTipoDocumentoId());
            } catch (IllegalArgumentException ex) {
                errors.put("tipo_documento_id", ex.getMessage());
            }
        }
        String numeroDocumento = limpiarTexto(request.getNumeroDocumento());
        log.debug("Validando conductor: tipoPersonaCodigo={}, tipoDocumentoCodigo={}, numeroDocumento={}, ruc={}, celular={}, fechaEmisionLicencia={}, fechaVencimientoLicencia={}",
                tipoPersona != null ? tipoPersona.getCodigo() : null,
                tipoDocumento != null ? tipoDocumento.getCodigo() : null,
                numeroDocumento,
                limpiarTexto(request.getRuc()),
                limpiarTexto(request.getCelular()),
                request.getFechaEmisionLicencia(),
                request.getFechaVencimientoLicencia());
        if (numeroDocumento == null || numeroDocumento.length() < 2) {
            errors.put("numero_documento", "Número de documento es obligatorio");
        }
        String nombres = limpiarTexto(request.getNombres());
        if (nombres == null || nombres.length() < 2) {
            errors.put("nombres", "Nombres deben tener al menos 2 caracteres");
        }
        String apellidos = limpiarTexto(request.getApellidos());
        if (apellidos == null || apellidos.length() < 2) {
            errors.put("apellidos", "Apellidos deben tener al menos 2 caracteres");
        }
        String licencia = limpiarTexto(request.getNumeroLicencia());
        if (licencia == null) {
            errors.put("numero_licencia", "Número de licencia es obligatorio");
        } else if (!ALFANUM_5_15.matcher(licencia).matches()) {
            errors.put("numero_licencia", "Número de licencia debe tener 5 a 15 caracteres alfanuméricos");
        }
        String categoria = limpiarTexto(request.getCategoriaLicencia());
        if (categoria == null) {
            errors.put("categoria_licencia", "Seleccione una categoría de licencia");
        } else if (!CATEGORIAS_LICENCIA.contains(normalizarCodigo(categoria))) {
            errors.put("categoria_licencia", "Categoría de licencia inválida");
        }
        LocalDate emision = request.getFechaEmisionLicencia();
        if (emision == null) {
            errors.put("fecha_emision_licencia", "Fecha de emisión de licencia es obligatoria");
        }
        LocalDate venc = request.getFechaVencimientoLicencia();
        if (venc == null) {
            errors.put("fecha_vencimiento_licencia", "Fecha de vencimiento de licencia es obligatoria");
        }
        if (emision != null && venc != null && venc.isBefore(emision)) {
            errors.put("fecha_vencimiento_licencia", "Fecha de vencimiento debe ser mayor o igual a fecha de emisión");
        }
        String email = limpiarTexto(request.getEmail());
        if (email != null && !EMAIL_PATTERN.matcher(email).matches()) {
            errors.put("email", "Email inválido");
        }
        validarTelefono(request.getTelefono(), "telefono", errors);
        String celular = limpiarTexto(request.getCelular());
        if (celular == null) {
            errors.put("celular", "Celular es obligatorio");
        } else {
            validarCelular(celular, errors);
        }
        if (venc != null && venc.isBefore(LocalDate.now()) && !errors.containsKey("fecha_vencimiento_licencia")) {
            errors.put("fecha_vencimiento_licencia", "La fecha de vencimiento de licencia no puede ser menor a hoy");
        }
        String ruc = limpiarTexto(request.getRuc());
        if (ruc != null && (!SOLO_DIGITOS.matcher(ruc).matches() || ruc.length() != 11)) {
            errors.put("ruc", "RUC inválido");
        }
        validarDocumentoPorTipo(tipoDocumento, numeroDocumento, errors);
        validarPersonaDocumento(tipoPersona, tipoDocumento, numeroDocumento, ruc, errors);
        validarUnicidad(request, excluirId, numeroDocumento, licencia, ruc, errors);
        if (!errors.isEmpty()) {
            throw new ValidationException(errors);
        }
        request.setNumeroDocumento(numeroDocumento);
        request.setNombres(nombres);
        request.setApellidos(apellidos);
        request.setNumeroLicencia(licencia);
        request.setCategoriaLicencia(categoria);
        request.setEmail(email);
        request.setRuc(ruc);
        request.setCelular(celular);
    }

    private void validarUnicidad(ConductorRequest request,
                                 Long excluirId,
                                 String numeroDocumento,
                                 String licencia,
                                 String ruc,
                                 Map<String, String> errors) {
        conductorRepository.findFirstByTipoDocumentoIdAndNumeroDocumento(request.getTipoDocumentoId(), numeroDocumento)
                .filter(c -> excluirId == null || !c.getId().equals(excluirId))
                .ifPresent(c -> errors.put("numero_documento", "Ya existe un conductor con este documento"));
        conductorRepository.findFirstByNumeroLicencia(licencia)
                .filter(c -> excluirId == null || !c.getId().equals(excluirId))
                .ifPresent(c -> errors.put("numero_licencia", "Esta licencia ya está registrada"));
        if (ruc != null) {
            conductorRepository.findFirstByRuc(ruc)
                    .filter(c -> excluirId == null || !c.getId().equals(excluirId))
                    .ifPresent(c -> errors.put("ruc", "Este RUC ya está registrado"));
        }
    }

    private void validarTelefono(String valor, String field, Map<String, String> errors) {
        String limpio = limpiarTexto(valor);
        if (limpio == null) {
            return;
        }
        if (!SOLO_DIGITOS.matcher(limpio).matches()) {
            errors.put(field, "Solo debe contener dígitos");
            return;
        }
        if (limpio.length() < 7) {
            errors.put(field, "Debe tener al menos 7 dígitos");
        }
    }

    private void validarCelular(String valor, Map<String, String> errors) {
        String limpio = limpiarTexto(valor);
        if (limpio == null) {
            return;
        }
        if (!SOLO_DIGITOS.matcher(limpio).matches()) {
            errors.put("celular", "Celular solo debe contener dígitos");
            return;
        }
        if (limpio.length() != 9) {
            errors.put("celular", "Celular debe tener 9 dígitos");
        }
    }

    private String limpiarTexto(String valor) {
        if (valor == null) {
            return null;
        }
        String limpio = valor.trim();
        return limpio.isEmpty() ? null : limpio;
    }

    private TipoPersona obtenerTipoPersona(Long id) {
        return tipoPersonaRepository.findById(id)
                .orElseThrow(() -> new IllegalArgumentException("Tipo de persona inválido"));
    }

    private TipoDocumento obtenerTipoDocumento(Long id) {
        return tipoDocumentoRepository.findById(id)
                .orElseThrow(() -> new IllegalArgumentException("Tipo de documento inválido"));
    }

    private void validarDocumentoPorTipo(TipoDocumento tipoDocumento, String numeroDocumento, Map<String, String> errors) {
        if (tipoDocumento == null || numeroDocumento == null) {
            return;
        }
        String codigo = normalizarCodigo(tipoDocumento.getCodigo());
        if ("DNI".equals(codigo) && (!SOLO_DIGITOS.matcher(numeroDocumento).matches() || numeroDocumento.length() != 8)) {
            errors.put("numero_documento", "DNI inválido");
        }
        if ("RUC".equals(codigo) && (!SOLO_DIGITOS.matcher(numeroDocumento).matches() || numeroDocumento.length() != 11)) {
            errors.put("numero_documento", "RUC inválido");
        }
        if (!"DNI".equals(codigo) && !"RUC".equals(codigo) && !ALFANUM_6_20.matcher(numeroDocumento).matches()) {
            errors.put("numero_documento", "Documento inválido");
        }
    }

    private void validarPersonaDocumento(TipoPersona tipoPersona,
                                         TipoDocumento tipoDocumento,
                                         String numeroDocumento,
                                         String ruc,
                                         Map<String, String> errors) {
        if (tipoPersona == null) {
            return;
        }
        String personaCodigo = normalizarCodigo(tipoPersona.getCodigo());
        String personaNombre = normalizarCodigo(tipoPersona.getNombre());
        boolean esJuridica = personaCodigo.contains("JURIDIC") || personaNombre.contains("JURIDIC");
        boolean esNatural = personaCodigo.contains("NATURAL") || personaNombre.contains("NATURAL");
        if (esJuridica) {
            String tipoDocCodigo = tipoDocumento == null ? "" : normalizarCodigo(tipoDocumento.getCodigo());
            if (!"RUC".equals(tipoDocCodigo)) {
                errors.put("tipo_documento_id", "Para persona jurídica el tipo de documento debe ser RUC");
            }
            if (numeroDocumento == null) {
                errors.put("numero_documento", "Número de documento es obligatorio");
            } else if (!SOLO_DIGITOS.matcher(numeroDocumento).matches() || numeroDocumento.length() != 11) {
                errors.put("numero_documento", "RUC inválido");
            }
        } else if (esNatural) {
            if (numeroDocumento == null) {
                errors.put("numero_documento", "Número de documento es obligatorio");
            }
            String tipoDocCodigo = tipoDocumento == null ? "" : normalizarCodigo(tipoDocumento.getCodigo());
            if ("RUC".equals(tipoDocCodigo)) {
                errors.put("tipo_documento_id", "RUC no aplica a persona natural");
            }
        }
    }

    private String normalizarCodigo(String valor) {
        String limpio = limpiarTexto(valor);
        return limpio == null ? "" : limpio.toUpperCase(Locale.ROOT);
    }

    private Usuario obtenerUsuarioActual() {
        Authentication auth = SecurityContextHolder.getContext().getAuthentication();
        if (auth == null) {
            return null;
        }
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
}
