package com.factura.sistemafactura.service.guias;

import com.factura.sistemafactura.config.security.CustomUserDetails;
import com.factura.sistemafactura.dto.guias.GuiaRemisionCreateRequest;
import com.factura.sistemafactura.dto.guias.GuiaRemisionDetalleResponse;
import com.factura.sistemafactura.dto.guias.GuiaRemisionClienteResponse;
import com.factura.sistemafactura.dto.guias.GuiaRemisionListadoResponse;
import com.factura.sistemafactura.dto.guias.GuiaRemisionPartidaConfigResponse;
import com.factura.sistemafactura.dto.guias.GuiaRemisionResponse;
import com.factura.sistemafactura.dto.guias.GuiaRemisionSunatListadoResponse;
import com.factura.sistemafactura.dto.common.NumeroDocumento;
import com.factura.sistemafactura.entity.personas.Cliente;
import com.factura.sistemafactura.entity.facturacion.ComprobanteVenta;
import com.factura.sistemafactura.entity.personas.Conductor;
import com.factura.sistemafactura.entity.ubigeo.Departamento;
import com.factura.sistemafactura.entity.ubigeo.Distrito;
import com.factura.sistemafactura.entity.enums.EstadoComprobanteVenta;
import com.factura.sistemafactura.entity.enums.EstadoNotaPedido;
import com.factura.sistemafactura.entity.personas.Funcionario;
import com.factura.sistemafactura.entity.guias.GuiaRemision;
import com.factura.sistemafactura.entity.guias.GuiaRemisionDetalle;
import com.factura.sistemafactura.entity.enums.GuiaRemisionEstado;
import com.factura.sistemafactura.entity.enums.GuiaRemisionModalidadTraslado;
import com.factura.sistemafactura.entity.enums.GuiaRemisionMotivoTraslado;
import com.factura.sistemafactura.entity.enums.GuiaRemisionOrigenTipo;
import com.factura.sistemafactura.entity.enums.SunatEstadoGuia;
import com.factura.sistemafactura.entity.facturacion.NotaPedido;
import com.factura.sistemafactura.entity.ubigeo.Provincia;
import com.factura.sistemafactura.entity.enums.TipoSerie;
import com.factura.sistemafactura.entity.personas.Usuario;
import com.factura.sistemafactura.exception.business.ValidationException;
import com.factura.sistemafactura.repository.facturacion.ComprobanteVentaRepository;
import com.factura.sistemafactura.repository.personas.ConductorRepository;
import com.factura.sistemafactura.repository.ubigeo.DepartamentoRepository;
import com.factura.sistemafactura.repository.ubigeo.DistritoRepository;
import com.factura.sistemafactura.repository.guias.GuiaRemisionRepository;
import com.factura.sistemafactura.repository.facturacion.NotaPedidoRepository;
import com.factura.sistemafactura.repository.ubigeo.ProvinciaRepository;
import com.factura.sistemafactura.repository.personas.UsuarioRepository;
import com.factura.sistemafactura.service.facturacion.SeriesService;
import org.springframework.beans.factory.annotation.Value;
import org.springframework.data.domain.Page;
import org.springframework.data.domain.PageImpl;
import org.springframework.data.domain.PageRequest;
import org.springframework.data.domain.Pageable;
import org.springframework.data.domain.Sort;
import org.springframework.data.jpa.domain.Specification;
import org.springframework.security.core.Authentication;
import org.springframework.security.core.context.SecurityContextHolder;
import org.springframework.stereotype.Service;
import org.springframework.transaction.annotation.Transactional;
import org.springframework.dao.DataIntegrityViolationException;

import javax.persistence.criteria.Expression;
import javax.persistence.criteria.Join;
import javax.persistence.criteria.JoinType;
import javax.persistence.criteria.Predicate;
import java.math.BigDecimal;
import java.math.RoundingMode;
import java.time.LocalDate;
import java.time.LocalDateTime;
import java.time.ZoneId;
import java.util.ArrayList;
import java.util.LinkedHashMap;
import java.util.List;
import java.util.Locale;
import java.util.Map;

@Service
public class GuiaRemisionService {

    private static final ZoneId ZONA_LIMA = ZoneId.of("America/Lima");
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
    public GuiaRemisionResponse crear(GuiaRemisionCreateRequest request) {
        Map<String, String> errors = new LinkedHashMap<>();
        if (request == null) {
            throw new ValidationException(Map.of("guia", "Datos de guía obligatorios"));
        }
        validarOrigenRequest(request, errors);
        if (!errors.isEmpty()) {
            throw new ValidationException(errors);
        }
        validarOrigenUnico(request.getOrigenTipo(), request.getOrigenId());
        if (request.getOrigenTipo() == GuiaRemisionOrigenTipo.NOTA_PEDIDO) {
            return crearDesdeNotaPedido(request.getOrigenId(), request);
        }
        if (request.getOrigenTipo() == GuiaRemisionOrigenTipo.COMPROBANTE) {
            return crearDesdeComprobante(request.getOrigenId(), request);
        }
        throw new ValidationException(Map.of("origen_tipo", "Tipo de origen inválido"));
    }

    @Transactional
    public GuiaRemisionResponse crearDesdeNotaPedido(Long notaPedidoId, GuiaRemisionCreateRequest request) {
        Map<String, String> errors = new LinkedHashMap<>();
        asegurarOrigenRequest(request, GuiaRemisionOrigenTipo.NOTA_PEDIDO, notaPedidoId, errors);
        if (!errors.isEmpty()) {
            throw new ValidationException(errors);
        }
        validarOrigenUnico(GuiaRemisionOrigenTipo.NOTA_PEDIDO, notaPedidoId);
        NotaPedido nota = notaPedidoRepository.findById(notaPedidoId)
                .orElseThrow(() -> new IllegalArgumentException("Nota de pedido no encontrada"));
        if (nota.getEstado() != EstadoNotaPedido.CONFIRMADA) {
            throw new ValidationException(Map.of("nota_pedido_id", "La Nota Pedido debe estar APROBADA para generar guía"));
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
        guia.setOrigenTipo(GuiaRemisionOrigenTipo.NOTA_PEDIDO);
        guia.setOrigenId(nota.getId());
        Funcionario funcionario = validarFuncionarioRequerido(resolverFuncionario(nota));
        guia.setFuncionario(funcionario);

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
        Map<String, String> errors = new LinkedHashMap<>();
        asegurarOrigenRequest(request, GuiaRemisionOrigenTipo.COMPROBANTE, comprobanteId, errors);
        if (!errors.isEmpty()) {
            throw new ValidationException(errors);
        }
        validarOrigenUnico(GuiaRemisionOrigenTipo.COMPROBANTE, comprobanteId);
        ComprobanteVenta comprobante = comprobanteVentaRepository.findById(comprobanteId)
                .orElseThrow(() -> new IllegalArgumentException("Comprobante no encontrado"));
        if (comprobante.getEstado() != EstadoComprobanteVenta.EMITIDA) {
            throw new ValidationException(Map.of("comprobante_venta_id", "El Comprobante debe estar EMITIDO para generar guía"));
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
        guia.setOrigenTipo(GuiaRemisionOrigenTipo.COMPROBANTE);
        guia.setOrigenId(comprobante.getId());
        Funcionario funcionario = validarFuncionarioRequerido(resolverFuncionario(comprobante));
        guia.setFuncionario(funcionario);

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
        Sort sort = Sort.by(Sort.Direction.DESC, "creadoEn", "id");
        List<GuiaRemision> guias = estado == null
                ? guiaRemisionRepository.findAll(sort)
                : guiaRemisionRepository.findByEstado(estado, sort);
        List<GuiaRemisionListadoResponse> resp = new ArrayList<>();
        for (GuiaRemision guia : guias) {
            GuiaRemisionListadoResponse item = new GuiaRemisionListadoResponse();
            item.setId(guia.getId());
            item.setSerie(guia.getSerie());
            item.setCorrelativo(guia.getCorrelativo());
            String numero = guia.getNumero();
            if (numero == null || numero.isBlank()) {
                numero = construirNumero(guia.getSerie(), guia.getCorrelativo());
            }
            item.setNumero(numero);
            item.setNumeroDisplay(numero);
            item.setEstado(guia.getEstado());
            Cliente cliente = guia.getCliente();
            if (cliente != null) {
                item.setClienteId(cliente.getId());
                item.setClienteNombre(resolverNombreCliente(cliente));
                item.setClienteDocumento(resolverDocumentoCliente(cliente));
            }
            item.setFechaInicioTraslado(guia.getFechaInicioTraslado());
            item.setMotivoTraslado(guia.getMotivoTraslado() != null ? guia.getMotivoTraslado().name() : null);
            item.setModalidadTraslado(guia.getModalidadTraslado() != null ? guia.getModalidadTraslado().name() : null);
            item.setCreadoEn(guia.getCreadoEn());
            item.setSunatEstado(guia.getSunatEstado() != null ? guia.getSunatEstado() : SunatEstadoGuia.PENDIENTE);
            item.setSunatTicket(guia.getSunatTicket());
            item.setSunatHash(guia.getSunatHash());
            item.setSunatCdrNombre(guia.getSunatCdrNombre());
            item.setSunatCdrPath(guia.getSunatCdrPath());
            item.setSunatXmlPath(guia.getSunatXmlPath());
            item.setSunatZipPath(guia.getSunatZipPath());
            item.setSunatMensaje(guia.getSunatMensaje());
            item.setSunatFechaEnvio(guia.getSunatFechaEnvio());
            item.setSunatFechaRespuesta(guia.getSunatFechaRespuesta());
            GuiaRemisionOrigenTipo origenTipo = guia.getOrigenTipo();
            Long origenId = guia.getOrigenId();
            item.setOrigenTipo(origenTipo != null ? origenTipo.name() : null);
            item.setOrigenId(origenId);
            if (origenTipo == GuiaRemisionOrigenTipo.NOTA_PEDIDO && origenId != null) {
                NotaPedido nota = notaPedidoRepository.findById(origenId).orElse(null);
                item.setOrigenDescripcion("NOTA PEDIDO");
                String origenNumero = nota != null
                        ? construirNumeroDocumento(nota.getNumero(), nota.getSerie(), nota.getCorrelativo())
                        : null;
                item.setOrigenNumero(origenNumero);
                String display = origenNumero != null ? origenNumero : String.valueOf(origenId);
                item.setOrigenNumero(display);
            } else if (origenTipo == GuiaRemisionOrigenTipo.COMPROBANTE && origenId != null) {
                ComprobanteVenta comprobante = comprobanteVentaRepository.findById(origenId).orElse(null);
                if (comprobante != null && comprobante.getTipo() != null) {
                    item.setOrigenDescripcion(comprobante.getTipo().name());
                } else {
                    item.setOrigenDescripcion("COMPROBANTE");
                }
                String origenNumero = comprobante != null
                        ? construirNumeroDocumento(comprobante.getNumero(), comprobante.getSerie(), comprobante.getCorrelativo())
                        : null;
                item.setOrigenNumero(origenNumero != null ? origenNumero : String.valueOf(origenId));
            }
            resp.add(item);
        }
        return resp;
    }

    @Transactional(readOnly = true)
    public Page<GuiaRemisionSunatListadoResponse> listarSunatTest(
            String texto,
            LocalDate fechaInicio,
            LocalDate fechaFin,
            String sunatEstado,
            Pageable pageable) {
        boolean hasTexto = texto != null && !texto.isBlank();
        boolean hasEstado = sunatEstado != null && !sunatEstado.isBlank();
        boolean hasFiltros = hasTexto || fechaInicio != null || fechaFin != null || hasEstado;
        if (!hasFiltros) {
            fechaInicio = LocalDate.now(ZONA_LIMA).minusDays(30);
        }

        Sort sort = Sort.by(Sort.Order.desc("sunatFechaRespuesta"),
                Sort.Order.desc("sunatFechaEnvio"),
                Sort.Order.desc("id"));
        Pageable effective = pageable == null
                ? PageRequest.of(0, 30, sort)
                : PageRequest.of(pageable.getPageNumber(), pageable.getPageSize(), sort);

        String term = hasTexto ? texto.trim().toLowerCase(Locale.ROOT) : null;
        LocalDateTime desde = fechaInicio != null ? fechaInicio.atStartOfDay() : null;
        LocalDateTime hasta = fechaFin != null ? fechaFin.atTime(23, 59, 59) : null;
        SunatEstadoGuia sunatEstadoFiltro = parseSunatEstadoGuia(sunatEstado);

        Specification<GuiaRemision> spec = (root, query, cb) -> {
            if (!Long.class.equals(query.getResultType()) && !long.class.equals(query.getResultType())) {
                root.fetch("cliente", JoinType.LEFT);
                query.distinct(true);
            }
            List<Predicate> predicates = new ArrayList<>();
            predicates.add(cb.or(
                    cb.equal(root.get("estado"), GuiaRemisionEstado.EMITIDA),
                    cb.isNotNull(root.get("sunatFechaEnvio")),
                    cb.isNotNull(root.get("sunatFechaRespuesta"))
            ));

            if (sunatEstadoFiltro != null) {
                predicates.add(cb.equal(root.get("sunatEstado"), sunatEstadoFiltro));
            }

            if (desde != null || hasta != null) {
                Expression<LocalDateTime> fechaRef = cb.coalesce(
                        root.get("sunatFechaRespuesta"),
                        root.get("sunatFechaEnvio"));
                fechaRef = cb.coalesce(fechaRef, root.get("creadoEn"));
                if (desde != null) {
                    predicates.add(cb.greaterThanOrEqualTo(fechaRef, desde));
                }
                if (hasta != null) {
                    predicates.add(cb.lessThanOrEqualTo(fechaRef, hasta));
                }
            }

            if (term != null && !term.isBlank()) {
                String like = "%" + term + "%";
                List<Predicate> orPredicates = new ArrayList<>();
                orPredicates.add(cb.like(cb.lower(cb.coalesce(root.get("numero"), "")), like));
                orPredicates.add(cb.like(cb.lower(cb.coalesce(root.get("serie"), "")), like));
                orPredicates.add(cb.like(cb.lower(cb.coalesce(root.get("sunatMensaje"), "")), like));

                Join<GuiaRemision, Cliente> cliente = root.join("cliente", JoinType.LEFT);
                orPredicates.add(cb.like(cb.lower(cb.coalesce(cliente.get("razonSocial"), "")), like));
                orPredicates.add(cb.like(cb.lower(cb.coalesce(cliente.get("nombres"), "")), like));
                orPredicates.add(cb.like(cb.lower(cb.coalesce(cliente.get("apellidoPaterno"), "")), like));
                orPredicates.add(cb.like(cb.lower(cb.coalesce(cliente.get("apellidoMaterno"), "")), like));
                orPredicates.add(cb.like(cb.lower(cb.coalesce(cliente.get("ruc"), "")), like));
                orPredicates.add(cb.like(cb.lower(cb.coalesce(cliente.get("numeroDocumento"), "")), like));

                String[] parts = term.split("-");
                if (parts.length == 2) {
                    String serie = parts[0].trim().toUpperCase(Locale.ROOT);
                    String correlativoRaw = parts[1].trim().replaceFirst("^0+", "");
                    if (correlativoRaw.isBlank()) {
                        correlativoRaw = "0";
                    }
                    try {
                        Integer correlativo = Integer.valueOf(correlativoRaw);
                        orPredicates.add(cb.and(
                                cb.equal(cb.upper(root.get("serie")), serie),
                                cb.equal(root.get("correlativo"), correlativo)
                        ));
                    } catch (NumberFormatException ignored) {
                        // ignore
                    }
                }

                predicates.add(cb.or(orPredicates.toArray(new Predicate[0])));
            }

            return cb.and(predicates.toArray(new Predicate[0]));
        };

        Page<GuiaRemision> page = guiaRemisionRepository.findAll(spec, effective);
        List<GuiaRemisionSunatListadoResponse> content = new ArrayList<>();
        for (GuiaRemision guia : page.getContent()) {
            content.add(mapearGuiaSunatListado(guia));
        }
        return new PageImpl<>(content, effective, page.getTotalElements());
    }

    @Transactional
    public GuiaRemisionResponse actualizar(Long id, GuiaRemisionCreateRequest request) {
        GuiaRemision guia = guiaRemisionRepository.findById(id)
                .orElseThrow(() -> new IllegalArgumentException("Guía de remisión no encontrada"));
        Map<String, String> errors = new LinkedHashMap<>();
        if (guia.getEstado() != GuiaRemisionEstado.REGISTRADA) {
            errors.put("estado", "Solo se puede editar una guía en estado REGISTRADA");
        }
        validarOrigenGuia(guia, errors);
        if (request != null) {
            if (request.getOrigenTipo() != null && request.getOrigenTipo() != guia.getOrigenTipo()) {
                errors.put("origen_tipo", "El origen no coincide con la guía");
            }
            if (request.getOrigenId() != null && !request.getOrigenId().equals(guia.getOrigenId())) {
                errors.put("origen_id", "El origen no coincide con la guía");
            }
        }
        validarRequestBase(request, errors);
        if (!errors.isEmpty()) {
            throw new ValidationException(errors);
        }
        Usuario usuario = obtenerUsuarioActual();
        if (usuario == null) {
            throw new IllegalStateException("No se pudo resolver el usuario autenticado");
        }
        aplicarCambiosGuia(guia, request, usuario);
        GuiaRemision guardada = guiaRemisionRepository.save(guia);
        return mapearRespuesta(guardada, guardada.getCliente());
    }

    @Transactional
    public GuiaRemisionResponse emitir(Long id) {
        GuiaRemision guia = guiaRemisionRepository.findById(id)
                .orElseThrow(() -> new IllegalArgumentException("Guía de remisión no encontrada"));
        boolean yaEmitida = guia.getEstado() == GuiaRemisionEstado.EMITIDA;
        if (guia.getEstado() == GuiaRemisionEstado.EMITIDA) {
            if (guia.getSerie() != null && guia.getCorrelativo() != null && guia.getNumero() != null) {
                return mapearRespuesta(guia, guia.getCliente());
            }
        }
        Map<String, String> errors = new LinkedHashMap<>();
        if (!yaEmitida && guia.getEstado() != GuiaRemisionEstado.REGISTRADA) {
            errors.put("estado", "Solo se puede emitir una guía en estado REGISTRADA");
        }
        validarOrigenGuia(guia, errors);
        if (!errors.isEmpty()) {
            throw new ValidationException(errors);
        }
        Usuario usuario = obtenerUsuarioActual();
        if (usuario == null) {
            throw new IllegalStateException("No se pudo resolver el usuario autenticado");
        }
        if (guia.getSerie() == null || guia.getCorrelativo() == null || guia.getNumero() == null) {
            NumeroDocumento numero = obtenerNumeroEmision(TipoSerie.GUIA_REMISION, "GUIA_REMISION");
            guia.setSerie(numero.getSerie());
            guia.setCorrelativo(numero.getCorrelativo());
            guia.setNumero(numero.getNumero());
        }
        Funcionario funcionario = guia.getFuncionario();
        if (funcionario == null) {
            if (guia.getOrigenTipo() == GuiaRemisionOrigenTipo.NOTA_PEDIDO && guia.getOrigenId() != null) {
                NotaPedido nota = notaPedidoRepository.findById(guia.getOrigenId()).orElse(null);
                funcionario = resolverFuncionario(nota);
            } else if (guia.getOrigenTipo() == GuiaRemisionOrigenTipo.COMPROBANTE && guia.getOrigenId() != null) {
                ComprobanteVenta comprobante = comprobanteVentaRepository.findById(guia.getOrigenId()).orElse(null);
                funcionario = resolverFuncionario(comprobante);
            }
        }
        guia.setFuncionario(validarFuncionarioRequerido(funcionario));
        guia.setEstado(GuiaRemisionEstado.EMITIDA);
        guia.setActualizadoPor(usuario);
        guia.setActualizadoEn(LocalDateTime.now(ZONA_LIMA));
        GuiaRemision guardada = null;
        for (int intento = 0; intento < 2; intento++) {
            try {
                guardada = guiaRemisionRepository.save(guia);
                break;
            } catch (DataIntegrityViolationException ex) {
                if (intento >= 1) {
                    throw new ValidationException(Map.of("serie", "Número de guía duplicado, intente nuevamente"));
                }
                NumeroDocumento numero = obtenerNumeroEmision(TipoSerie.GUIA_REMISION, "GUIA_REMISION");
                guia.setSerie(numero.getSerie());
                guia.setCorrelativo(numero.getCorrelativo());
                guia.setNumero(numero.getNumero());
            }
        }
        return mapearRespuesta(guardada, guardada.getCliente());
    }

    @Transactional
    public GuiaRemisionResponse anular(Long id) {
        GuiaRemision guia = guiaRemisionRepository.findById(id)
                .orElseThrow(() -> new IllegalArgumentException("Guía de remisión no encontrada"));
        if (guia.getEstado() == GuiaRemisionEstado.ANULADA) {
            throw new IllegalArgumentException("La guía ya está anulada");
        }
        if (guia.getEstado() != GuiaRemisionEstado.EMITIDA && guia.getEstado() != GuiaRemisionEstado.REGISTRADA) {
            throw new ValidationException(Map.of("estado", "Estado inválido para anular la guía"));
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

    @Transactional(readOnly = true)
    public GuiaRemisionPartidaConfigResponse obtenerConfigPartida() {
        GuiaRemisionPartidaConfigResponse resp = new GuiaRemisionPartidaConfigResponse();
        resp.setDireccion(direccionPartidaFija);
        Departamento departamento = obtenerDepartamentoPartida();
        Provincia provincia = obtenerProvinciaPartida();
        Distrito distrito = obtenerDistritoPartida();
        resp.setDepartamentoId(departamento.getId());
        resp.setDepartamentoNombre(departamento.getNombre());
        resp.setProvinciaId(provincia.getId());
        resp.setProvinciaNombre(provincia.getNombre());
        resp.setDistritoId(distrito.getId());
        resp.setDistritoNombre(distrito.getNombre());
        return resp;
    }

    private void validarRequestBase(GuiaRemisionCreateRequest request, Map<String, String> errors) {
        if (request == null) {
            errors.put("guia", "Datos de guía obligatorios");
            return;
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
        if (request.getMotivoTraslado() == GuiaRemisionMotivoTraslado.OTROS) {
            if (request.getDescripcionMotivo() == null || request.getDescripcionMotivo().trim().isEmpty()) {
                errors.put("descripcion_motivo", "Descripcion de motivo es obligatoria para OTROS");
            }
        }
        validarModalidadTraslado(request, errors);
    }

    private void validarOrigenRequest(GuiaRemisionCreateRequest request, Map<String, String> errors) {
        if (request == null) {
            errors.put("guia", "Datos de guía obligatorios");
            return;
        }
        if (request.getOrigenTipo() == null) {
            errors.put("origen_tipo", "Origen tipo es obligatorio");
        }
        if (request.getOrigenId() == null) {
            errors.put("origen_id", "Origen id es obligatorio");
        }
    }

    private void asegurarOrigenRequest(GuiaRemisionCreateRequest request,
                                       GuiaRemisionOrigenTipo tipo,
                                       Long origenId,
                                       Map<String, String> errors) {
        if (request == null) {
            errors.put("guia", "Datos de guía obligatorios");
            return;
        }
        if (tipo == null) {
            errors.put("origen_tipo", "Origen tipo es obligatorio");
            return;
        }
        if (origenId == null) {
            errors.put("origen_id", "Origen id es obligatorio");
            return;
        }
        if (request.getOrigenTipo() != null && request.getOrigenTipo() != tipo) {
            errors.put("origen_tipo", "El origen no coincide con la solicitud");
        }
        if (request.getOrigenId() != null && !origenId.equals(request.getOrigenId())) {
            errors.put("origen_id", "El origen no coincide con la solicitud");
        }
        request.setOrigenTipo(tipo);
        request.setOrigenId(origenId);
    }

    private void validarOrigenGuia(GuiaRemision guia, Map<String, String> errors) {
        GuiaRemisionOrigenTipo origenTipo = guia.getOrigenTipo();
        Long origenId = guia.getOrigenId();
        if (origenTipo == null) {
            errors.put("origen_tipo", "Origen tipo es obligatorio");
        }
        if (origenId == null) {
            errors.put("origen_id", "Origen id es obligatorio");
        }
        if (!errors.isEmpty()) {
            return;
        }
        if (origenTipo == GuiaRemisionOrigenTipo.NOTA_PEDIDO) {
            NotaPedido nota = notaPedidoRepository.findById(origenId).orElse(null);
            if (nota == null) {
                errors.put("nota_pedido_id", "Nota de pedido no encontrada");
                return;
            }
            if (nota.getEstado() != EstadoNotaPedido.CONFIRMADA) {
                errors.put("nota_pedido_id", "La Nota Pedido debe estar APROBADA para generar guía");
            }
            if (guia.getCliente() == null || nota.getCliente() == null
                    || !guia.getCliente().getId().equals(nota.getCliente().getId())) {
                errors.put("cliente_id", "El cliente no coincide con la nota de pedido");
            }
        } else if (origenTipo == GuiaRemisionOrigenTipo.COMPROBANTE) {
            ComprobanteVenta comprobante = comprobanteVentaRepository.findById(origenId).orElse(null);
            if (comprobante == null) {
                errors.put("comprobante_venta_id", "Comprobante no encontrado");
                return;
            }
            if (comprobante.getEstado() != EstadoComprobanteVenta.EMITIDA) {
                errors.put("comprobante_venta_id", "El Comprobante debe estar EMITIDO para generar guía");
            }
            if (guia.getCliente() == null || comprobante.getCliente() == null
                    || !guia.getCliente().getId().equals(comprobante.getCliente().getId())) {
                errors.put("cliente_id", "El cliente no coincide con el comprobante");
            }
        } else {
            errors.put("origen_tipo", "Tipo de origen inválido");
        }
    }

    private void validarOrigenUnico(GuiaRemisionOrigenTipo origenTipo, Long origenId) {
        if (origenTipo == null || origenId == null) {
            return;
        }
        if (guiaRemisionRepository.existsByOrigenTipoAndOrigenId(origenTipo, origenId)) {
            throw new ValidationException(Map.of("origen_id", "Ya existe una guía para este origen"));
        }
    }

    private GuiaRemision construirGuiaBase(GuiaRemisionCreateRequest request, Cliente cliente, Usuario usuario) {
        Map<String, String> errors = new LinkedHashMap<>();
        validarRequestBase(request, errors);
        if (!errors.isEmpty()) {
            throw new ValidationException(errors);
        }
        GuiaRemision guia = new GuiaRemision();
        guia.setCliente(cliente);
        guia.setSerie(null);
        guia.setCorrelativo(null);
        guia.setNumero(null);
        guia.setDireccionPartida(direccionPartidaFija);
        guia.setDepartamentoPartida(obtenerDepartamentoPartida());
        guia.setProvinciaPartida(obtenerProvinciaPartida());
        guia.setDistritoPartida(obtenerDistritoPartida());
        guia.setDireccionLlegada(cliente.getDireccion());
        guia.setDepartamentoLlegada(cliente.getDepartamento());
        guia.setProvinciaLlegada(cliente.getProvincia());
        guia.setDistritoLlegada(cliente.getDistrito());
        guia.setEstado(GuiaRemisionEstado.REGISTRADA);
        guia.setCreadoPor(usuario);
        aplicarCambiosGuia(guia, request, usuario);
        return guia;
    }

    private void aplicarCambiosGuia(GuiaRemision guia, GuiaRemisionCreateRequest request, Usuario usuario) {
        guia.setModalidadTraslado(request.getModalidadTraslado());
        guia.setFechaInicioTraslado(request.getFechaInicioTraslado() != null
                ? request.getFechaInicioTraslado()
                : (guia.getFechaInicioTraslado() != null ? guia.getFechaInicioTraslado() : LocalDate.now(ZONA_LIMA)));
        guia.setPesoBrutoTotal(request.getPesoBrutoTotal());
        guia.setUnidadMedida(UNIDAD_MEDIDA);
        guia.setMotivoTraslado(request.getMotivoTraslado());
        guia.setDescripcionMotivo(request.getDescripcionMotivo());
        if (request.getModalidadTraslado() == GuiaRemisionModalidadTraslado.PRIVADA) {
            Conductor conductor = conductorRepository.findById(request.getConductorId()).orElse(null);
            if (conductor == null) {
                throw new ValidationException(Map.of("conductor_id", "Conductor no encontrado"));
            }
            guia.setConductor(conductor);
            guia.setPlacaVehiculo(request.getPlacaVehiculo());
            guia.setEmpresaTransporte(null);
            guia.setEmpresaTransporteRuc(null);
            guia.setEmpresaTransporteDireccion(null);
        } else if (request.getModalidadTraslado() == GuiaRemisionModalidadTraslado.PUBLICA) {
            guia.setConductor(null);
            guia.setPlacaVehiculo(null);
            guia.setEmpresaTransporte(request.getEmpresaTransporte());
            guia.setEmpresaTransporteRuc(request.getEmpresaTransporteRuc());
            guia.setEmpresaTransporteDireccion(request.getEmpresaTransporteDireccion());
        }
        if (usuario != null) {
            guia.setActualizadoPor(usuario);
            guia.setActualizadoEn(LocalDateTime.now(ZONA_LIMA));
        }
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

    private Funcionario resolverFuncionario(NotaPedido notaPedido) {
        if (notaPedido == null) {
            return null;
        }
        return notaPedido.getVendedor();
    }

    private Funcionario resolverFuncionario(ComprobanteVenta comprobante) {
        if (comprobante == null) {
            return null;
        }
        return comprobante.getFuncionario();
    }

    private Funcionario validarFuncionarioRequerido(Funcionario funcionario) {
        if (funcionario == null) {
            throw new ValidationException(Map.of("funcionario_id", "funcionario_id requerido"));
        }
        return funcionario;
    }

    private NumeroDocumento obtenerNumeroEmision(TipoSerie tipoSerie, String etiqueta) {
        try {
            return seriesService.siguienteActivo(tipoSerie);
        } catch (IllegalArgumentException ex) {
            throw new ValidationException(Map.of("serie", "No hay serie activa para " + etiqueta));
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
        String numero = guia.getNumero();
        if (numero == null || numero.isBlank()) {
            numero = construirNumero(guia.getSerie(), guia.getCorrelativo());
        }
        resp.setNumero(numero);
        resp.setEstado(guia.getEstado());
        resp.setClienteId(cliente != null ? cliente.getId() : null);
        GuiaRemisionOrigenTipo origenTipo = guia.getOrigenTipo();
        Long origenId = guia.getOrigenId();
        resp.setOrigenTipo(origenTipo);
        resp.setOrigenId(origenId);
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
        resp.setSunatEstado(guia.getSunatEstado());
        resp.setSunatTicket(guia.getSunatTicket());
        resp.setSunatHash(guia.getSunatHash());
        resp.setSunatCdrNombre(guia.getSunatCdrNombre());
        resp.setSunatCdrPath(guia.getSunatCdrPath());
        resp.setSunatXmlPath(guia.getSunatXmlPath());
        resp.setSunatZipPath(guia.getSunatZipPath());
        resp.setSunatMensaje(guia.getSunatMensaje());
        resp.setSunatFechaEnvio(guia.getSunatFechaEnvio());
        resp.setSunatFechaRespuesta(guia.getSunatFechaRespuesta());
        resp.setCliente(mapearCliente(cliente));

        List<GuiaRemisionDetalleResponse> detalles = new ArrayList<>();
        for (GuiaRemisionDetalle det : guia.getDetalles()) {
            GuiaRemisionDetalleResponse detResp = new GuiaRemisionDetalleResponse();
            detResp.setProductoId(det.getProducto() != null ? det.getProducto().getId() : null);
            detResp.setProductoCodigoInventario(det.getProducto() != null ? det.getProducto().getCodigoInventario() : null);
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

    private GuiaRemisionSunatListadoResponse mapearGuiaSunatListado(GuiaRemision guia) {
        GuiaRemisionSunatListadoResponse resp = new GuiaRemisionSunatListadoResponse();
        resp.setId(guia.getId());
        resp.setSerie(guia.getSerie());
        resp.setCorrelativo(guia.getCorrelativo());
        String numero = guia.getNumero();
        if (numero == null || numero.isBlank()) {
            numero = construirNumero(guia.getSerie(), guia.getCorrelativo());
        }
        resp.setNumero(numero);
        resp.setEstado(guia.getEstado());
        resp.setSunatEstado(guia.getSunatEstado() != null ? guia.getSunatEstado() : SunatEstadoGuia.PENDIENTE);
        resp.setSunatMensaje(guia.getSunatMensaje());
        resp.setSunatFechaEnvio(guia.getSunatFechaEnvio());
        resp.setSunatFechaRespuesta(guia.getSunatFechaRespuesta());
        Cliente cliente = guia.getCliente();
        if (cliente != null) {
            resp.setClienteNombre(resolverNombreCliente(cliente));
            resp.setClienteDocumento(resolverDocumentoCliente(cliente));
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

    private String resolverDocumentoCliente(Cliente cliente) {
        if (cliente == null) {
            return null;
        }
        if (cliente.getRuc() != null && !cliente.getRuc().isBlank()) {
            return "RUC " + cliente.getRuc();
        }
        String numero = cliente.getNumeroDocumento();
        String tipo = cliente.getTipoDocumento() != null ? cliente.getTipoDocumento().getCodigo() : null;
        if (tipo != null && !tipo.isBlank() && numero != null && !numero.isBlank()) {
            return tipo + " " + numero;
        }
        return numero;
    }

    private String construirNumeroDocumento(String numero, String serie, Integer correlativo) {
        if (numero != null && !numero.isBlank()) {
            return numero;
        }
        if (serie == null || correlativo == null) {
            return null;
        }
        return serie + "-" + String.format("%08d", correlativo);
    }

    private String construirNumero(String serie, Integer correlativo) {
        if (serie == null || correlativo == null) {
            return "Pendiente";
        }
        return serie + "-" + String.format("%08d", correlativo);
    }

    private SunatEstadoGuia parseSunatEstadoGuia(String estado) {
        if (estado == null || estado.isBlank()) {
            return null;
        }
        try {
            return SunatEstadoGuia.valueOf(estado.trim().toUpperCase(Locale.ROOT));
        } catch (IllegalArgumentException ex) {
            return null;
        }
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
