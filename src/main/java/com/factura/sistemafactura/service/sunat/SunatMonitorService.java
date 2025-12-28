package com.factura.sistemafactura.service.sunat;

import com.factura.sistemafactura.config.properties.SunatProperties;
import com.factura.sistemafactura.dto.sunat.SunatMonitorItemResponse;
import com.factura.sistemafactura.entity.enums.EstadoComprobanteNota;
import com.factura.sistemafactura.entity.enums.EstadoComprobanteVenta;
import com.factura.sistemafactura.entity.enums.FormaPagoComprobante;
import com.factura.sistemafactura.entity.enums.SunatEstado;
import com.factura.sistemafactura.entity.enums.TipoComprobanteVenta;
import com.factura.sistemafactura.entity.enums.TipoPagoComprobante;
import com.factura.sistemafactura.entity.facturacion.ComprobanteVenta;
import com.factura.sistemafactura.entity.facturacion.NotaCredito;
import com.factura.sistemafactura.entity.facturacion.NotaDebito;
import com.factura.sistemafactura.repository.facturacion.ComprobanteVentaRepository;
import com.factura.sistemafactura.repository.facturacion.NotaCreditoRepository;
import com.factura.sistemafactura.repository.facturacion.NotaDebitoRepository;
import org.springframework.data.domain.Page;
import org.springframework.data.domain.PageImpl;
import org.springframework.data.domain.PageRequest;
import org.springframework.data.domain.Pageable;
import org.springframework.data.domain.Sort;
import org.springframework.data.jpa.domain.Specification;
import org.springframework.stereotype.Service;
import org.springframework.transaction.annotation.Transactional;

import javax.persistence.criteria.CriteriaBuilder;
import javax.persistence.criteria.Expression;
import javax.persistence.criteria.Join;
import javax.persistence.criteria.JoinType;
import javax.persistence.criteria.Path;
import javax.persistence.criteria.Predicate;
import java.math.BigDecimal;
import java.time.LocalDate;
import java.time.LocalDateTime;
import java.time.ZoneId;
import java.util.ArrayList;
import java.util.Comparator;
import java.util.List;
import java.util.Locale;

@Service
public class SunatMonitorService {

    private static final ZoneId ZONA_LIMA = ZoneId.of("America/Lima");

    private final ComprobanteVentaRepository comprobanteVentaRepository;
    private final NotaCreditoRepository notaCreditoRepository;
    private final NotaDebitoRepository notaDebitoRepository;
    private final SunatProperties sunatProperties;

    public SunatMonitorService(ComprobanteVentaRepository comprobanteVentaRepository,
            NotaCreditoRepository notaCreditoRepository,
            NotaDebitoRepository notaDebitoRepository,
            SunatProperties sunatProperties) {
        this.comprobanteVentaRepository = comprobanteVentaRepository;
        this.notaCreditoRepository = notaCreditoRepository;
        this.notaDebitoRepository = notaDebitoRepository;
        this.sunatProperties = sunatProperties;
    }

    @Transactional(readOnly = true)
    public Page<SunatMonitorItemResponse> listarMonitor(
            String texto,
            String tipoDocumento,
            String estadoSunat,
            String estadoInterno,
            String bajaEstado,
            LocalDate fechaInicio,
            LocalDate fechaFin,
            Long almacenId,
            Long usuarioId,
            String formaPago,
            String tipoPago,
            Boolean conEvidencia,
            Boolean usarFechaRespuesta,
            Pageable pageable) {

        boolean hasTexto = texto != null && !texto.isBlank();
        boolean hasFiltros = hasTexto
                || (tipoDocumento != null && !tipoDocumento.isBlank())
                || (estadoSunat != null && !estadoSunat.isBlank())
                || (estadoInterno != null && !estadoInterno.isBlank())
                || (bajaEstado != null && !bajaEstado.isBlank())
                || almacenId != null
                || usuarioId != null
                || (formaPago != null && !formaPago.isBlank())
                || (tipoPago != null && !tipoPago.isBlank())
                || Boolean.TRUE.equals(conEvidencia);

        if (fechaInicio == null && fechaFin == null && !hasFiltros) {
            fechaInicio = LocalDate.now(ZONA_LIMA).minusDays(30);
        }

        LocalDateTime desde = fechaInicio != null ? fechaInicio.atStartOfDay() : null;
        LocalDateTime hasta = fechaFin != null ? fechaFin.atTime(23, 59, 59) : null;
        boolean usarRespuesta = Boolean.TRUE.equals(usarFechaRespuesta);

        boolean evidenceEnabled = sunatProperties.getEvidence() != null && sunatProperties.getEvidence().isEnabled();
        boolean saveSigned = evidenceEnabled && sunatProperties.getEvidence().isSaveSigned();
        boolean requireEvidence = Boolean.TRUE.equals(conEvidencia);
        if (requireEvidence && !saveSigned) {
            return new PageImpl<>(List.of(), pageable, 0);
        }

        String tipoDoc = normalize(tipoDocumento);
        boolean tipoBaja = "BAJA".equals(tipoDoc);
        boolean includeBaja = tipoDoc == null || tipoDoc.isBlank() || tipoBaja;
        boolean includeComprobantes = !tipoBaja && (tipoDoc == null || tipoDoc.isBlank()
                || "FACTURA".equals(tipoDoc) || "BOLETA".equals(tipoDoc));
        boolean includeNotasCredito = !tipoBaja && (tipoDoc == null || tipoDoc.isBlank() || "NOTA_CREDITO".equals(tipoDoc));
        boolean includeNotasDebito = !tipoBaja && (tipoDoc == null || tipoDoc.isBlank() || "NOTA_DEBITO".equals(tipoDoc));

        SunatEstado sunatEstado = parseSunatEstado(estadoSunat);
        SunatEstado bajaEstadoEnum = parseSunatEstado(bajaEstado);
        if (tipoBaja && bajaEstadoEnum == null) {
            bajaEstadoEnum = sunatEstado;
        }

        TipoComprobanteVenta tipoComprobante = parseTipoComprobante(tipoDoc);
        EstadoComprobanteVenta estadoVenta = parseEstadoVenta(estadoInterno);
        EstadoComprobanteNota estadoNota = parseEstadoNota(estadoInterno);
        FormaPagoComprobante formaPagoEnum = parseFormaPago(formaPago);
        TipoPagoComprobante tipoPagoEnum = parseTipoPago(tipoPago);
        String term = hasTexto ? texto.trim().toLowerCase(Locale.ROOT) : null;

        boolean hasEstadoInterno = estadoInterno != null && !estadoInterno.isBlank();
        if (hasEstadoInterno && estadoVenta == null) {
            includeComprobantes = false;
            includeBaja = false;
        }
        if (hasEstadoInterno && estadoNota == null) {
            includeNotasCredito = false;
            includeNotasDebito = false;
        }

        int safePage = pageable == null ? 0 : Math.max(0, pageable.getPageNumber());
        int safeSize = pageable == null ? 30 : Math.min(Math.max(1, pageable.getPageSize()), 100);
        int limit = (safePage + 1) * safeSize;

        List<SunatRow> rows = new ArrayList<>();
        long total = 0;

        if (includeComprobantes) {
            Specification<ComprobanteVenta> spec = buildComprobanteSpec(term, tipoComprobante, sunatEstado, estadoVenta,
                    almacenId, usuarioId, formaPagoEnum, tipoPagoEnum, desde, hasta, usarRespuesta, requireEvidence, saveSigned);
            Pageable fetchPage = PageRequest.of(0, limit, resolveSort(usarRespuesta, false));
            Page<ComprobanteVenta> page = comprobanteVentaRepository.findAll(spec, fetchPage);
            total += comprobanteVentaRepository.count(spec);
            for (ComprobanteVenta comp : page.getContent()) {
                rows.add(mapComprobante(comp, false, saveSigned, usarRespuesta));
            }
        }

        if (includeNotasCredito) {
            Specification<NotaCredito> spec = buildNotaCreditoSpec(term, sunatEstado, estadoNota,
                    almacenId, usuarioId, formaPagoEnum, tipoPagoEnum, desde, hasta, usarRespuesta, requireEvidence, saveSigned);
            Pageable fetchPage = PageRequest.of(0, limit, resolveSort(usarRespuesta, false));
            Page<NotaCredito> page = notaCreditoRepository.findAll(spec, fetchPage);
            total += notaCreditoRepository.count(spec);
            for (NotaCredito nota : page.getContent()) {
                rows.add(mapNotaCredito(nota, saveSigned, usarRespuesta));
            }
        }

        if (includeNotasDebito) {
            Specification<NotaDebito> spec = buildNotaDebitoSpec(term, sunatEstado, estadoNota,
                    almacenId, usuarioId, formaPagoEnum, tipoPagoEnum, desde, hasta, usarRespuesta, requireEvidence, saveSigned);
            Pageable fetchPage = PageRequest.of(0, limit, resolveSort(usarRespuesta, false));
            Page<NotaDebito> page = notaDebitoRepository.findAll(spec, fetchPage);
            total += notaDebitoRepository.count(spec);
            for (NotaDebito nota : page.getContent()) {
                rows.add(mapNotaDebito(nota, saveSigned, usarRespuesta));
            }
        }

        if (includeBaja) {
            Specification<ComprobanteVenta> spec = buildBajaSpec(term, bajaEstadoEnum, estadoVenta,
                    almacenId, usuarioId, formaPagoEnum, tipoPagoEnum, desde, hasta, usarRespuesta, requireEvidence, saveSigned);
            Pageable fetchPage = PageRequest.of(0, limit, resolveSort(usarRespuesta, true));
            Page<ComprobanteVenta> page = comprobanteVentaRepository.findAll(spec, fetchPage);
            total += comprobanteVentaRepository.count(spec);
            for (ComprobanteVenta comp : page.getContent()) {
                rows.add(mapComprobante(comp, true, saveSigned, usarRespuesta));
            }
        }

        Comparator<SunatRow> ordenComparator = Comparator.comparing(
                        SunatRow::getOrden, Comparator.nullsLast(Comparator.reverseOrder()))
                .thenComparing(SunatRow::getId, Comparator.nullsLast(Comparator.reverseOrder()));
        rows.sort(ordenComparator);

        int fromIndex = safePage * safeSize;
        if (fromIndex >= rows.size()) {
            return new PageImpl<>(List.of(), PageRequest.of(safePage, safeSize), total);
        }
        int toIndex = Math.min(rows.size(), fromIndex + safeSize);
        List<SunatMonitorItemResponse> content = new ArrayList<>();
        for (SunatRow row : rows.subList(fromIndex, toIndex)) {
            content.add(row.getItem());
        }
        return new PageImpl<>(content, PageRequest.of(safePage, safeSize), total);
    }

    private Specification<ComprobanteVenta> buildComprobanteSpec(String term,
            TipoComprobanteVenta tipoComprobante,
            SunatEstado sunatEstado,
            EstadoComprobanteVenta estadoInterno,
            Long almacenId,
            Long usuarioId,
            FormaPagoComprobante formaPago,
            TipoPagoComprobante tipoPago,
            LocalDateTime desde,
            LocalDateTime hasta,
            boolean usarRespuesta,
            boolean conEvidencia,
            boolean saveSigned) {
        return (root, query, cb) -> {
            List<Predicate> predicates = new ArrayList<>();
            if (tipoComprobante != null) {
                predicates.add(cb.equal(root.get("tipo"), tipoComprobante));
            }
            if (sunatEstado != null) {
                predicates.add(cb.equal(root.get("sunatEstado"), sunatEstado));
            }
            if (estadoInterno != null) {
                predicates.add(cb.equal(root.get("estado"), estadoInterno));
            }
            if (almacenId != null) {
                predicates.add(cb.equal(root.get("almacen").get("id"), almacenId));
            }
            if (usuarioId != null) {
                Join<Object, Object> usuarioJoin = root.join("usuario", JoinType.LEFT);
                Join<Object, Object> emitidoJoin = root.join("emitidoPor", JoinType.LEFT);
                predicates.add(cb.or(
                        cb.equal(usuarioJoin.get("id"), usuarioId),
                        cb.equal(emitidoJoin.get("id"), usuarioId)
                ));
            }
            if (formaPago != null) {
                predicates.add(cb.equal(root.get("formaPago"), formaPago));
            }
            if (tipoPago != null) {
                predicates.add(cb.equal(root.get("tipoPago"), tipoPago));
            }
            if (conEvidencia) {
                if (!saveSigned) {
                    return cb.disjunction();
                }
                predicates.add(cb.equal(root.get("sunatEstado"), SunatEstado.ACEPTADA));
            }
            if (desde != null || hasta != null) {
                Expression<LocalDateTime> fechaRef = resolveFechaComprobante(root, cb, usarRespuesta);
                if (desde != null) {
                    predicates.add(cb.greaterThanOrEqualTo(fechaRef, desde));
                }
                if (hasta != null) {
                    predicates.add(cb.lessThanOrEqualTo(fechaRef, hasta));
                }
            }
            if (term != null && !term.isBlank()) {
                predicates.add(buildTextoComprobante(term, cb, root));
            }
            return cb.and(predicates.toArray(new Predicate[0]));
        };
    }

    private Specification<ComprobanteVenta> buildBajaSpec(String term,
            SunatEstado bajaEstado,
            EstadoComprobanteVenta estadoInterno,
            Long almacenId,
            Long usuarioId,
            FormaPagoComprobante formaPago,
            TipoPagoComprobante tipoPago,
            LocalDateTime desde,
            LocalDateTime hasta,
            boolean usarRespuesta,
            boolean conEvidencia,
            boolean saveSigned) {
        return (root, query, cb) -> {
            List<Predicate> predicates = new ArrayList<>();
            List<Predicate> hasBaja = new ArrayList<>();
            hasBaja.add(cb.isNotNull(root.get("sunatBajaEstado")));
            hasBaja.add(cb.isNotNull(root.get("sunatBajaTicket")));
            hasBaja.add(cb.isNotNull(root.get("sunatBajaMensaje")));
            hasBaja.add(cb.isNotNull(root.get("fechaEnvioBaja")));
            predicates.add(cb.or(hasBaja.toArray(new Predicate[0])));

            if (bajaEstado != null) {
                predicates.add(cb.equal(root.get("sunatBajaEstado"), bajaEstado));
            }
            if (estadoInterno != null) {
                predicates.add(cb.equal(root.get("estado"), estadoInterno));
            }
            if (almacenId != null) {
                predicates.add(cb.equal(root.get("almacen").get("id"), almacenId));
            }
            if (usuarioId != null) {
                Join<Object, Object> usuarioJoin = root.join("usuario", JoinType.LEFT);
                Join<Object, Object> emitidoJoin = root.join("emitidoPor", JoinType.LEFT);
                predicates.add(cb.or(
                        cb.equal(usuarioJoin.get("id"), usuarioId),
                        cb.equal(emitidoJoin.get("id"), usuarioId)
                ));
            }
            if (formaPago != null) {
                predicates.add(cb.equal(root.get("formaPago"), formaPago));
            }
            if (tipoPago != null) {
                predicates.add(cb.equal(root.get("tipoPago"), tipoPago));
            }
            if (conEvidencia) {
                if (!saveSigned) {
                    return cb.disjunction();
                }
                predicates.add(cb.equal(root.get("sunatBajaEstado"), SunatEstado.ACEPTADA));
            }
            if (desde != null || hasta != null) {
                Expression<LocalDateTime> fechaRef = resolveFechaBaja(root, cb, usarRespuesta);
                if (desde != null) {
                    predicates.add(cb.greaterThanOrEqualTo(fechaRef, desde));
                }
                if (hasta != null) {
                    predicates.add(cb.lessThanOrEqualTo(fechaRef, hasta));
                }
            }
            if (term != null && !term.isBlank()) {
                predicates.add(buildTextoBaja(term, cb, root));
            }
            return cb.and(predicates.toArray(new Predicate[0]));
        };
    }

    private Specification<NotaCredito> buildNotaCreditoSpec(String term,
            SunatEstado sunatEstado,
            EstadoComprobanteNota estadoInterno,
            Long almacenId,
            Long usuarioId,
            FormaPagoComprobante formaPago,
            TipoPagoComprobante tipoPago,
            LocalDateTime desde,
            LocalDateTime hasta,
            boolean usarRespuesta,
            boolean conEvidencia,
            boolean saveSigned) {
        return (root, query, cb) -> {
            List<Predicate> predicates = new ArrayList<>();
            Join<NotaCredito, ComprobanteVenta> compJoin = root.join("comprobanteVenta", JoinType.LEFT);
            if (sunatEstado != null) {
                predicates.add(cb.equal(root.get("sunatEstado"), sunatEstado));
            }
            if (estadoInterno != null) {
                predicates.add(cb.equal(root.get("estado"), estadoInterno));
            }
            if (almacenId != null) {
                predicates.add(cb.equal(compJoin.get("almacen").get("id"), almacenId));
            }
            if (usuarioId != null) {
                Join<Object, Object> usuarioJoin = root.join("usuario", JoinType.LEFT);
                predicates.add(cb.equal(usuarioJoin.get("id"), usuarioId));
            }
            if (formaPago != null) {
                predicates.add(cb.equal(compJoin.get("formaPago"), formaPago));
            }
            if (tipoPago != null) {
                predicates.add(cb.equal(compJoin.get("tipoPago"), tipoPago));
            }
            if (conEvidencia) {
                if (!saveSigned) {
                    return cb.disjunction();
                }
                predicates.add(cb.equal(root.get("sunatEstado"), SunatEstado.ACEPTADA));
            }
            if (desde != null || hasta != null) {
                Expression<LocalDateTime> fechaRef = resolveFechaNota(root, cb, usarRespuesta);
                if (desde != null) {
                    predicates.add(cb.greaterThanOrEqualTo(fechaRef, desde));
                }
                if (hasta != null) {
                    predicates.add(cb.lessThanOrEqualTo(fechaRef, hasta));
                }
            }
            if (term != null && !term.isBlank()) {
                predicates.add(buildTextoNota(term, cb, root, compJoin));
            }
            return cb.and(predicates.toArray(new Predicate[0]));
        };
    }

    private Specification<NotaDebito> buildNotaDebitoSpec(String term,
            SunatEstado sunatEstado,
            EstadoComprobanteNota estadoInterno,
            Long almacenId,
            Long usuarioId,
            FormaPagoComprobante formaPago,
            TipoPagoComprobante tipoPago,
            LocalDateTime desde,
            LocalDateTime hasta,
            boolean usarRespuesta,
            boolean conEvidencia,
            boolean saveSigned) {
        return (root, query, cb) -> {
            List<Predicate> predicates = new ArrayList<>();
            Join<NotaDebito, ComprobanteVenta> compJoin = root.join("comprobanteVenta", JoinType.LEFT);
            if (sunatEstado != null) {
                predicates.add(cb.equal(root.get("sunatEstado"), sunatEstado));
            }
            if (estadoInterno != null) {
                predicates.add(cb.equal(root.get("estado"), estadoInterno));
            }
            if (almacenId != null) {
                predicates.add(cb.equal(compJoin.get("almacen").get("id"), almacenId));
            }
            if (usuarioId != null) {
                Join<Object, Object> usuarioJoin = root.join("usuario", JoinType.LEFT);
                predicates.add(cb.equal(usuarioJoin.get("id"), usuarioId));
            }
            if (formaPago != null) {
                predicates.add(cb.equal(compJoin.get("formaPago"), formaPago));
            }
            if (tipoPago != null) {
                predicates.add(cb.equal(compJoin.get("tipoPago"), tipoPago));
            }
            if (conEvidencia) {
                if (!saveSigned) {
                    return cb.disjunction();
                }
                predicates.add(cb.equal(root.get("sunatEstado"), SunatEstado.ACEPTADA));
            }
            if (desde != null || hasta != null) {
                Expression<LocalDateTime> fechaRef = resolveFechaNota(root, cb, usarRespuesta);
                if (desde != null) {
                    predicates.add(cb.greaterThanOrEqualTo(fechaRef, desde));
                }
                if (hasta != null) {
                    predicates.add(cb.lessThanOrEqualTo(fechaRef, hasta));
                }
            }
            if (term != null && !term.isBlank()) {
                predicates.add(buildTextoNota(term, cb, root, compJoin));
            }
            return cb.and(predicates.toArray(new Predicate[0]));
        };
    }

    private Predicate buildTextoComprobante(String term, CriteriaBuilder cb, Path<ComprobanteVenta> root) {
        String like = "%" + term + "%";
        List<Predicate> or = new ArrayList<>();
        or.add(cb.like(cb.lower(root.get("numero")), like));
        or.add(cb.like(cb.lower(root.get("serie")), like));
        or.add(cb.like(cb.lower(root.get("receptorNombre")), like));
        or.add(cb.like(cb.lower(root.get("receptorNumDoc")), like));
        or.add(cb.like(cb.lower(root.get("sunatTicket")), like));
        or.add(cb.like(cb.lower(root.get("sunatMensaje")), like));
        addSerieCorrelativo(term, cb, root.get("serie"), root.get("correlativo"), or);
        return cb.or(or.toArray(new Predicate[0]));
    }

    private Predicate buildTextoBaja(String term, CriteriaBuilder cb, Path<ComprobanteVenta> root) {
        String like = "%" + term + "%";
        List<Predicate> or = new ArrayList<>();
        or.add(cb.like(cb.lower(root.get("numero")), like));
        or.add(cb.like(cb.lower(root.get("serie")), like));
        or.add(cb.like(cb.lower(root.get("receptorNombre")), like));
        or.add(cb.like(cb.lower(root.get("receptorNumDoc")), like));
        or.add(cb.like(cb.lower(root.get("sunatBajaRaSerie")), like));
        or.add(cb.like(cb.lower(root.get("sunatBajaRaCorrelativo")), like));
        or.add(cb.like(cb.lower(root.get("sunatBajaTicket")), like));
        or.add(cb.like(cb.lower(root.get("sunatBajaMensaje")), like));
        addSerieCorrelativo(term, cb, root.get("serie"), root.get("correlativo"), or);
        return cb.or(or.toArray(new Predicate[0]));
    }

    private <T> Predicate buildTextoNota(String term, CriteriaBuilder cb, Path<T> root, Join<?, ComprobanteVenta> compJoin) {
        String like = "%" + term + "%";
        List<Predicate> or = new ArrayList<>();
        or.add(cb.like(cb.lower(root.get("numero")), like));
        or.add(cb.like(cb.lower(root.get("serie")), like));
        or.add(cb.like(cb.lower(compJoin.get("receptorNombre")), like));
        or.add(cb.like(cb.lower(compJoin.get("receptorNumDoc")), like));
        or.add(cb.like(cb.lower(root.get("sunatTicket")), like));
        or.add(cb.like(cb.lower(root.get("sunatMensaje")), like));
        addSerieCorrelativo(term, cb, root.get("serie"), root.get("correlativo"), or);
        return cb.or(or.toArray(new Predicate[0]));
    }

    private void addSerieCorrelativo(String term, CriteriaBuilder cb, Path<String> seriePath,
            Path<Integer> correlativoPath, List<Predicate> or) {
        String[] parts = term.split("-");
        if (parts.length != 2) {
            return;
        }
        String serie = parts[0].trim().toUpperCase(Locale.ROOT);
        String correlativoRaw = parts[1].trim().replaceFirst("^0+", "");
        if (correlativoRaw.isBlank()) {
            correlativoRaw = "0";
        }
        try {
            Integer correlativo = Integer.valueOf(correlativoRaw);
            or.add(cb.and(
                    cb.equal(cb.upper(seriePath), serie),
                    cb.equal(correlativoPath, correlativo)
            ));
        } catch (NumberFormatException ignored) {
            // ignore
        }
    }

    private Expression<LocalDateTime> resolveFechaComprobante(Path<ComprobanteVenta> root, CriteriaBuilder cb,
            boolean usarRespuesta) {
        return usarRespuesta
                ? root.<LocalDateTime>get("fechaRespuestaSunat")
                : root.<LocalDateTime>get("fechaEnvioSunat");
    }

    private Expression<LocalDateTime> resolveFechaBaja(Path<ComprobanteVenta> root, CriteriaBuilder cb,
            boolean usarRespuesta) {
        return usarRespuesta
                ? root.<LocalDateTime>get("fechaRespuestaBaja")
                : root.<LocalDateTime>get("fechaEnvioBaja");
    }

    private <T> Expression<LocalDateTime> resolveFechaNota(Path<T> root, CriteriaBuilder cb, boolean usarRespuesta) {
        return usarRespuesta
                ? root.<LocalDateTime>get("fechaRespuestaSunat")
                : root.<LocalDateTime>get("fechaEnvioSunat");
    }

    private Sort resolveSort(boolean usarRespuesta, boolean baja) {
        String campo = baja
                ? (usarRespuesta ? "fechaRespuestaBaja" : "fechaEnvioBaja")
                : (usarRespuesta ? "fechaRespuestaSunat" : "fechaEnvioSunat");
        return Sort.by(Sort.Order.desc(campo), Sort.Order.desc("id"));
    }

    private SunatRow mapComprobante(ComprobanteVenta comp, boolean baja, boolean saveSigned, boolean usarRespuesta) {
        SunatMonitorItemResponse dto = new SunatMonitorItemResponse();
        dto.setId(comp.getId());
        dto.setTipoDocumento(baja ? "BAJA" : (comp.getTipo() != null ? comp.getTipo().name() : null));
        dto.setNumero(resolveNumero(comp, baja));
        dto.setReceptorNombre(comp.getReceptorNombre());
        dto.setReceptorNumDoc(comp.getReceptorNumDoc());
        dto.setEstadoInterno(comp.getEstado() != null ? comp.getEstado().name() : null);
        dto.setTotal(comp.getTotal());
        dto.setBajaEstado(comp.getSunatBajaEstado() != null ? comp.getSunatBajaEstado().name() : null);
        dto.setBajaTicket(comp.getSunatBajaTicket());
        dto.setBajaMensaje(comp.getSunatBajaMensaje());
        dto.setFechaEnvioBaja(comp.getFechaEnvioBaja());
        dto.setFechaRespuestaBaja(comp.getFechaRespuestaBaja());

        if (baja) {
            dto.setSunatEstado(comp.getSunatBajaEstado() != null ? comp.getSunatBajaEstado().name() : null);
            dto.setSunatMensaje(comp.getSunatBajaMensaje());
            dto.setSunatTicket(comp.getSunatBajaTicket());
            dto.setFechaEnvio(comp.getFechaEnvioBaja());
            dto.setFechaRespuesta(comp.getFechaRespuestaBaja());
            dto.setTieneEvidencia(saveSigned && comp.getSunatBajaEstado() == SunatEstado.ACEPTADA);
            dto.setPuedeEnviar(false);
            dto.setPuedeDarBaja(false);
            dto.setPuedeConsultarBaja(canConsultarBaja(comp.getSunatBajaEstado(), comp.getSunatBajaTicket()));
        } else {
            dto.setSunatEstado(comp.getSunatEstado() != null ? comp.getSunatEstado().name() : null);
            dto.setSunatMensaje(comp.getSunatMensaje());
            dto.setSunatTicket(comp.getSunatTicket());
            dto.setFechaEnvio(comp.getFechaEnvioSunat());
            dto.setFechaRespuesta(comp.getFechaRespuestaSunat());
            dto.setTieneEvidencia(saveSigned && comp.getSunatEstado() == SunatEstado.ACEPTADA);
            dto.setPuedeEnviar(canEnviarComprobante(comp));
            dto.setPuedeDarBaja(canDarBaja(comp));
            dto.setPuedeConsultarBaja(canConsultarBaja(comp.getSunatBajaEstado(), comp.getSunatBajaTicket()));
        }

        LocalDateTime orden = resolveOrdenFecha(
                usarRespuesta ? dto.getFechaRespuesta() : dto.getFechaEnvio(),
                usarRespuesta ? dto.getFechaEnvio() : null);
        return new SunatRow(dto, orden, comp.getId());
    }

    private SunatRow mapNotaCredito(NotaCredito nota, boolean saveSigned, boolean usarRespuesta) {
        SunatMonitorItemResponse dto = new SunatMonitorItemResponse();
        dto.setId(nota.getId());
        dto.setTipoDocumento("NOTA_CREDITO");
        dto.setNumero(resolveNumero(nota.getNumero(), nota.getSerie(), nota.getCorrelativo()));
        ComprobanteVenta comp = nota.getComprobanteVenta();
        dto.setReceptorNombre(comp != null ? comp.getReceptorNombre() : null);
        dto.setReceptorNumDoc(comp != null ? comp.getReceptorNumDoc() : null);
        dto.setSunatEstado(nota.getSunatEstado() != null ? nota.getSunatEstado().name() : null);
        dto.setSunatMensaje(nota.getSunatMensaje());
        dto.setSunatTicket(nota.getSunatTicket());
        dto.setFechaEnvio(nota.getFechaEnvioSunat());
        dto.setFechaRespuesta(nota.getFechaRespuestaSunat());
        dto.setEstadoInterno(nota.getEstado() != null ? nota.getEstado().name() : null);
        dto.setTotal(nota.getTotal());
        dto.setTieneEvidencia(saveSigned && nota.getSunatEstado() == SunatEstado.ACEPTADA);
        dto.setPuedeEnviar(canEnviarNota(nota.getEstado(), nota.getSunatEstado(), nota.getFechaEnvioSunat()));
        dto.setPuedeDarBaja(false);
        dto.setPuedeConsultarBaja(false);
        LocalDateTime orden = resolveOrdenFecha(
                usarRespuesta ? dto.getFechaRespuesta() : dto.getFechaEnvio(),
                usarRespuesta ? dto.getFechaEnvio() : null);
        return new SunatRow(dto, orden, nota.getId());
    }

    private SunatRow mapNotaDebito(NotaDebito nota, boolean saveSigned, boolean usarRespuesta) {
        SunatMonitorItemResponse dto = new SunatMonitorItemResponse();
        dto.setId(nota.getId());
        dto.setTipoDocumento("NOTA_DEBITO");
        dto.setNumero(resolveNumero(nota.getNumero(), nota.getSerie(), nota.getCorrelativo()));
        ComprobanteVenta comp = nota.getComprobanteVenta();
        dto.setReceptorNombre(comp != null ? comp.getReceptorNombre() : null);
        dto.setReceptorNumDoc(comp != null ? comp.getReceptorNumDoc() : null);
        dto.setSunatEstado(nota.getSunatEstado() != null ? nota.getSunatEstado().name() : null);
        dto.setSunatMensaje(nota.getSunatMensaje());
        dto.setSunatTicket(nota.getSunatTicket());
        dto.setFechaEnvio(nota.getFechaEnvioSunat());
        dto.setFechaRespuesta(nota.getFechaRespuestaSunat());
        dto.setEstadoInterno(nota.getEstado() != null ? nota.getEstado().name() : null);
        dto.setTotal(nota.getTotal());
        dto.setTieneEvidencia(saveSigned && nota.getSunatEstado() == SunatEstado.ACEPTADA);
        dto.setPuedeEnviar(canEnviarNota(nota.getEstado(), nota.getSunatEstado(), nota.getFechaEnvioSunat()));
        dto.setPuedeDarBaja(false);
        dto.setPuedeConsultarBaja(false);
        LocalDateTime orden = resolveOrdenFecha(
                usarRespuesta ? dto.getFechaRespuesta() : dto.getFechaEnvio(),
                usarRespuesta ? dto.getFechaEnvio() : null);
        return new SunatRow(dto, orden, nota.getId());
    }

    private boolean canEnviarComprobante(ComprobanteVenta comp) {
        if (comp == null) {
            return false;
        }
        if (comp.getEstado() != EstadoComprobanteVenta.EMITIDA) {
            return false;
        }
        TipoComprobanteVenta tipo = comp.getTipo();
        if (tipo != TipoComprobanteVenta.FACTURA && tipo != TipoComprobanteVenta.BOLETA) {
            return false;
        }
        return comp.getFechaEnvioSunat() == null && comp.getSunatEstado() == null;
    }

    private boolean canDarBaja(ComprobanteVenta comp) {
        if (comp == null) {
            return false;
        }
        if (comp.getEstado() != EstadoComprobanteVenta.EMITIDA) {
            return false;
        }
        TipoComprobanteVenta tipo = comp.getTipo();
        if (tipo != TipoComprobanteVenta.FACTURA && tipo != TipoComprobanteVenta.BOLETA) {
            return false;
        }
        if (comp.getSunatEstado() != SunatEstado.ACEPTADA) {
            return false;
        }
        SunatEstado bajaEstado = comp.getSunatBajaEstado();
        if (bajaEstado == SunatEstado.PENDIENTE || bajaEstado == SunatEstado.ACEPTADA) {
            return false;
        }
        if (comp.getEstado() == EstadoComprobanteVenta.ANULADO_POR_BAJA
                || comp.getEstado() == EstadoComprobanteVenta.ANULADO_POR_NC) {
            return false;
        }
        return true;
    }

    private boolean canConsultarBaja(SunatEstado estado, String ticket) {
        if (estado != SunatEstado.PENDIENTE) {
            return false;
        }
        return ticket != null && !ticket.isBlank();
    }

    private boolean canEnviarNota(EstadoComprobanteNota estado, SunatEstado sunatEstado, LocalDateTime fechaEnvio) {
        if (estado != EstadoComprobanteNota.EMITIDA) {
            return false;
        }
        return fechaEnvio == null && sunatEstado == null;
    }

    private LocalDateTime resolveOrdenFecha(LocalDateTime primary, LocalDateTime secondary) {
        if (primary != null) {
            return primary;
        }
        return secondary;
    }

    private String resolveNumero(ComprobanteVenta comp, boolean baja) {
        if (comp == null) {
            return null;
        }
        if (baja) {
            String serie = comp.getSunatBajaRaSerie();
            String correlativo = comp.getSunatBajaRaCorrelativo();
            if (serie != null && !serie.isBlank() && correlativo != null && !correlativo.isBlank()) {
                return serie + "-" + correlativo;
            }
        }
        return resolveNumero(comp.getNumero(), comp.getSerie(), comp.getCorrelativo());
    }

    private String resolveNumero(String numero, String serie, Integer correlativo) {
        if (numero != null && !numero.isBlank()) {
            return numero;
        }
        if (serie != null && correlativo != null) {
            return serie + "-" + String.format("%08d", correlativo);
        }
        return null;
    }

    private SunatEstado parseSunatEstado(String value) {
        if (value == null || value.isBlank()) {
            return null;
        }
        try {
            return SunatEstado.valueOf(value.trim().toUpperCase(Locale.ROOT));
        } catch (IllegalArgumentException ex) {
            return null;
        }
    }

    private TipoComprobanteVenta parseTipoComprobante(String value) {
        if (value == null || value.isBlank()) {
            return null;
        }
        try {
            return TipoComprobanteVenta.valueOf(value.trim().toUpperCase(Locale.ROOT));
        } catch (IllegalArgumentException ex) {
            return null;
        }
    }

    private EstadoComprobanteVenta parseEstadoVenta(String value) {
        if (value == null || value.isBlank()) {
            return null;
        }
        try {
            return EstadoComprobanteVenta.valueOf(value.trim().toUpperCase(Locale.ROOT));
        } catch (IllegalArgumentException ex) {
            return null;
        }
    }

    private EstadoComprobanteNota parseEstadoNota(String value) {
        if (value == null || value.isBlank()) {
            return null;
        }
        try {
            return EstadoComprobanteNota.valueOf(value.trim().toUpperCase(Locale.ROOT));
        } catch (IllegalArgumentException ex) {
            return null;
        }
    }

    private FormaPagoComprobante parseFormaPago(String value) {
        if (value == null || value.isBlank()) {
            return null;
        }
        try {
            return FormaPagoComprobante.valueOf(value.trim().toUpperCase(Locale.ROOT));
        } catch (IllegalArgumentException ex) {
            return null;
        }
    }

    private TipoPagoComprobante parseTipoPago(String value) {
        if (value == null || value.isBlank()) {
            return null;
        }
        try {
            return TipoPagoComprobante.valueOf(value.trim().toUpperCase(Locale.ROOT));
        } catch (IllegalArgumentException ex) {
            return null;
        }
    }

    private String normalize(String value) {
        if (value == null) {
            return null;
        }
        String normalized = value.trim().toUpperCase(Locale.ROOT);
        return normalized.isBlank() ? null : normalized;
    }

    private static class SunatRow {
        private final SunatMonitorItemResponse item;
        private final LocalDateTime orden;
        private final Long id;

        private SunatRow(SunatMonitorItemResponse item, LocalDateTime orden, Long id) {
            this.item = item;
            this.orden = orden;
            this.id = id;
        }

        public SunatMonitorItemResponse getItem() {
            return item;
        }

        public LocalDateTime getOrden() {
            return orden;
        }

        public Long getId() {
            return id;
        }
    }
}
