package com.factura.sistemafactura.service.facturacion;

import com.factura.sistemafactura.config.security.CustomUserDetails;
import com.factura.sistemafactura.dto.facturacion.notas.base.ComprobanteNotaDetalleRequest;
import com.factura.sistemafactura.dto.facturacion.notas.base.ComprobanteNotaDetalleResponse;
import com.factura.sistemafactura.dto.facturacion.notas.base.ComprobanteNotaListResponse;
import com.factura.sistemafactura.dto.facturacion.notas.base.ComprobanteNotaRequest;
import com.factura.sistemafactura.dto.facturacion.notas.base.ComprobanteNotaResponse;
import com.factura.sistemafactura.entity.personas.Cliente;
import com.factura.sistemafactura.entity.facturacion.ComprobanteNota;
import com.factura.sistemafactura.entity.facturacion.ComprobanteNotaDetalle;
import com.factura.sistemafactura.entity.facturacion.ComprobanteVenta;
import com.factura.sistemafactura.entity.enums.EstadoComprobanteVenta;
import com.factura.sistemafactura.entity.enums.TipoComprobanteVenta;
import com.factura.sistemafactura.entity.personas.Usuario;
import com.factura.sistemafactura.entity.enums.EstadoComprobanteNota;
import com.factura.sistemafactura.entity.enums.TipoComprobanteNota;
import com.factura.sistemafactura.repository.facturacion.ComprobanteNotaRepository;
import com.factura.sistemafactura.repository.facturacion.ComprobanteVentaRepository;
import com.factura.sistemafactura.repository.personas.UsuarioRepository;
import org.springframework.security.core.Authentication;
import org.springframework.security.core.context.SecurityContextHolder;
import org.springframework.stereotype.Service;
import org.springframework.transaction.annotation.Transactional;

import java.math.BigDecimal;
import java.math.RoundingMode;
import java.time.LocalDateTime;
import java.util.ArrayList;
import java.util.List;
import java.util.stream.Collectors;

@Service
public class ComprobanteNotaService {

    private static final BigDecimal IGV_RATE = new BigDecimal("0.18");
    private static final BigDecimal ZERO = new BigDecimal("0.00");

    private final ComprobanteNotaRepository comprobanteNotaRepository;
    private final ComprobanteVentaRepository comprobanteVentaRepository;
    private final UsuarioRepository usuarioRepository;

    public ComprobanteNotaService(ComprobanteNotaRepository comprobanteNotaRepository,
            ComprobanteVentaRepository comprobanteVentaRepository,
            UsuarioRepository usuarioRepository) {
        this.comprobanteNotaRepository = comprobanteNotaRepository;
        this.comprobanteVentaRepository = comprobanteVentaRepository;
        this.usuarioRepository = usuarioRepository;
    }

    @Transactional(readOnly = true)
    public List<ComprobanteNotaListResponse> listar(TipoComprobanteNota tipo) {
        return comprobanteNotaRepository.findByTipoOrderByFechaEmisionDesc(tipo)
                .stream()
                .map(this::mapearListado)
                .collect(Collectors.toList());
    }

    @Transactional(readOnly = true)
    public ComprobanteNotaResponse obtener(TipoComprobanteNota tipo, Long id) {
        ComprobanteNota nota = comprobanteNotaRepository.findById(id)
                .orElseThrow(() -> new IllegalArgumentException("Nota no encontrada"));
        if (nota.getTipo() != tipo) {
            throw new IllegalArgumentException("Nota no corresponde al tipo solicitado");
        }
        return mapearDetalle(nota);
    }

    @Transactional
    public ComprobanteNotaResponse guardar(TipoComprobanteNota tipo, ComprobanteNotaRequest request) {
        if (request == null) {
            throw new IllegalArgumentException("Solicitud inválida");
        }
        if (request.getComprobanteId() == null) {
            throw new IllegalArgumentException("Debe seleccionar un comprobante");
        }
        if (request.getMotivo() == null || request.getMotivo().isBlank()) {
            throw new IllegalArgumentException("El motivo es obligatorio");
        }

        EstadoComprobanteNota estado = request.getEstado() != null ? request.getEstado() : EstadoComprobanteNota.BORRADOR;
        List<ComprobanteNotaDetalleRequest> detallesRequest = request.getDetalles();
        if (detallesRequest == null || detallesRequest.isEmpty()) {
            throw new IllegalArgumentException("La nota requiere al menos un detalle");
        }

        ComprobanteVenta comprobante = comprobanteVentaRepository.findById(request.getComprobanteId())
                .orElseThrow(() -> new IllegalArgumentException("Comprobante no encontrado"));
        if (comprobante.getEstado() != EstadoComprobanteVenta.EMITIDA) {
            throw new IllegalArgumentException("Solo se permiten notas sobre comprobantes emitidos");
        }
        if (comprobante.getTipo() != TipoComprobanteVenta.FACTURA) {
            throw new IllegalArgumentException("Solo se permiten notas sobre facturas emitidas");
        }

        Usuario usuario = obtenerUsuarioActual();
        if (usuario == null || usuario.getId() == null) {
            throw new IllegalStateException("No se pudo resolver el usuario autenticado");
        }

        ComprobanteNota nota;
        if (request.getId() != null) {
            nota = comprobanteNotaRepository.findById(request.getId())
                    .orElseThrow(() -> new IllegalArgumentException("Nota no encontrada"));
            if (nota.getEstado() != EstadoComprobanteNota.BORRADOR) {
                throw new IllegalStateException("Solo se pueden editar notas en borrador");
            }
            if (nota.getTipo() != tipo) {
                throw new IllegalArgumentException("Nota no corresponde al tipo solicitado");
            }
            nota.getDetalles().clear();
        } else {
            nota = new ComprobanteNota();
            nota.setUsuario(crearReferenciaUsuario(usuario.getId()));
        }

        Totales totales = calcularTotales(detallesRequest, tipo);
        validarMontosRequest(request, totales, tipo);

        nota.setTipo(tipo);
        nota.setComprobanteVenta(comprobante);
        nota.setMotivo(request.getMotivo().trim());
        nota.setSubtotal(totales.subtotal);
        nota.setIgv(totales.igv);
        nota.setTotal(totales.total);
        nota.setEstado(estado);
        if (nota.getFechaEmision() == null) {
            nota.setFechaEmision(LocalDateTime.now());
        }

        if (estado == EstadoComprobanteNota.EMITIDA) {
            asignarNumeracion(nota);
        }

        for (ComprobanteNotaDetalleRequest detReq : detallesRequest) {
            ComprobanteNotaDetalle det = new ComprobanteNotaDetalle();
            det.setComprobanteNota(nota);
            det.setCantidad(detReq.getCantidad());
            det.setDescripcion(detReq.getDescripcion().trim());
            det.setPrecioUnitario(detReq.getPrecioUnitario());
            det.setImporte(calcularImporte(detReq.getCantidad(), detReq.getPrecioUnitario(), tipo));
            nota.getDetalles().add(det);
        }

        ComprobanteNota guardada = comprobanteNotaRepository.save(nota);
        return mapearDetalle(guardada);
    }

    private Totales calcularTotales(List<ComprobanteNotaDetalleRequest> detalles, TipoComprobanteNota tipo) {
        BigDecimal subtotal = ZERO;
        for (ComprobanteNotaDetalleRequest det : detalles) {
            validarDetalle(det);
            BigDecimal importe = det.getPrecioUnitario()
                    .multiply(BigDecimal.valueOf(det.getCantidad()))
                    .setScale(2, RoundingMode.HALF_UP);
            subtotal = subtotal.add(importe);
        }
        BigDecimal igv = subtotal.multiply(IGV_RATE).setScale(2, RoundingMode.HALF_UP);
        BigDecimal total = subtotal.add(igv).setScale(2, RoundingMode.HALF_UP);
        BigDecimal factor = tipo == TipoComprobanteNota.CREDITO ? new BigDecimal("-1") : BigDecimal.ONE;
        return new Totales(
                subtotal.multiply(factor),
                igv.multiply(factor),
                total.multiply(factor)
        );
    }

    private BigDecimal calcularImporte(Integer cantidad, BigDecimal precioUnitario, TipoComprobanteNota tipo) {
        BigDecimal importe = precioUnitario.multiply(BigDecimal.valueOf(cantidad)).setScale(2, RoundingMode.HALF_UP);
        if (tipo == TipoComprobanteNota.CREDITO) {
            return importe.negate();
        }
        return importe;
    }

    private void validarDetalle(ComprobanteNotaDetalleRequest det) {
        if (det == null) {
            throw new IllegalArgumentException("Detalle inválido");
        }
        if (det.getCantidad() == null || det.getCantidad() < 1) {
            throw new IllegalArgumentException("La cantidad debe ser mayor a cero");
        }
        if (det.getDescripcion() == null || det.getDescripcion().isBlank()) {
            throw new IllegalArgumentException("La descripción es obligatoria");
        }
        if (det.getPrecioUnitario() == null || det.getPrecioUnitario().compareTo(BigDecimal.ZERO) <= 0) {
            throw new IllegalArgumentException("El precio unitario debe ser mayor a cero");
        }
    }

    private void validarMontosRequest(ComprobanteNotaRequest request, Totales totales, TipoComprobanteNota tipo) {
        if (request.getSubtotal() != null && !montoCompatible(request.getSubtotal(), totales.subtotal, tipo)) {
            throw new IllegalArgumentException("Subtotal inválido");
        }
        if (request.getIgv() != null && !montoCompatible(request.getIgv(), totales.igv, tipo)) {
            throw new IllegalArgumentException("IGV inválido");
        }
        if (request.getTotal() != null && !montoCompatible(request.getTotal(), totales.total, tipo)) {
            throw new IllegalArgumentException("Total inválido");
        }
    }

    private boolean montoCompatible(BigDecimal request, BigDecimal calculado, TipoComprobanteNota tipo) {
        if (request == null || calculado == null) return true;
        BigDecimal req = request.setScale(2, RoundingMode.HALF_UP);
        BigDecimal calc = calculado.setScale(2, RoundingMode.HALF_UP);
        if (req.compareTo(calc) == 0) {
            return true;
        }
        if (tipo == TipoComprobanteNota.CREDITO) {
            return req.abs().compareTo(calc.abs()) == 0;
        }
        return false;
    }

    private void asignarNumeracion(ComprobanteNota nota) {
        String serie = nota.getSerie();
        if (serie == null || serie.isBlank()) {
            serie = nota.getTipo() == TipoComprobanteNota.CREDITO ? "NC01" : "ND01";
            nota.setSerie(serie);
        }
        if (nota.getCorrelativo() == null) {
            Integer max = comprobanteNotaRepository.findMaxCorrelativo(nota.getTipo(), serie);
            nota.setCorrelativo(max == null ? 1 : max + 1);
        }
        if (nota.getNumero() == null || nota.getNumero().isBlank()) {
            String numero = serie + "-" + String.format("%08d", nota.getCorrelativo());
            nota.setNumero(numero);
        }
    }

    private ComprobanteNotaListResponse mapearListado(ComprobanteNota nota) {
        ComprobanteNotaListResponse resp = new ComprobanteNotaListResponse();
        resp.setId(nota.getId());
        resp.setSerie(nota.getSerie());
        resp.setCorrelativo(nota.getCorrelativo());
        resp.setNumero(resolverNumeroNota(nota));
        resp.setFechaEmision(nota.getFechaEmision());
        ComprobanteVenta comp = nota.getComprobanteVenta();
        Cliente cliente = comp != null ? comp.getCliente() : null;
        resp.setClienteNombre(buildNombreCliente(cliente));
        resp.setClienteDocumento(obtenerDocumentoCliente(cliente));
        resp.setComprobanteAfectado(resolverNumeroComprobante(comp));
        resp.setMotivo(nota.getMotivo());
        resp.setSubtotal(nota.getSubtotal());
        resp.setIgv(nota.getIgv());
        resp.setTotal(nota.getTotal());
        resp.setEstado(nota.getEstado() != null ? nota.getEstado().name() : null);
        return resp;
    }

    private ComprobanteNotaResponse mapearDetalle(ComprobanteNota nota) {
        ComprobanteNotaResponse resp = new ComprobanteNotaResponse();
        resp.setId(nota.getId());
        resp.setTipo(nota.getTipo() != null ? nota.getTipo().name() : null);
        resp.setSerie(nota.getSerie());
        resp.setCorrelativo(nota.getCorrelativo());
        resp.setNumero(resolverNumeroNota(nota));
        resp.setFechaEmision(nota.getFechaEmision());
        ComprobanteVenta comp = nota.getComprobanteVenta();
        resp.setComprobanteId(comp != null ? comp.getId() : null);
        resp.setComprobanteAfectado(resolverNumeroComprobante(comp));
        resp.setComprobanteFechaEmision(comp != null ? resolveFechaEmision(comp) : null);
        resp.setComprobanteTotal(comp != null ? comp.getTotal() : null);
        Cliente cliente = comp != null ? comp.getCliente() : null;
        resp.setClienteNombre(buildNombreCliente(cliente));
        resp.setClienteDocumento(obtenerDocumentoCliente(cliente));
        resp.setMotivo(nota.getMotivo());
        resp.setSubtotal(nota.getSubtotal());
        resp.setIgv(nota.getIgv());
        resp.setTotal(nota.getTotal());
        resp.setEstado(nota.getEstado() != null ? nota.getEstado().name() : null);
        List<ComprobanteNotaDetalleResponse> dets = nota.getDetalles() == null ? List.of()
                : nota.getDetalles().stream().map(det -> {
                    ComprobanteNotaDetalleResponse d = new ComprobanteNotaDetalleResponse();
                    d.setCantidad(det.getCantidad());
                    d.setDescripcion(det.getDescripcion());
                    d.setPrecioUnitario(det.getPrecioUnitario());
                    d.setImporte(det.getImporte());
                    return d;
                }).collect(Collectors.toList());
        resp.setDetalles(dets);
        return resp;
    }

    private String resolverNumeroNota(ComprobanteNota nota) {
        if (nota == null) return null;
        if (nota.getNumero() != null && !nota.getNumero().isBlank()) {
            return nota.getNumero();
        }
        if (nota.getSerie() != null && nota.getCorrelativo() != null) {
            return nota.getSerie() + "-" + String.format("%08d", nota.getCorrelativo());
        }
        return null;
    }

    private String resolverNumeroComprobante(ComprobanteVenta comp) {
        if (comp == null) return null;
        if (comp.getNumero() != null && !comp.getNumero().isBlank()) {
            return comp.getNumero();
        }
        if (comp.getSerie() != null && comp.getCorrelativo() != null) {
            return comp.getSerie() + "-" + String.format("%08d", comp.getCorrelativo());
        }
        return null;
    }

    private LocalDateTime resolveFechaEmision(ComprobanteVenta comp) {
        if (comp == null) return null;
        return comp.getFechaEmisionReal() != null ? comp.getFechaEmisionReal() : comp.getFechaEmision();
    }

    private String buildNombreCliente(Cliente cliente) {
        if (cliente == null) return null;
        if (cliente.getRazonSocial() != null && !cliente.getRazonSocial().isBlank()) {
            return cliente.getRazonSocial();
        }
        StringBuilder sb = new StringBuilder();
        if (cliente.getNombres() != null && !cliente.getNombres().isBlank()) sb.append(cliente.getNombres()).append(" ");
        if (cliente.getApellidoPaterno() != null && !cliente.getApellidoPaterno().isBlank()) sb.append(cliente.getApellidoPaterno()).append(" ");
        if (cliente.getApellidoMaterno() != null && !cliente.getApellidoMaterno().isBlank()) sb.append(cliente.getApellidoMaterno());
        String nombre = sb.toString().trim();
        return nombre.isEmpty() ? cliente.getNumeroDocumento() : nombre;
    }

    private String obtenerDocumentoCliente(Cliente cliente) {
        if (cliente == null) return null;
        if (cliente.getRuc() != null && !cliente.getRuc().isBlank()) {
            return cliente.getRuc();
        }
        return cliente.getNumeroDocumento();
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

    private Usuario crearReferenciaUsuario(Long id) {
        if (id == null) return null;
        Usuario usuario = new Usuario();
        usuario.setId(id);
        return usuario;
    }

    private static final class Totales {
        private final BigDecimal subtotal;
        private final BigDecimal igv;
        private final BigDecimal total;

        private Totales(BigDecimal subtotal, BigDecimal igv, BigDecimal total) {
            this.subtotal = subtotal;
            this.igv = igv;
            this.total = total;
        }
    }
}
