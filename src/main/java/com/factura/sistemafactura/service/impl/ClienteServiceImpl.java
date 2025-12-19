package com.factura.sistemafactura.service.impl;

import com.factura.sistemafactura.config.CustomUserDetails;
import com.factura.sistemafactura.dto.CatalogoItemResponse;
import com.factura.sistemafactura.dto.ClienteCatalogosResponse;
import com.factura.sistemafactura.dto.ClienteRequest;
import com.factura.sistemafactura.dto.ClienteResponse;
import com.factura.sistemafactura.entity.Cliente;
import com.factura.sistemafactura.entity.EstadoRegistro;
import com.factura.sistemafactura.entity.TipoCliente;
import com.factura.sistemafactura.entity.TipoDocumento;
import com.factura.sistemafactura.entity.TipoPersona;
import com.factura.sistemafactura.entity.Usuario;
import com.factura.sistemafactura.entity.Departamento;
import com.factura.sistemafactura.entity.Provincia;
import com.factura.sistemafactura.entity.Distrito;
import com.factura.sistemafactura.mapper.ClienteMapper;
import com.factura.sistemafactura.repository.ClienteRepository;
import com.factura.sistemafactura.repository.TipoClienteRepository;
import com.factura.sistemafactura.repository.TipoDocumentoRepository;
import com.factura.sistemafactura.repository.TipoPersonaRepository;
import com.factura.sistemafactura.repository.DepartamentoRepository;
import com.factura.sistemafactura.repository.ProvinciaRepository;
import com.factura.sistemafactura.repository.DistritoRepository;
import com.factura.sistemafactura.repository.UsuarioRepository;
import com.factura.sistemafactura.service.ClienteService;
import org.springframework.security.core.Authentication;
import org.springframework.security.core.context.SecurityContextHolder;
import org.springframework.stereotype.Service;
import org.springframework.transaction.annotation.Transactional;

import java.util.List;
import java.util.Locale;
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
        validarDocumentoUnico(request, null);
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
        return ClienteMapper.toResponse(clienteRepository.save(cliente));
    }

    @Override
    @Transactional
    public ClienteResponse actualizar(Long id, ClienteRequest request) {
        Cliente cliente = clienteRepository.findById(id)
                .orElseThrow(() -> new IllegalArgumentException("Cliente no encontrado"));
        TipoCliente tipoCliente = obtenerTipoCliente(request.getTipoClienteId());
        TipoPersona tipoPersona = obtenerTipoPersona(request.getTipoPersonaId());
        TipoDocumento tipoDocumento = obtenerTipoDocumento(request.getTipoDocumentoId());
        validarDocumentoUnico(request, cliente.getId());
        Departamento departamento = obtenerDepartamento(request.getDepartamentoId());
        Provincia provincia = obtenerProvincia(request.getProvinciaId());
        Distrito distrito = obtenerDistrito(request.getDistritoId());
        ClienteMapper.updateEntityFromRequest(request, cliente, tipoCliente, tipoPersona, tipoDocumento,
                departamento, provincia, distrito);
        Usuario actual = obtenerUsuarioActual();
        if (actual != null) {
            cliente.setEditadoPor(actual);
        }
        return ClienteMapper.toResponse(clienteRepository.save(cliente));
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

    private void validarDocumentoUnico(ClienteRequest request, Long excluirId) {
        if (request == null || request.getTipoDocumentoId() == null || request.getNumeroDocumento() == null) {
            return;
        }
        String numero = request.getNumeroDocumento().trim();
        if (numero.isEmpty()) {
            return;
        }
        clienteRepository.findByTipoDocumentoIdAndNumeroDocumento(request.getTipoDocumentoId(), numero)
                .filter(c -> excluirId == null || !c.getId().equals(excluirId))
                .ifPresent(c -> {
                    throw new IllegalArgumentException("Ya existe un cliente registrado con ese documento");
                });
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
}
