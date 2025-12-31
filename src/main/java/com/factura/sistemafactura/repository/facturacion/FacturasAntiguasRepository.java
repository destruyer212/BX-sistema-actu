package com.factura.sistemafactura.repository.facturacion;

import com.factura.sistemafactura.dto.facturacion.facturasantiguas.FacturaAntiguaCabeceraDTO;
import com.factura.sistemafactura.dto.facturacion.facturasantiguas.FacturaAntiguaDetalleDTO;
import org.slf4j.Logger;
import org.slf4j.LoggerFactory;
import org.springframework.dao.EmptyResultDataAccessException;
import org.springframework.data.domain.Page;
import org.springframework.data.domain.PageImpl;
import org.springframework.data.domain.Pageable;
import org.springframework.jdbc.core.RowMapper;
import org.springframework.jdbc.core.namedparam.MapSqlParameterSource;
import org.springframework.jdbc.core.namedparam.NamedParameterJdbcTemplate;
import org.springframework.stereotype.Repository;

import java.sql.ResultSet;
import java.sql.SQLException;
import java.sql.Timestamp;
import java.time.LocalDateTime;
import java.util.List;
import java.util.Optional;

@Repository
public class FacturasAntiguasRepository {

    private static final Logger logger = LoggerFactory.getLogger(FacturasAntiguasRepository.class);
    private static final String CABECERA_COLUMNS = "comprobanteId, tipoComprobId, serieComprob, numComprob, "
            + "NULLIF(fecha_emision, '0000-00-00 00:00:00') AS fecha_emision, clienteId, personaid, "
            + "tipodocumento_id, cliente_documento, "
            + "cliente_nombre, cliente_direccion, cliente_ubigeo, correo, telefonocon, "
            + "contacto, formaPagoId, tipoCondPagoId, periodoCondPago, "
            + "NULLIF(fecVctoPag, '0000-00-00 00:00:00') AS fecVctoPag, "
            + "diasVctoPag, cuotVctoPag, obsVctoPag, tipo_pago, subTotal, igvTotal, total, "
            + "estadoId, created_user, updated_user, NULLIF(updated_at, '0000-00-00 00:00:00') AS updated_at";

    private static final String DETALLE_COLUMNS = "comprobanteId, serieComprob, numComprob, fecha_emision, "
            + "numItem, productoId, descripcion_item, codInventario, cantItem, "
            + "precioUniItemSinIgv, igvItem, precioUniItem, subTotalItem, igvTotalItem, totalItem";

    private final NamedParameterJdbcTemplate jdbcTemplate;

    public FacturasAntiguasRepository(NamedParameterJdbcTemplate jdbcTemplate) {
        this.jdbcTemplate = jdbcTemplate;
    }

    public Page<FacturaAntiguaCabeceraDTO> findCabeceras(String query, Pageable pageable) {
        MapSqlParameterSource params = new MapSqlParameterSource();
        String whereClause = buildWhereClause(query, params);
        String sql = "SELECT " + CABECERA_COLUMNS + " FROM kevinPruebas.comprobantes_export" + whereClause
                + " ORDER BY fecha_emision DESC, comprobanteId DESC "
                + " LIMIT :limit OFFSET :offset";
        params.addValue("limit", pageable.getPageSize());
        params.addValue("offset", pageable.getOffset());
        List<FacturaAntiguaCabeceraDTO> content = jdbcTemplate.query(sql, params, CABECERA_MAPPER);

        String countSql = "SELECT COUNT(*) FROM kevinPruebas.comprobantes_export" + whereClause;
        Long total = jdbcTemplate.queryForObject(countSql, params, Long.class);
        return new PageImpl<>(content, pageable, total != null ? total : 0L);
    }

    public Optional<FacturaAntiguaCabeceraDTO> findCabeceraById(Integer comprobanteId) {
        String sql = "SELECT " + CABECERA_COLUMNS + " FROM kevinPruebas.comprobantes_export "
                + "WHERE comprobanteId = :comprobanteId";
        MapSqlParameterSource params = new MapSqlParameterSource("comprobanteId", comprobanteId);
        try {
            FacturaAntiguaCabeceraDTO dto = jdbcTemplate.queryForObject(sql, params, CABECERA_MAPPER);
            return Optional.ofNullable(dto);
        } catch (EmptyResultDataAccessException ex) {
            return Optional.empty();
        }
    }

    public List<FacturaAntiguaDetalleDTO> findDetallesById(Integer comprobanteId) {
        String sql = "SELECT " + DETALLE_COLUMNS + " FROM kevinPruebas.comprobantes_detalle_export "
                + "WHERE comprobanteId = :comprobanteId ORDER BY numItem ASC";
        MapSqlParameterSource params = new MapSqlParameterSource("comprobanteId", comprobanteId);
        return jdbcTemplate.query(sql, params, DETALLE_MAPPER);
    }

    private String buildWhereClause(String query, MapSqlParameterSource params) {
        if (query == null || query.trim().isEmpty()) {
            return "";
        }
        String search = "%" + query.trim() + "%";
        params.addValue("q", search);
        return " WHERE serieComprob LIKE :q "
                + "OR numComprob LIKE :q "
                + "OR cliente_nombre LIKE :q "
                + "OR cliente_documento LIKE :q "
                + "OR CONCAT(serieComprob, '-', numComprob) LIKE :q";
    }

    private static final RowMapper<FacturaAntiguaCabeceraDTO> CABECERA_MAPPER = new RowMapper<FacturaAntiguaCabeceraDTO>() {
        @Override
        public FacturaAntiguaCabeceraDTO mapRow(ResultSet rs, int rowNum) throws SQLException {
            FacturaAntiguaCabeceraDTO dto = new FacturaAntiguaCabeceraDTO();
            Integer comprobanteId = getInteger(rs, "comprobanteId");
            dto.setComprobanteId(comprobanteId);
            dto.setTipoComprobId(getInteger(rs, "tipoComprobId"));
            dto.setSerieComprob(rs.getString("serieComprob"));
            dto.setNumComprob(rs.getString("numComprob"));
            dto.setFechaEmision(getLocalDateTime(rs, "fecha_emision", comprobanteId));
            dto.setClienteId(getInteger(rs, "clienteId"));
            dto.setPersonaId(getInteger(rs, "personaid"));
            dto.setTipoDocumentoId(getInteger(rs, "tipodocumento_id"));
            dto.setClienteDocumento(rs.getString("cliente_documento"));
            dto.setClienteNombre(rs.getString("cliente_nombre"));
            dto.setClienteDireccion(rs.getString("cliente_direccion"));
            dto.setClienteUbigeo(rs.getString("cliente_ubigeo"));
            dto.setCorreo(rs.getString("correo"));
            dto.setTelefonocon(rs.getString("telefonocon"));
            dto.setContacto(rs.getString("contacto"));
            dto.setFormaPagoId(getInteger(rs, "formaPagoId"));
            dto.setTipoCondPagoId(getInteger(rs, "tipoCondPagoId"));
            dto.setPeriodoCondPago(rs.getString("periodoCondPago"));
            dto.setFecVctoPag(getLocalDateTime(rs, "fecVctoPag", comprobanteId));
            dto.setDiasVctoPag(getInteger(rs, "diasVctoPag"));
            dto.setCuotVctoPag(getInteger(rs, "cuotVctoPag"));
            dto.setObsVctoPag(rs.getString("obsVctoPag"));
            dto.setTipoPago(rs.getString("tipo_pago"));
            dto.setSubTotal(rs.getBigDecimal("subTotal"));
            dto.setIgvTotal(rs.getBigDecimal("igvTotal"));
            dto.setTotal(rs.getBigDecimal("total"));
            dto.setEstadoId(getInteger(rs, "estadoId"));
            dto.setCreatedUser(getInteger(rs, "created_user"));
            dto.setUpdatedUser(getInteger(rs, "updated_user"));
            dto.setUpdatedAt(getLocalDateTime(rs, "updated_at", comprobanteId));
            return dto;
        }
    };

    private static final RowMapper<FacturaAntiguaDetalleDTO> DETALLE_MAPPER = new RowMapper<FacturaAntiguaDetalleDTO>() {
        @Override
        public FacturaAntiguaDetalleDTO mapRow(ResultSet rs, int rowNum) throws SQLException {
            FacturaAntiguaDetalleDTO dto = new FacturaAntiguaDetalleDTO();
            Integer comprobanteId = getInteger(rs, "comprobanteId");
            dto.setComprobanteId(comprobanteId);
            dto.setSerieComprob(rs.getString("serieComprob"));
            dto.setNumComprob(rs.getString("numComprob"));
            dto.setFechaEmision(getLocalDateTime(rs, "fecha_emision", comprobanteId));
            dto.setNumItem(getInteger(rs, "numItem"));
            dto.setProductoId(getInteger(rs, "productoId"));
            dto.setDescripcionItem(rs.getString("descripcion_item"));
            dto.setCodInventario(rs.getString("codInventario"));
            dto.setCantItem(getInteger(rs, "cantItem"));
            dto.setPrecioUniItemSinIgv(rs.getBigDecimal("precioUniItemSinIgv"));
            dto.setIgvItem(rs.getBigDecimal("igvItem"));
            dto.setPrecioUniItem(rs.getBigDecimal("precioUniItem"));
            dto.setSubTotalItem(rs.getBigDecimal("subTotalItem"));
            dto.setIgvTotalItem(rs.getBigDecimal("igvTotalItem"));
            dto.setTotalItem(rs.getBigDecimal("totalItem"));
            return dto;
        }
    };

    private static Integer getInteger(ResultSet rs, String column) throws SQLException {
        Object value = rs.getObject(column);
        if (value == null) {
            return null;
        }
        if (value instanceof Number) {
            return ((Number) value).intValue();
        }
        return Integer.valueOf(value.toString());
    }

    private static LocalDateTime getLocalDateTime(ResultSet rs, String column, Integer comprobanteId) {
        try {
            Timestamp timestamp = rs.getTimestamp(column);
            return timestamp != null ? timestamp.toLocalDateTime() : null;
        } catch (SQLException | RuntimeException ex) {
            String idInfo = comprobanteId != null ? comprobanteId.toString() : "-";
            logger.warn("Fecha invalida en columna {} para comprobanteId={} (se retorna null)", column, idInfo, ex);
            return null;
        }
    }
}
