package com.factura.sistemafactura.service;

import com.factura.sistemafactura.config.CustomUserDetails;
import com.factura.sistemafactura.dto.GuiaRemisionCreateRequest;
import com.factura.sistemafactura.dto.GuiaRemisionDetalleResponse;
import com.factura.sistemafactura.dto.GuiaRemisionClienteResponse;
import com.factura.sistemafactura.dto.GuiaRemisionListadoResponse;
import com.factura.sistemafactura.dto.GuiaRemisionResponse;
import com.factura.sistemafactura.entity.Cliente;
import com.factura.sistemafactura.entity.ComprobanteVenta;
import com.factura.sistemafactura.entity.Conductor;
import com.factura.sistemafactura.entity.Departamento;
import com.factura.sistemafactura.entity.Distrito;
import com.factura.sistemafactura.entity.EstadoComprobanteVenta;
import com.factura.sistemafactura.entity.EstadoNotaPedido;
import com.factura.sistemafactura.entity.GuiaRemision;
import com.factura.sistemafactura.entity.GuiaRemisionDetalle;
import com.factura.sistemafactura.entity.GuiaRemisionEstado;
import com.factura.sistemafactura.entity.GuiaRemisionModalidadTraslado;
import com.factura.sistemafactura.entity.NotaPedido;
import com.factura.sistemafactura.entity.Provincia;
import com.factura.sistemafactura.entity.TipoSerie;
import com.factura.sistemafactura.entity.Usuario;
import com.factura.sistemafactura.exception.ValidationException;
import com.factura.sistemafactura.repository.ComprobanteVentaRepository;
import com.factura.sistemafactura.repository.ConductorRepository;
import com.factura.sistemafactura.repository.DepartamentoRepository;
import com.factura.sistemafactura.repository.DistritoRepository;
import com.factura.sistemafactura.repository.GuiaRemisionRepository;
import com.factura.sistemafactura.repository.NotaPedidoRepository;
import com.factura.sistemafactura.repository.ProvinciaRepository;
import com.factura.sistemafactura.repository.UsuarioRepository;
import org.springframework.beans.factory.annotation.Value;
import org.springframework.data.domain.Sort;
import org.springframework.security.core.Authentication;
import org.springframework.security.core.context.SecurityContextHolder;
import org.springframework.stereotype.Service;
import org.springframework.transaction.annotation.Transactional;

import java.math.BigDecimal;
import java.math.RoundingMode;
import java.time.LocalDate;
import java.time.LocalDateTime;
import java.time.ZoneId;
import java.util.ArrayList;
import java.util.LinkedHashMap;
import java.util.List;
import java.util.Map;

@Service
public class GuiaRemisionService {

    private static final ZoneId ZONA_LIMA = ZoneId.of("America/Lima");
    private static final String SERIE_GUIA = "T001";
    private static final String UNIDAD_MEDIDA = "KGM";

    private final GuiaRemisionRepository guiaRemisionRepository;
    private final NotaPedidoRepository notaPedidoRepository;
    private final ComprobanteVentaRepository comprobanteVentaRepository;
    private final ConductorRepository conductorRepository;
    private final DepartamentoRepository departamentoRepository;
    private final ProvinciaRepository provinciaRepository;
    private final DistritoRepository distritoRepository;
    private final UsuarioRepository usuarioRepository;
    private final SeriesService seriesService;

    @Value("${guia.remision.partida.direccion}")
    private String direccionPartidaFija;

    @Value("${guia.remision.partida.departamento-id}")
    private Long departamentoPartidaId;

    @Value("${guia.remision.partida.provincia-id}")
    private Long provinciaPartidaId;

    @Value("${guia.remision.partida.distrito-id}")
    private Long distritoPartidaId;

    public GuiaRemisionService(GuiaRemisionRepository guiaRemisionRepository,
                               NotaPedidoRepository notaPedidoRepository,
                               ComprobanteVentaRepository comprobanteVentaRepository,
                               ConductorRepository conductorRepository,
                               DepartamentoRepository departamentoRepository,
                               ProvinciaRepository provinciaRepository,
                               DistritoRepository distritoRepository,
                               UsuarioRepository usuarioRepository,
                               SeriesService seriesService) {
        this.guiaRemisionRepository = guiaRemisionRepository;
        this.notaPedidoRepository = notaPedidoRepository;
        this.comprobanteVentaRepository = comprobanteVentaRepository;
        this.conductorRepository = conductorRepository;
        this.departamentoRepository = departamentoRepository;
        this.provinciaRepository = provinciaRepository;
        this.distritoRepository = distritoRepository;
        this.usuarioRepository = usuarioRepository;
        this.seriesService = seriesService;
    }

    @Transactional
    public GuiaRemisionResponse crearDesdeNotaPedido(Long notaPedidoId, GuiaRemisionCreateRequest request) {
        NotaPedido nota = notaPedidoRepository.findById(notaPedidoId)
                .orElseThrow(() -> new IllegalArgumentException("Nota de pedido no encontrada"));
        if (nota.getEstado() != EstadoNotaPedido.CONFIRMADA) {
            throw new IllegalArgumentException("La nota de pedido debe estar CONFIRMADA");
        }
        if (nota.getDetalles() == null || nota.getDetalles().isEmpty()) {
            throw new IllegalArgumentException("La nota de pedido no tiene detalles");
        }
        Cliente cliente = nota.getCliente();
        validarClienteUbigeo(cliente);
        Usuario usuario = obtenerUsuarioActual();
        if (usuario == null) {
            throw new IllegalStateException("No se pudo resolver el usuario autenticado");
        }
        GuiaRemision guia = construirGuiaBase(request, cliente, usuario);
        guia.setNotaPedido(nota);
        guia.setComprobanteVenta(null);

        guia.setSerie(SERIE_GUIA);
        int correlativo = seriesService.getNextCorrelativoAndUpdate(TipoSerie.GUIA_REMISION, SERIE_GUIA);
        guia.setCorrelativo(correlativo);

        nota.getDetalles().forEach(det -> {
            GuiaRemisionDetalle detalle = new GuiaRemisionDetalle();
            detalle.setGuiaRemision(guia);
            detalle.setProducto(det.getProducto());
            BigDecimal cantidad = BigDecimal.valueOf(det.getCantidad()).setScale(2, RoundingMode.HALF_UP);
            detalle.setCantidad(cantidad);
            detalle.setPrecioUnitario(det.getPrecioUnitario());
            detalle.setSubtotal(det.getPrecioUnitario().multiply(cantidad).setScale(2, RoundingMode.HALF_UP));
            detalle.setCreadoPor(usuario);
            guia.getDetalles().add(detalle);
        });

        GuiaRemision guardada = guiaRemisionRepository.save(guia);
        return mapearRespuesta(guardada, cliente);
    }

    @Transactional
    public GuiaRemisionResponse crearDesdeComprobante(Long comprobanteId, GuiaRemisionCreateRequest request) {
        ComprobanteVenta comprobante = comprobanteVentaRepository.findById(comprobanteId)
                .orElseThrow(() -> new IllegalArgumentException("Comprobante no encontrado"));
        if (comprobante.getEstado() != EstadoComprobanteVenta.EMITIDA) {
            throw new IllegalArgumentException("El comprobante debe estar EMITIDA");
        }
        if (comprobante.getDetalles() == null || comprobante.getDetalles().isEmpty()) {
            throw new IllegalArgumentException("El comprobante no tiene detalles");
        }
        Cliente cliente = comprobante.getCliente();
        validarClienteUbigeo(cliente);
        Usuario usuario = obtenerUsuarioActual();
        if (usuario == null) {
            throw new IllegalStateException("No se pudo resolver el usuario autenticado");
        }
        GuiaRemision guia = construirGuiaBase(request, cliente, usuario);
        guia.setComprobanteVenta(comprobante);
        guia.setNotaPedido(null);

        guia.setSerie(SERIE_GUIA);
        int correlativo = seriesService.getNextCorrelativoAndUpdate(TipoSerie.GUIA_REMISION, SERIE_GUIA);
        guia.setCorrelativo(correlativo);

        comprobante.getDetalles().forEach(det -> {
            GuiaRemisionDetalle detalle = new GuiaRemisionDetalle();
            detalle.setGuiaRemision(guia);
            detalle.setProducto(det.getProducto());
            BigDecimal cantidad = BigDecimal.valueOf(det.getCantidad()).setScale(2, RoundingMode.HALF_UP);
            detalle.setCantidad(cantidad);
            detalle.setPrecioUnitario(det.getPrecioUnitario());
            detalle.setSubtotal(det.getPrecioUnitario().multiply(cantidad).setScale(2, RoundingMode.HALF_UP));
            detalle.setCreadoPor(usuario);
            guia.getDetalles().add(detalle);
        });

        GuiaRemision guardada = guiaRemisionRepository.save(guia);
        return mapearRespuesta(guardada, cliente);
    }

    @Transactional(readOnly = true)
    public GuiaRemisionResponse obtener(Long id) {
        GuiaRemision guia = guiaRemisionRepository.findWithDetallesById(id)
                .orElseThrow(() -> new IllegalArgumentException("Guía de remisión no encontrada"));
        return mapearRespuesta(guia, guia.getCliente());
    }

    @Transactional(readOnly = true)
    public List<GuiaRemisionListadoResponse> listar(GuiaRemisionEstado estado) {
        Sort sort = Sort.by(Sort.Direction.DESC, "id");
        List<GuiaRemision> guias = estado == null
                ? guiaRemisionRepository.findAll(sort)
                : guiaRemisionRepository.findByEstado(estado, sort);
        List<GuiaRemisionListadoResponse> resp = new ArrayList<>();
        for (GuiaRemision guia : guias) {
            GuiaRemisionListadoResponse item = new GuiaRemisionListadoResponse();
            item.setId(guia.getId());
            item.setSerie(guia.getSerie());
            item.setCorrelativo(guia.getCorrelativo());
            item.setNumero(construirNumero(guia.getSerie(), guia.getCorrelativo()));
            item.setEstado(guia.getEstado());
            Cliente cliente = guia.getCliente();
            if (cliente != null) {
                item.setClienteId(cliente.getId());
                item.setClienteNombre(resolverNombreCliente(cliente));
            }
            item.setFechaInicioTraslado(guia.getFechaInicioTraslado());
            resp.add(item);
        }
        return resp;
    }

    @Transactional
    public GuiaRemisionResponse anular(Long id) {
        GuiaRemision guia = guiaRemisionRepository.findById(id)
                .orElseThrow(() -> new IllegalArgumentException("Guía de remisión no encontrada"));
        if (guia.getEstado() == GuiaRemisionEstado.ANULADA) {
            throw new IllegalArgumentException("La guía ya está anulada");
        }
        Usuario usuario = obtenerUsuarioActual();
        if (usuario == null) {
            throw new IllegalStateException("No se pudo resolver el usuario autenticado");
        }
        guia.setEstado(GuiaRemisionEstado.ANULADA);
        guia.setAnuladoPor(usuario);
        guia.setAnuladoEn(LocalDateTime.now(ZONA_LIMA));
        guia.setActualizadoPor(usuario);
        guia.setActualizadoEn(LocalDateTime.now(ZONA_LIMA));
        GuiaRemision guardada = guiaRemisionRepository.save(guia);
        return mapearRespuesta(guardada, guardada.getCliente());
    }

    private GuiaRemision construirGuiaBase(GuiaRemisionCreateRequest request, Cliente cliente, Usuario usuario) {
        Map<String, String> errors = new LinkedHashMap<>();
        if (request == null) {
            throw new ValidationException(Map.of("guia", "Datos de guía obligatorios"));
        }
        if (request.getModalidadTraslado() == null) {
            errors.put("modalidad_traslado", "Modalidad de traslado es obligatoria");
        }
        if (request.getMotivoTraslado() == null) {
            errors.put("motivo_traslado", "Motivo de traslado es obligatorio");
        }
        if (request.getPesoBrutoTotal() == null) {
            errors.put("peso_bruto_total", "Peso bruto total es obligatorio");
        } else if (request.getPesoBrutoTotal().compareTo(BigDecimal.ZERO) <= 0) {
            errors.put("peso_bruto_total", "Peso bruto total debe ser mayor a cero");
        }
        validarModalidadTraslado(request, errors);
        if (!errors.isEmpty()) {
            throw new ValidationException(errors);
        }
        GuiaRemision guia = new GuiaRemision();
        guia.setCliente(cliente);
        guia.setDireccionPartida(direccionPartidaFija);
        guia.setDepartamentoPartida(obtenerDepartamentoPartida());
        guia.setProvinciaPartida(obtenerProvinciaPartida());
        guia.setDistritoPartida(obtenerDistritoPartida());
        guia.setDireccionLlegada(cliente.getDireccion());
        guia.setDepartamentoLlegada(cliente.getDepartamento());
        guia.setProvinciaLlegada(cliente.getProvincia());
        guia.setDistritoLlegada(cliente.getDistrito());
        guia.setModalidadTraslado(request.getModalidadTraslado());
        guia.setFechaInicioTraslado(request.getFechaInicioTraslado() != null
                ? request.getFechaInicioTraslado()
                : LocalDate.now(ZONA_LIMA));
        guia.setPesoBrutoTotal(request.getPesoBrutoTotal());
        guia.setUnidadMedida(UNIDAD_MEDIDA);
        guia.setMotivoTraslado(request.getMotivoTraslado());
        guia.setDescripcionMotivo(request.getDescripcionMotivo());
        guia.setEstado(GuiaRemisionEstado.REGISTRADA);
        guia.setCreadoPor(usuario);
        guia.setActualizadoPor(usuario);
        if (request.getModalidadTraslado() == GuiaRemisionModalidadTraslado.PRIVADA) {
            Conductor conductor = conductorRepository.findById(request.getConductorId())
                    .orElseThrow(() -> new IllegalArgumentException("Conductor no encontrado"));
            guia.setConductor(conductor);
            guia.setPlacaVehiculo(request.getPlacaVehiculo());
            guia.setEmpresaTransporte(null);
            guia.setEmpresaTransporteRuc(null);
            guia.setEmpresaTransporteDireccion(null);
        } else {
            guia.setConductor(null);
            guia.setPlacaVehiculo(null);
            guia.setEmpresaTransporte(request.getEmpresaTransporte());
            guia.setEmpresaTransporteRuc(request.getEmpresaTransporteRuc());
            guia.setEmpresaTransporteDireccion(request.getEmpresaTransporteDireccion());
        }
        return guia;
    }

    private void validarModalidadTraslado(GuiaRemisionCreateRequest request, Map<String, String> errors) {
        if (request.getModalidadTraslado() == GuiaRemisionModalidadTraslado.PRIVADA) {
            if (request.getConductorId() == null) {
                errors.put("conductor_id", "Conductor es obligatorio para traslado PRIVADA");
            }
            if (request.getPlacaVehiculo() == null || request.getPlacaVehiculo().trim().isEmpty()) {
                errors.put("placa_vehiculo", "Placa de vehículo es obligatoria para traslado PRIVADA");
            }
        } else if (request.getModalidadTraslado() == GuiaRemisionModalidadTraslado.PUBLICA) {
            if (request.getEmpresaTransporte() == null || request.getEmpresaTransporte().trim().isEmpty()) {
                errors.put("empresa_transporte", "Empresa de transporte es obligatoria para traslado PUBLICA");
            }
            String ruc = request.getEmpresaTransporteRuc();
            if (ruc == null || ruc.trim().isEmpty()) {
                errors.put("empresa_transporte_ruc", "RUC de empresa de transporte es obligatorio");
            } else if (!ruc.trim().matches("^\\d{11}$")) {
                errors.put("empresa_transporte_ruc", "RUC de empresa de transporte inválido");
            }
            if (request.getEmpresaTransporteDireccion() == null || request.getEmpresaTransporteDireccion().trim().isEmpty()) {
                errors.put("empresa_transporte_direccion", "Dirección de empresa de transporte es obligatoria");
            }
        }
    }

    private void validarClienteUbigeo(Cliente cliente) {
        Map<String, String> errors = new LinkedHashMap<>();
        if (cliente.getDireccion() == null || cliente.getDireccion().trim().isEmpty()) {
            errors.put("direccion_llegada", "El cliente no tiene dirección registrada");
        }
        if (cliente.getDepartamento() == null) {
            errors.put("departamento_llegada_id", "El cliente no tiene departamento registrado");
        }
        if (cliente.getProvincia() == null) {
            errors.put("provincia_llegada_id", "El cliente no tiene provincia registrada");
        }
        if (cliente.getDistrito() == null) {
            errors.put("distrito_llegada_id", "El cliente no tiene distrito registrado");
        }
        if (!errors.isEmpty()) {
            throw new ValidationException(errors);
        }
    }

    private Departamento obtenerDepartamentoPartida() {
        return departamentoRepository.findById(departamentoPartidaId)
                .orElseThrow(() -> new IllegalStateException("Configuración inválida: departamento de partida no existe (id=" + departamentoPartidaId + ")"));
    }

    private Provincia obtenerProvinciaPartida() {
        return provinciaRepository.findById(provinciaPartidaId)
                .orElseThrow(() -> new IllegalStateException("Configuración inválida: provincia de partida no existe (id=" + provinciaPartidaId + ")"));
    }

    private Distrito obtenerDistritoPartida() {
        return distritoRepository.findById(distritoPartidaId)
                .orElseThrow(() -> new IllegalStateException("Configuración inválida: distrito de partida no existe (id=" + distritoPartidaId + ")"));
    }

    private GuiaRemisionResponse mapearRespuesta(GuiaRemision guia, Cliente cliente) {
        GuiaRemisionResponse resp = new GuiaRemisionResponse();
        resp.setId(guia.getId());
        resp.setSerie(guia.getSerie());
        resp.setCorrelativo(guia.getCorrelativo());
        resp.setNumero(construirNumero(guia.getSerie(), guia.getCorrelativo()));
        resp.setEstado(guia.getEstado());
        resp.setClienteId(cliente != null ? cliente.getId() : null);
        resp.setNotaPedidoId(guia.getNotaPedido() != null ? guia.getNotaPedido().getId() : null);
        resp.setComprobanteVentaId(guia.getComprobanteVenta() != null ? guia.getComprobanteVenta().getId() : null);
        resp.setDireccionPartida(guia.getDireccionPartida());
        resp.setDepartamentoPartidaId(guia.getDepartamentoPartida() != null ? guia.getDepartamentoPartida().getId() : null);
        resp.setProvinciaPartidaId(guia.getProvinciaPartida() != null ? guia.getProvinciaPartida().getId() : null);
        resp.setDistritoPartidaId(guia.getDistritoPartida() != null ? guia.getDistritoPartida().getId() : null);
        resp.setDireccionLlegada(guia.getDireccionLlegada());
        resp.setDepartamentoLlegadaId(guia.getDepartamentoLlegada() != null ? guia.getDepartamentoLlegada().getId() : null);
        resp.setProvinciaLlegadaId(guia.getProvinciaLlegada() != null ? guia.getProvinciaLlegada().getId() : null);
        resp.setDistritoLlegadaId(guia.getDistritoLlegada() != null ? guia.getDistritoLlegada().getId() : null);
        resp.setModalidadTraslado(guia.getModalidadTraslado());
        resp.setConductorId(guia.getConductor() != null ? guia.getConductor().getId() : null);
        resp.setPlacaVehiculo(guia.getPlacaVehiculo());
        resp.setEmpresaTransporte(guia.getEmpresaTransporte());
        resp.setEmpresaTransporteRuc(guia.getEmpresaTransporteRuc());
        resp.setEmpresaTransporteDireccion(guia.getEmpresaTransporteDireccion());
        resp.setFechaInicioTraslado(guia.getFechaInicioTraslado());
        resp.setPesoBrutoTotal(guia.getPesoBrutoTotal());
        resp.setUnidadMedida(guia.getUnidadMedida());
        resp.setMotivoTraslado(guia.getMotivoTraslado());
        resp.setDescripcionMotivo(guia.getDescripcionMotivo());
        resp.setCliente(mapearCliente(cliente));

        List<GuiaRemisionDetalleResponse> detalles = new ArrayList<>();
        for (GuiaRemisionDetalle det : guia.getDetalles()) {
            GuiaRemisionDetalleResponse detResp = new GuiaRemisionDetalleResponse();
            detResp.setProductoId(det.getProducto() != null ? det.getProducto().getId() : null);
            detResp.setProductoNombre(det.getProducto() != null ? det.getProducto().getNombre() : null);
            detResp.setCantidad(det.getCantidad());
            detResp.setPrecioUnitario(det.getPrecioUnitario());
            detResp.setSubtotal(det.getSubtotal());
            detalles.add(detResp);
        }
        resp.setDetalles(detalles);
        return resp;
    }

    private GuiaRemisionClienteResponse mapearCliente(Cliente cliente) {
        if (cliente == null) {
            return null;
        }
        GuiaRemisionClienteResponse resp = new GuiaRemisionClienteResponse();
        resp.setId(cliente.getId());
        resp.setTipoDocumento(cliente.getTipoDocumento() != null ? cliente.getTipoDocumento().getCodigo() : null);
        resp.setNumeroDocumento(cliente.getNumeroDocumento());
        resp.setRuc(cliente.getRuc());
        resp.setRazonSocial(cliente.getRazonSocial());
        resp.setNombres(resolverNombreCliente(cliente));
        resp.setDireccion(cliente.getDireccion());
        if (cliente.getDepartamento() != null) {
            resp.setDepartamentoId(cliente.getDepartamento().getId());
            resp.setDepartamentoNombre(cliente.getDepartamento().getNombre());
        }
        if (cliente.getProvincia() != null) {
            resp.setProvinciaId(cliente.getProvincia().getId());
            resp.setProvinciaNombre(cliente.getProvincia().getNombre());
        }
        if (cliente.getDistrito() != null) {
            resp.setDistritoId(cliente.getDistrito().getId());
            resp.setDistritoNombre(cliente.getDistrito().getNombre());
        }
        return resp;
    }

    private String resolverNombreCliente(Cliente cliente) {
        if (cliente.getRazonSocial() != null && !cliente.getRazonSocial().isBlank()) {
            return cliente.getRazonSocial();
        }
        StringBuilder sb = new StringBuilder();
        if (cliente.getNombres() != null) {
            sb.append(cliente.getNombres()).append(" ");
        }
        if (cliente.getApellidoPaterno() != null) {
            sb.append(cliente.getApellidoPaterno()).append(" ");
        }
        if (cliente.getApellidoMaterno() != null) {
            sb.append(cliente.getApellidoMaterno());
        }
        return sb.toString().trim();
    }

    private String construirNumero(String serie, Integer correlativo) {
        if (serie == null || correlativo == null) {
            return null;
        }
        return serie + "-" + String.format("%08d", correlativo);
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
