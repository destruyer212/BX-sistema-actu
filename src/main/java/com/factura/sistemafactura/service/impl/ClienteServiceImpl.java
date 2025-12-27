package com.factura.sistemafactura.service.impl;

import com.factura.sistemafactura.config.security.CustomUserDetails;
import com.factura.sistemafactura.dto.catalogos.CatalogoItemResponse;
import com.factura.sistemafactura.dto.personas.clientes.ClienteCatalogosResponse;
import com.factura.sistemafactura.dto.personas.clientes.ClienteRequest;
import com.factura.sistemafactura.dto.personas.clientes.ClienteResponse;
import com.factura.sistemafactura.entity.personas.Cliente;
import com.factura.sistemafactura.entity.enums.EstadoRegistro;
import com.factura.sistemafactura.entity.catalogos.TipoCliente;
import com.factura.sistemafactura.entity.catalogos.TipoDocumento;
import com.factura.sistemafactura.entity.catalogos.TipoPersona;
import com.factura.sistemafactura.entity.personas.Usuario;
import com.factura.sistemafactura.entity.ubigeo.Departamento;
import com.factura.sistemafactura.entity.ubigeo.Provincia;
import com.factura.sistemafactura.entity.ubigeo.Distrito;
import com.factura.sistemafactura.mapper.personas.ClienteMapper;
import com.factura.sistemafactura.repository.personas.ClienteRepository;
import com.factura.sistemafactura.repository.catalogos.TipoClienteRepository;
import com.factura.sistemafactura.repository.catalogos.TipoDocumentoRepository;
import com.factura.sistemafactura.repository.catalogos.TipoPersonaRepository;
import com.factura.sistemafactura.repository.ubigeo.DepartamentoRepository;
import com.factura.sistemafactura.repository.ubigeo.ProvinciaRepository;
import com.factura.sistemafactura.repository.ubigeo.DistritoRepository;
import com.factura.sistemafactura.repository.personas.UsuarioRepository;
import com.factura.sistemafactura.service.personas.ClienteService;
import com.factura.sistemafactura.exception.business.ValidationException;
import org.springframework.dao.DataIntegrityViolationException;
import org.springframework.security.core.Authentication;
import org.springframework.security.core.context.SecurityContextHolder;
import org.springframework.stereotype.Service;
import org.springframework.transaction.annotation.Transactional;

import java.util.List;
import java.util.LinkedHashMap;
import java.util.Locale;
import java.util.Map;
import java.util.stream.Collectors;

@Service
public class ClienteServiceImpl implements ClienteService {

    private final ClienteRepository clienteRepository;
    private final TipoClienteRepository tipoClienteRepository;
    private final TipoPersonaRepository tipoPersonaRepository;
    private final TipoDocumentoRepository tipoDocumentoRepository;
    private final DepartamentoRepository departamentoRepository;
    private final ProvinciaRepository provinciaRepository;
    private final DistritoRepository distritoRepository;
    private final UsuarioRepository usuarioRepository;

    public ClienteServiceImpl(ClienteRepository clienteRepository,
                              TipoClienteRepository tipoClienteRepository,
                              TipoPersonaRepository tipoPersonaRepository,
                              TipoDocumentoRepository tipoDocumentoRepository,
                              DepartamentoRepository departamentoRepository,
                              ProvinciaRepository provinciaRepository,
                              DistritoRepository distritoRepository,
                              UsuarioRepository usuarioRepository) {
        this.clienteRepository = clienteRepository;
        this.tipoClienteRepository = tipoClienteRepository;
        this.tipoPersonaRepository = tipoPersonaRepository;
        this.tipoDocumentoRepository = tipoDocumentoRepository;
        this.departamentoRepository = departamentoRepository;
        this.provinciaRepository = provinciaRepository;
        this.distritoRepository = distritoRepository;
        this.usuarioRepository = usuarioRepository;
    }

    @Override
    @Transactional(readOnly = true)
    public List<ClienteResponse> listar(String termino, String estado) {
        String filtro = termino == null ? "" : termino.trim().toLowerCase(Locale.ROOT);
        return clienteRepository.findAll().stream()
                .filter(c -> matchesTexto(c, filtro))
                .filter(c -> matchesEstado(c, estado))
                .map(ClienteMapper::toResponse)
                .collect(Collectors.toList());
    }

    @Override
    @Transactional(readOnly = true)
    public ClienteResponse obtener(Long id) {
        Cliente cliente = clienteRepository.findById(id)
                .orElseThrow(() -> new IllegalArgumentException("Cliente no encontrado"));
        return ClienteMapper.toResponse(cliente);
    }

    @Override
    @Transactional(readOnly = true)
    public ClienteCatalogosResponse obtenerCatalogos() {
        ClienteCatalogosResponse response = new ClienteCatalogosResponse();
        response.setTiposCliente(tipoClienteRepository.findByEstado(EstadoRegistro.ACTIVO)
                .stream()
                .map(this::mapCatalogo)
                .collect(Collectors.toList()));
        response.setTiposPersona(tipoPersonaRepository.findByEstado(EstadoRegistro.ACTIVO)
                .stream()
                .map(this::mapCatalogo)
                .collect(Collectors.toList()));
        response.setTiposDocumento(tipoDocumentoRepository.findByEstado(EstadoRegistro.ACTIVO)
                .stream()
                .map(this::mapCatalogo)
                .collect(Collectors.toList()));
        return response;
    }

    @Override
    @Transactional
    public ClienteResponse crear(ClienteRequest request) {
        TipoCliente tipoCliente = obtenerTipoCliente(request.getTipoClienteId());
        TipoPersona tipoPersona = obtenerTipoPersona(request.getTipoPersonaId());
        TipoDocumento tipoDocumento = obtenerTipoDocumento(request.getTipoDocumentoId());
        normalizarSexo(request, tipoPersona);
        validarRequest(request, tipoPersona, tipoDocumento, null);
        ajustarCamposSegunTipoPersona(request, tipoPersona);
        Cliente cliente = new Cliente();
        Departamento departamento = obtenerDepartamento(request.getDepartamentoId());
        Provincia provincia = obtenerProvincia(request.getProvinciaId());
        Distrito distrito = obtenerDistrito(request.getDistritoId());
        ClienteMapper.updateEntityFromRequest(request, cliente, tipoCliente, tipoPersona, tipoDocumento,
                departamento, provincia, distrito);
        Usuario actual = obtenerUsuarioActual();
        if (actual == null) {
            throw new IllegalStateException("No se pudo resolver el usuario autenticado");
        }
        cliente.setCreadoPor(actual);
        cliente.setEditadoPor(actual);
        if (cliente.getEstado() == null) {
            cliente.setEstado(EstadoRegistro.ACTIVO);
        }
        try {
            return ClienteMapper.toResponse(clienteRepository.save(cliente));
        } catch (DataIntegrityViolationException ex) {
            throw mapDataIntegrityException(ex);
        }
    }

    @Override
    @Transactional
    public ClienteResponse actualizar(Long id, ClienteRequest request) {
        Cliente cliente = clienteRepository.findById(id)
                .orElseThrow(() -> new IllegalArgumentException("Cliente no encontrado"));
        TipoCliente tipoCliente = obtenerTipoCliente(request.getTipoClienteId());
        TipoPersona tipoPersona = obtenerTipoPersona(request.getTipoPersonaId());
        TipoDocumento tipoDocumento = obtenerTipoDocumento(request.getTipoDocumentoId());
        normalizarSexo(request, tipoPersona);
        validarRequest(request, tipoPersona, tipoDocumento, cliente.getId());
        ajustarCamposSegunTipoPersona(request, tipoPersona);
        Departamento departamento = obtenerDepartamento(request.getDepartamentoId());
        Provincia provincia = obtenerProvincia(request.getProvinciaId());
        Distrito distrito = obtenerDistrito(request.getDistritoId());
        ClienteMapper.updateEntityFromRequest(request, cliente, tipoCliente, tipoPersona, tipoDocumento,
                departamento, provincia, distrito);
        Usuario actual = obtenerUsuarioActual();
        if (actual != null) {
            cliente.setEditadoPor(actual);
        }
        try {
            return ClienteMapper.toResponse(clienteRepository.save(cliente));
        } catch (DataIntegrityViolationException ex) {
            throw mapDataIntegrityException(ex);
        }
    }

    @Override
    @Transactional
    public ClienteResponse toggleEstado(Long id) {
        Cliente cliente = clienteRepository.findById(id)
                .orElseThrow(() -> new IllegalArgumentException("Cliente no encontrado"));
        EstadoRegistro nuevo = EstadoRegistro.ACTIVO.equals(cliente.getEstado()) ? EstadoRegistro.INACTIVO : EstadoRegistro.ACTIVO;
        cliente.setEstado(nuevo);
        Usuario actual = obtenerUsuarioActual();
        if (actual != null) {
            cliente.setEditadoPor(actual);
        }
        return ClienteMapper.toResponse(clienteRepository.save(cliente));
    }

    private CatalogoItemResponse mapCatalogo(Object entidad) {
        if (entidad instanceof TipoCliente) {
            TipoCliente tipo = (TipoCliente) entidad;
            return new CatalogoItemResponse(tipo.getId(), null, tipo.getNombre());
        }
        if (entidad instanceof TipoPersona) {
            TipoPersona tipo = (TipoPersona) entidad;
            return new CatalogoItemResponse(tipo.getId(), tipo.getCodigo(), tipo.getNombre());
        }
        if (entidad instanceof TipoDocumento) {
            TipoDocumento tipo = (TipoDocumento) entidad;
            return new CatalogoItemResponse(tipo.getId(), tipo.getCodigo(), tipo.getNombre());
        }
        return new CatalogoItemResponse();
    }

    private void validarRequest(ClienteRequest request, TipoPersona tipoPersona, TipoDocumento tipoDocumento, Long excluirId) {
        Map<String, String> errors = new LinkedHashMap<>();
        if (request == null) {
            errors.put("request", "Datos de cliente inválidos");
            throw new ValidationException(errors);
        }
        String codigoPersona = tipoPersona != null && tipoPersona.getCodigo() != null
                ? tipoPersona.getCodigo().trim().toUpperCase(Locale.ROOT)
                : "";
        if (codigoPersona.isEmpty()) {
            errors.put("tipoPersonaId", "Tipo de persona inválido");
        }
        String codigoDocumento = tipoDocumento != null && tipoDocumento.getCodigo() != null
                ? tipoDocumento.getCodigo().trim().toUpperCase(Locale.ROOT)
                : "";
        if (codigoDocumento.isEmpty()) {
            errors.put("tipoDocumentoId", "Tipo de documento inválido");
        }
        String numeroDocumento = request.getNumeroDocumento() == null ? "" : request.getNumeroDocumento().trim();
        if (numeroDocumento.isEmpty()) {
            errors.put("numeroDocumento", "El documento es obligatorio");
        } else if ("JURIDICA".equals(codigoPersona)) {
            if (!"RUC".equals(codigoDocumento)) {
                errors.put("tipoDocumentoId", "El tipo de documento debe ser RUC para persona jurídica");
            }
            if (!numeroDocumento.matches("\\d{11}")) {
                errors.put("numeroDocumento", "El RUC debe tener 11 dígitos");
            }
        } else if ("NATURAL".equals(codigoPersona)) {
            if ("RUC".equals(codigoDocumento)) {
                errors.put("tipoDocumentoId", "El tipo de documento no puede ser RUC para persona natural");
            } else if ("DNI".equals(codigoDocumento)) {
                if (!numeroDocumento.matches("\\d{8}")) {
                    errors.put("numeroDocumento", "El DNI debe tener 8 dígitos");
                }
            } else if (!numeroDocumento.matches("[A-Za-z0-9]{6,20}")) {
                errors.put("numeroDocumento", "El documento debe tener 6 a 20 caracteres");
            }
        } else if (!numeroDocumento.matches("[A-Za-z0-9]{6,20}")) {
            errors.put("numeroDocumento", "El documento debe tener 6 a 20 caracteres");
        }
        String ruc = request.getRuc() == null ? "" : request.getRuc().trim();
        String representanteDni = request.getRepresentanteDni() == null ? "" : request.getRepresentanteDni().trim();
        String representanteNombres = request.getRepresentanteNombres() == null ? "" : request.getRepresentanteNombres().trim();
        if ("JURIDICA".equals(codigoPersona)) {
            if (!ruc.isEmpty() && !ruc.matches("\\d{11}")) {
                errors.put("ruc", "El RUC del representante debe tener 11 dígitos");
            }
            if (!representanteDni.isEmpty() && !representanteDni.matches("\\d{8}")) {
                errors.put("representanteDni", "El DNI del representante debe tener 8 dígitos");
            }
            if (!representanteNombres.isEmpty() && representanteNombres.length() > 120) {
                errors.put("representanteNombres", "Los nombres del representante deben tener máximo 120 caracteres");
            }
        } else if (!ruc.isEmpty() && !ruc.matches("\\d{11}")) {
            errors.put("ruc", "El RUC debe tener 11 dígitos");
        }
        if ("JURIDICA".equals(codigoPersona)) {
            if (request.getRazonSocial() == null || request.getRazonSocial().trim().isEmpty()) {
                errors.put("razonSocial", "La razón social es obligatoria");
            }
        } else if ("NATURAL".equals(codigoPersona)) {
            if (request.getApellidoPaterno() == null || request.getApellidoPaterno().trim().isEmpty()) {
                errors.put("apellidoPaterno", "El apellido paterno es obligatorio");
            }
            if (request.getApellidoMaterno() == null || request.getApellidoMaterno().trim().isEmpty()) {
                errors.put("apellidoMaterno", "El apellido materno es obligatorio");
            }
            if (request.getNombres() == null || request.getNombres().trim().isEmpty()) {
                errors.put("nombres", "Los nombres son obligatorios");
            }
        }
        if ("NATURAL".equals(codigoPersona)) {
            if (request.getSexo() == null || request.getSexo().trim().isEmpty()) {
                errors.put("sexo", "Selecciona un sexo");
            }
        }
        if (request.getDepartamentoId() == null) {
            errors.put("departamentoId", "Selecciona un departamento");
        }
        if (request.getProvinciaId() == null) {
            errors.put("provinciaId", "Selecciona una provincia");
        }
        if (request.getDistritoId() == null) {
            errors.put("distritoId", "Selecciona un distrito");
        }
        if (request.getDireccion() == null || request.getDireccion().trim().isEmpty()) {
            errors.put("direccion", "La dirección es obligatoria");
        } else if (request.getDireccion().trim().length() < 5) {
            errors.put("direccion", "La dirección debe tener al menos 5 caracteres");
        }
        if (request.getFechaNacimiento() != null && request.getFechaNacimiento().isAfter(java.time.LocalDate.now())) {
            errors.put("fechaNacimiento", "La fecha de nacimiento no puede ser futura");
        }
        if (!numeroDocumento.isEmpty()) {
            clienteRepository.findByTipoDocumentoIdAndNumeroDocumento(request.getTipoDocumentoId(), numeroDocumento)
                    .filter(c -> excluirId == null || !c.getId().equals(excluirId))
                    .ifPresent(c -> errors.put("numeroDocumento", "Ya existe un cliente registrado con ese documento"));
        }
        if ("JURIDICA".equals(codigoPersona) && !representanteDni.isEmpty()) {
            clienteRepository.findByRepresentanteDni(representanteDni)
                    .filter(c -> excluirId == null || !c.getId().equals(excluirId))
                    .ifPresent(c -> errors.put("representanteDni", "El DNI del representante ya está registrado."));
        }
        if (!errors.isEmpty()) {
            throw new ValidationException(errors);
        }
    }

    private void ajustarCamposSegunTipoPersona(ClienteRequest request, TipoPersona tipoPersona) {
        if (request == null || tipoPersona == null || tipoPersona.getCodigo() == null) {
            return;
        }
        String codigo = tipoPersona.getCodigo().trim();
        if ("JURIDICA".equalsIgnoreCase(codigo)) {
            request.setApellidoPaterno(null);
            request.setApellidoMaterno(null);
            request.setNombres(null);
            request.setSexo("O");
            request.setFechaNacimiento(null);
            request.setRuc(normalizarOpcional(request.getRuc()));
            request.setRepresentanteDni(normalizarOpcional(request.getRepresentanteDni()));
            request.setRepresentanteNombres(normalizarOpcional(request.getRepresentanteNombres()));
        } else {
            request.setRuc(normalizarOpcional(request.getRuc()));
            request.setRepresentanteDni(null);
            request.setRepresentanteNombres(null);
        }
    }

    private void normalizarSexo(ClienteRequest request, TipoPersona tipoPersona) {
        if (request == null) {
            return;
        }
        String sexo = request.getSexo() != null ? request.getSexo().trim().toUpperCase(Locale.ROOT) : "";
        if (sexo.isEmpty()) {
            sexo = "O";
        }
        if (tipoPersona != null && tipoPersona.getCodigo() != null
                && "JURIDICA".equalsIgnoreCase(tipoPersona.getCodigo().trim())) {
            request.setSexo("O");
            return;
        }
        request.setSexo(sexo);
    }

    private TipoCliente obtenerTipoCliente(Long id) {
        return tipoClienteRepository.findById(id)
                .orElseThrow(() -> new IllegalArgumentException("Tipo de cliente inválido"));
    }

    private TipoPersona obtenerTipoPersona(Long id) {
        return tipoPersonaRepository.findById(id)
                .orElseThrow(() -> new IllegalArgumentException("Tipo de persona inválido"));
    }

    private TipoDocumento obtenerTipoDocumento(Long id) {
        return tipoDocumentoRepository.findById(id)
                .orElseThrow(() -> new IllegalArgumentException("Tipo de documento inválido"));
    }

    private Departamento obtenerDepartamento(Long id) {
        if (id == null) {
            return null;
        }
        return departamentoRepository.findById(id)
                .orElseThrow(() -> new IllegalArgumentException("Departamento inválido"));
    }

    private Provincia obtenerProvincia(Long id) {
        if (id == null) {
            return null;
        }
        return provinciaRepository.findById(id)
                .orElseThrow(() -> new IllegalArgumentException("Provincia inválida"));
    }

    private Distrito obtenerDistrito(Long id) {
        if (id == null) {
            return null;
        }
        return distritoRepository.findById(id)
                .orElseThrow(() -> new IllegalArgumentException("Distrito inválido"));
    }

    private boolean matchesTexto(Cliente cliente, String filtro) {
        if (filtro == null || filtro.isBlank()) {
            return true;
        }
        return contiene(cliente.getRazonSocial(), filtro) ||
                contiene(cliente.getNumeroDocumento(), filtro) ||
                contiene(cliente.getApellidoPaterno(), filtro) ||
                contiene(cliente.getApellidoMaterno(), filtro) ||
                contiene(cliente.getNombres(), filtro);
    }

    private boolean matchesEstado(Cliente cliente, String estado) {
        if (estado == null || estado.isBlank()) {
            return true;
        }
        if (cliente.getEstado() == null) {
            return false;
        }
        String valor = cliente.getEstado().getValue();
        return valor.equalsIgnoreCase(estado) || cliente.getEstado().name().equalsIgnoreCase(estado);
    }

    private boolean contiene(String valor, String filtro) {
        return valor != null && valor.toLowerCase(Locale.ROOT).contains(filtro);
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

    private RuntimeException mapDataIntegrityException(DataIntegrityViolationException ex) {
        String message = ex.getMostSpecificCause() != null ? ex.getMostSpecificCause().getMessage() : ex.getMessage();
        String normalized = message == null ? "" : message.toLowerCase(Locale.ROOT);
        if (normalized.contains("uk_cliente_rep_dni")) {
            return new ValidationException(Map.of("representanteDni", "El DNI del representante ya está registrado."));
        }
        return ex;
    }

    private String normalizarOpcional(String value) {
        if (value == null) {
            return null;
        }
        String trimmed = value.trim();
        return trimmed.isEmpty() ? null : trimmed;
    }
}
