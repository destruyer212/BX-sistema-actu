package com.factura.sistemafactura.service.impl;

import com.factura.sistemafactura.config.security.CustomUserDetails;
import com.factura.sistemafactura.dto.catalogos.CatalogoItemResponse;
import com.factura.sistemafactura.dto.personas.funcionarios.FuncionarioCatalogosResponse;
import com.factura.sistemafactura.dto.personas.funcionarios.FuncionarioRequest;
import com.factura.sistemafactura.dto.personas.funcionarios.FuncionarioResponse;
import com.factura.sistemafactura.entity.ubigeo.Departamento;
import com.factura.sistemafactura.entity.ubigeo.Distrito;
import com.factura.sistemafactura.entity.enums.EstadoRegistro;
import com.factura.sistemafactura.entity.personas.Funcionario;
import com.factura.sistemafactura.entity.ubigeo.Provincia;
import com.factura.sistemafactura.entity.catalogos.TipoDocumento;
import com.factura.sistemafactura.entity.catalogos.TipoFuncionario;
import com.factura.sistemafactura.entity.catalogos.TipoPersona;
import com.factura.sistemafactura.entity.personas.Usuario;
import com.factura.sistemafactura.repository.ubigeo.DepartamentoRepository;
import com.factura.sistemafactura.repository.ubigeo.DistritoRepository;
import com.factura.sistemafactura.repository.personas.FuncionarioRepository;
import com.factura.sistemafactura.repository.ubigeo.ProvinciaRepository;
import com.factura.sistemafactura.repository.catalogos.TipoDocumentoRepository;
import com.factura.sistemafactura.repository.catalogos.TipoFuncionarioRepository;
import com.factura.sistemafactura.repository.catalogos.TipoPersonaRepository;
import com.factura.sistemafactura.repository.personas.UsuarioRepository;
import com.factura.sistemafactura.service.personas.FuncionarioService;
import org.springframework.security.core.Authentication;
import org.springframework.security.core.context.SecurityContextHolder;
import org.springframework.stereotype.Service;
import org.springframework.transaction.annotation.Transactional;

import java.time.LocalDate;
import java.util.List;
import java.util.Locale;
import java.util.stream.Collectors;

@Service
public class FuncionarioServiceImpl implements FuncionarioService {

    private final FuncionarioRepository funcionarioRepository;
    private final TipoFuncionarioRepository tipoFuncionarioRepository;
    private final TipoPersonaRepository tipoPersonaRepository;
    private final TipoDocumentoRepository tipoDocumentoRepository;
    private final DepartamentoRepository departamentoRepository;
    private final ProvinciaRepository provinciaRepository;
    private final DistritoRepository distritoRepository;
    private final UsuarioRepository usuarioRepository;

    public FuncionarioServiceImpl(FuncionarioRepository funcionarioRepository,
                                  TipoFuncionarioRepository tipoFuncionarioRepository,
                                  TipoPersonaRepository tipoPersonaRepository,
                                  TipoDocumentoRepository tipoDocumentoRepository,
                                  DepartamentoRepository departamentoRepository,
                                  ProvinciaRepository provinciaRepository,
                                  DistritoRepository distritoRepository,
                                  UsuarioRepository usuarioRepository) {
        this.funcionarioRepository = funcionarioRepository;
        this.tipoFuncionarioRepository = tipoFuncionarioRepository;
        this.tipoPersonaRepository = tipoPersonaRepository;
        this.tipoDocumentoRepository = tipoDocumentoRepository;
        this.departamentoRepository = departamentoRepository;
        this.provinciaRepository = provinciaRepository;
        this.distritoRepository = distritoRepository;
        this.usuarioRepository = usuarioRepository;
    }

    @Override
    @Transactional(readOnly = true)
    public List<FuncionarioResponse> listar(String termino, String estado) {
        String texto = termino == null ? "" : termino.trim().toLowerCase(Locale.ROOT);
        return funcionarioRepository.findAll().stream()
                .filter(f -> matchesTexto(f, texto))
                .filter(f -> matchesEstado(f, estado))
                .map(this::mapToResponse)
                .collect(Collectors.toList());
    }

    @Override
    @Transactional(readOnly = true)
    public FuncionarioCatalogosResponse obtenerCatalogos() {
        FuncionarioCatalogosResponse response = new FuncionarioCatalogosResponse();
        response.setTiposFuncionario(tipoFuncionarioRepository.findByEstado(EstadoRegistro.ACTIVO)
                .stream().map(this::mapToCatalogo).collect(Collectors.toList()));
        response.setTiposPersona(tipoPersonaRepository.findByEstado(EstadoRegistro.ACTIVO)
                .stream().map(this::mapToCatalogo).collect(Collectors.toList()));
        response.setTiposDocumento(tipoDocumentoRepository.findByEstado(EstadoRegistro.ACTIVO)
                .stream().map(this::mapToCatalogo).collect(Collectors.toList()));
        return response;
    }

    @Override
    @Transactional
    public FuncionarioResponse crear(FuncionarioRequest request) {
        Funcionario funcionario = new Funcionario();
        Usuario auditor = validarUsuarioActual();
        asignarValores(funcionario, request, auditor);
        funcionario.setCreadoPor(auditor);
        funcionario.setEditadoPor(auditor);
        funcionarioRepository.save(funcionario);
        return mapToResponse(funcionario);
    }

    @Override
    @Transactional
    public FuncionarioResponse actualizar(Long id, FuncionarioRequest request) {
        Funcionario funcionario = funcionarioRepository.findById(id)
                .orElseThrow(() -> new IllegalArgumentException("Funcionario no encontrado"));
        Usuario auditor = validarUsuarioActual();
        asignarValores(funcionario, request, auditor);
        funcionario.setEditadoPor(auditor);
        funcionarioRepository.save(funcionario);
        return mapToResponse(funcionario);
    }

    @Override
    @Transactional
    public FuncionarioResponse toggleEstado(Long id) {
        Funcionario funcionario = funcionarioRepository.findById(id)
                .orElseThrow(() -> new IllegalArgumentException("Funcionario no encontrado"));
        EstadoRegistro nuevoEstado = EstadoRegistro.ACTIVO.equals(funcionario.getEstado()) ? EstadoRegistro.INACTIVO : EstadoRegistro.ACTIVO;
        funcionario.setEstado(nuevoEstado);
        Usuario auditor = validarUsuarioActual();
        funcionario.setEditadoPor(auditor);
        funcionarioRepository.save(funcionario);
        return mapToResponse(funcionario);
    }

    @Override
    @Transactional(readOnly = true)
    public FuncionarioResponse obtenerPorId(Long id) {
        Funcionario funcionario = funcionarioRepository.findById(id)
                .orElseThrow(() -> new IllegalArgumentException("Funcionario no encontrado"));
        return mapToResponse(funcionario);
    }

    private void asignarValores(Funcionario funcionario, FuncionarioRequest request, Usuario auditor) {
        funcionario.setTipoFuncionario(obtenerTipoFuncionario(request.getTipoFuncionarioId()));
        TipoPersona tipoPersona = obtenerTipoPersona(request.getTipoPersonaId());
        TipoDocumento tipoDocumento = obtenerTipoDocumento(request.getTipoDocumentoId());
        funcionario.setTipoPersona(tipoPersona);
        funcionario.setTipoDocumento(tipoDocumento);
        funcionario.setNumeroDocumento(normalizarTexto(request.getNumeroDocumento()));
        funcionario.setRuc(null);
        funcionario.setApellidoPaterno(normalizarTexto(request.getApellidoPaterno()));
        funcionario.setApellidoMaterno(normalizarTexto(request.getApellidoMaterno()));
        funcionario.setNombres(normalizarTexto(request.getNombres()));
        funcionario.setSexo(normalizarTexto(request.getSexo()));
        funcionario.setFechaNacimiento(request.getFechaNacimiento());
        funcionario.setDepartamento(obtenerDepartamento(request.getDepartamentoId()));
        funcionario.setProvincia(obtenerProvincia(request.getProvinciaId()));
        funcionario.setDistrito(obtenerDistrito(request.getDistritoId()));
        funcionario.setDireccion(normalizarTexto(request.getDireccion()));
        funcionario.setTelefono(normalizarTexto(request.getTelefono()));
        funcionario.setCelular(normalizarTexto(request.getCelular()));
        funcionario.setEmail(normalizarTexto(request.getEmail()));
        validarDatosObligatorios(funcionario, request.getFechaNacimiento(), request.getSexo(), tipoDocumento);
        if (request.getEstado() != null && !request.getEstado().isBlank()) {
            funcionario.setEstado(EstadoRegistro.from(request.getEstado()));
        } else if (funcionario.getEstado() == null) {
            funcionario.setEstado(EstadoRegistro.ACTIVO);
        }
    }

    private void validarDatosObligatorios(Funcionario funcionario, LocalDate fechaNacimiento, String sexo, TipoDocumento tipoDocumento) {
        if (sexo == null || sexo.isBlank()) {
            throw new IllegalArgumentException("El sexo es obligatorio");
        }
        if (tipoDocumento == null || tipoDocumento.getCodigo() == null) {
            throw new IllegalArgumentException("Selecciona DNI como tipo de documento");
        }
        String documento = funcionario.getNumeroDocumento();
        if (documento == null || !documento.matches("\\d{8}")) {
            throw new IllegalArgumentException("El número de documento debe contener 8 dígitos");
        }
    }

    private Departamento obtenerDepartamento(Long id) {
        if (id == null) {
            return null;
        }
        return departamentoRepository.findById(id)
                .orElseThrow(() -> new IllegalArgumentException("Departamento no encontrado"));
    }

    private Provincia obtenerProvincia(Long id) {
        if (id == null) {
            return null;
        }
        return provinciaRepository.findById(id)
                .orElseThrow(() -> new IllegalArgumentException("Provincia no encontrada"));
    }

    private Distrito obtenerDistrito(Long id) {
        if (id == null) {
            return null;
        }
        return distritoRepository.findById(id)
                .orElseThrow(() -> new IllegalArgumentException("Distrito no encontrado"));
    }

    private TipoFuncionario obtenerTipoFuncionario(Long id) {
        if (id == null) {
            throw new IllegalArgumentException("Selecciona el tipo de funcionario");
        }
        return tipoFuncionarioRepository.findById(id)
                .orElseThrow(() -> new IllegalArgumentException("Tipo de funcionario no encontrado"));
    }

    private TipoPersona obtenerTipoPersona(Long id) {
        if (id == null) {
            throw new IllegalArgumentException("Selecciona el tipo de persona");
        }
        TipoPersona tipoPersona = tipoPersonaRepository.findById(id)
                .orElseThrow(() -> new IllegalArgumentException("Tipo de persona no encontrado"));
        if (!esPersonaNatural(tipoPersona)) {
            throw new IllegalArgumentException("Un funcionario solo puede ser una persona natural");
        }
        return tipoPersona;
    }

    private TipoDocumento obtenerTipoDocumento(Long id) {
        if (id == null) {
            throw new IllegalArgumentException("Selecciona el tipo de documento");
        }
        TipoDocumento tipoDocumento = tipoDocumentoRepository.findById(id)
                .orElseThrow(() -> new IllegalArgumentException("Tipo de documento no encontrado"));
        if (!esDocumentoDni(tipoDocumento)) {
            throw new IllegalArgumentException("Un funcionario solo puede registrarse con DNI");
        }
        return tipoDocumento;
    }

    private FuncionarioResponse mapToResponse(Funcionario funcionario) {
        FuncionarioResponse response = new FuncionarioResponse();
        response.setId(funcionario.getId());
        if (funcionario.getTipoFuncionario() != null) {
            response.setTipoFuncionarioId(funcionario.getTipoFuncionario().getId());
            response.setTipoFuncionarioNombre(funcionario.getTipoFuncionario().getNombre());
            response.setTipoFuncionarioCodigo(funcionario.getTipoFuncionario().getCodigo());
        }
        if (funcionario.getTipoPersona() != null) {
            response.setTipoPersonaId(funcionario.getTipoPersona().getId());
            response.setTipoPersonaNombre(funcionario.getTipoPersona().getNombre());
        }
        if (funcionario.getTipoDocumento() != null) {
            response.setTipoDocumentoId(funcionario.getTipoDocumento().getId());
            response.setTipoDocumentoNombre(funcionario.getTipoDocumento().getNombre());
        }
        response.setNumeroDocumento(funcionario.getNumeroDocumento());
        response.setRuc(funcionario.getRuc());
        response.setApellidoPaterno(funcionario.getApellidoPaterno());
        response.setApellidoMaterno(funcionario.getApellidoMaterno());
        response.setNombres(funcionario.getNombres());
        response.setSexo(funcionario.getSexo());
        response.setFechaNacimiento(funcionario.getFechaNacimiento());
        if (funcionario.getDepartamento() != null) {
            response.setDepartamentoId(funcionario.getDepartamento().getId());
            response.setDepartamentoNombre(funcionario.getDepartamento().getNombre());
        }
        if (funcionario.getProvincia() != null) {
            response.setProvinciaId(funcionario.getProvincia().getId());
            response.setProvinciaNombre(funcionario.getProvincia().getNombre());
        }
        if (funcionario.getDistrito() != null) {
            response.setDistritoId(funcionario.getDistrito().getId());
            response.setDistritoNombre(funcionario.getDistrito().getNombre());
        }
        response.setDireccion(funcionario.getDireccion());
        response.setTelefono(funcionario.getTelefono());
        response.setCelular(funcionario.getCelular());
        response.setEmail(funcionario.getEmail());
        response.setEstado(funcionario.getEstado() != null ? funcionario.getEstado().getValue() : null);
        response.setFechaCreacion(funcionario.getFechaCreacion());
        response.setFechaEdicion(funcionario.getFechaEdicion());
        return response;
    }

    private CatalogoItemResponse mapToCatalogo(TipoFuncionario tipoFuncionario) {
        return new CatalogoItemResponse(tipoFuncionario.getId(), tipoFuncionario.getCodigo(), tipoFuncionario.getNombre());
    }

    private CatalogoItemResponse mapToCatalogo(TipoPersona tipoPersona) {
        return new CatalogoItemResponse(tipoPersona.getId(), tipoPersona.getCodigo(), tipoPersona.getNombre());
    }

    private CatalogoItemResponse mapToCatalogo(TipoDocumento tipoDocumento) {
        return new CatalogoItemResponse(tipoDocumento.getId(), tipoDocumento.getCodigo(), tipoDocumento.getNombre());
    }

    private boolean matchesTexto(Funcionario funcionario, String texto) {
        if (texto == null || texto.isBlank()) {
            return true;
        }
        return contiene(funcionario.getNumeroDocumento(), texto) ||
                contiene(funcionario.getNombres(), texto) ||
                contiene(funcionario.getApellidoPaterno(), texto) ||
                contiene(funcionario.getApellidoMaterno(), texto);
    }

    private boolean matchesEstado(Funcionario funcionario, String estado) {
        if (estado == null || estado.isBlank()) {
            return true;
        }
        EstadoRegistro registro = funcionario.getEstado();
        if (registro == null) {
            return false;
        }
        String valor = registro.getValue();
        return valor.equalsIgnoreCase(estado) || registro.name().equalsIgnoreCase(estado);
    }

    private boolean contiene(String valor, String filtro) {
        return valor != null && valor.toLowerCase(Locale.ROOT).contains(filtro);
    }

    private Usuario validarUsuarioActual() {
        Usuario usuario = obtenerUsuarioActual();
        if (usuario == null) {
            throw new IllegalStateException("No se pudo resolver el usuario autenticado");
        }
        return usuario;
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

    private String normalizarTexto(String valor) {
        return valor == null ? null : valor.trim();
    }

    private boolean esPersonaNatural(TipoPersona tipoPersona) {
        String codigo = normalizarCodigo(tipoPersona.getCodigo());
        String nombre = normalizarCodigo(tipoPersona.getNombre());
        return codigo.contains("NATURAL") || nombre.contains("NATURAL");
    }

    private boolean esDocumentoDni(TipoDocumento tipoDocumento) {
        String codigo = normalizarCodigo(tipoDocumento.getCodigo());
        String nombre = normalizarCodigo(tipoDocumento.getNombre());
        return codigo.contains("DNI") || nombre.contains("DNI");
    }

    private String normalizarCodigo(String valor) {
        return valor == null ? "" : valor.trim().toUpperCase(Locale.ROOT);
    }
}
