package com.factura.sistemafactura.importacion.service;

import com.factura.sistemafactura.config.security.CustomUserDetails;
import com.factura.sistemafactura.entity.almacen.Producto;
import com.factura.sistemafactura.entity.catalogos.Categoria;
import com.factura.sistemafactura.entity.enums.EstadoRegistro;
import com.factura.sistemafactura.entity.enums.TipoIgv;
import com.factura.sistemafactura.entity.personas.Usuario;
import com.factura.sistemafactura.importacion.dto.ImportacionErrorCodigo;
import com.factura.sistemafactura.importacion.dto.ImportacionErrorItem;
import com.factura.sistemafactura.importacion.dto.ImportacionItemInsertado;
import com.factura.sistemafactura.importacion.dto.ImportacionProductosResponse;
import com.factura.sistemafactura.importacion.exception.ImportacionCsvException;
import com.factura.sistemafactura.importacion.util.CsvProductoParser;
import com.factura.sistemafactura.importacion.util.CsvProductoParser.CsvParseResult;
import com.factura.sistemafactura.importacion.util.CsvProductoParser.CsvProductoRow;
import com.factura.sistemafactura.repository.almacen.ProductoRepository;
import com.factura.sistemafactura.repository.catalogos.CategoriaRepository;
import com.factura.sistemafactura.repository.personas.UsuarioRepository;
import org.slf4j.Logger;
import org.slf4j.LoggerFactory;
import org.springframework.beans.factory.annotation.Value;
import org.springframework.stereotype.Service;
import org.springframework.transaction.PlatformTransactionManager;
import org.springframework.transaction.TransactionDefinition;
import org.springframework.transaction.support.TransactionTemplate;
import org.springframework.web.multipart.MultipartFile;
import org.springframework.security.core.Authentication;
import org.springframework.security.core.context.SecurityContextHolder;

import java.io.BufferedReader;
import java.io.IOException;
import java.io.InputStreamReader;
import java.math.BigDecimal;
import java.nio.charset.StandardCharsets;
import java.util.ArrayList;
import java.util.HashMap;
import java.util.HashSet;
import java.util.List;
import java.util.Locale;
import java.util.Map;
import java.util.Set;
import java.util.stream.Collectors;

@Service
public class ImportacionProductoService {

    private static final Logger log = LoggerFactory.getLogger(ImportacionProductoService.class);
    private static final long DEFAULT_MAX_FILE_BYTES = 5L * 1024 * 1024;
    private static final Set<String> ALLOWED_MIME = Set.of(
            "text/csv",
            "application/vnd.ms-excel",
            "application/csv",
            "text/plain"
    );

    private final ProductoRepository productoRepository;
    private final CategoriaRepository categoriaRepository;
    private final UsuarioRepository usuarioRepository;
    private final TransactionTemplate txTemplate;
    private final TransactionTemplate txTemplateRequiresNew;
    private final long maxFileBytes;
    private final long usuarioFallbackId;

    public ImportacionProductoService(ProductoRepository productoRepository,
                                      CategoriaRepository categoriaRepository,
                                      UsuarioRepository usuarioRepository,
                                      PlatformTransactionManager transactionManager,
                                      @Value("${importacion.productos.max-file-size-bytes:0}") long maxFileBytes,
                                      @Value("${importacion.productos.usuario-fallback-id:0}") long usuarioFallbackId) {
        this.productoRepository = productoRepository;
        this.categoriaRepository = categoriaRepository;
        this.usuarioRepository = usuarioRepository;
        this.maxFileBytes = maxFileBytes > 0 ? maxFileBytes : DEFAULT_MAX_FILE_BYTES;
        this.usuarioFallbackId = usuarioFallbackId;
        this.txTemplate = new TransactionTemplate(transactionManager);
        this.txTemplateRequiresNew = new TransactionTemplate(transactionManager);
        this.txTemplateRequiresNew.setPropagationBehavior(TransactionDefinition.PROPAGATION_REQUIRES_NEW);
    }

    public ImportacionProductosResponse importar(MultipartFile file, boolean dryRun) {
        ImportacionProductosResponse response = new ImportacionProductosResponse();
        response.setDryRun(dryRun);

        if (file == null || file.isEmpty()) {
            addArchivoError(response, ImportacionErrorCodigo.CSV_INVALIDO, "file",
                    "No se envio un archivo CSV");
            return response;
        }
        if (file.getSize() > maxFileBytes) {
            addArchivoError(response, ImportacionErrorCodigo.CSV_INVALIDO, "file",
                    "El archivo supera el limite permitido");
            return response;
        }
        String contentType = file.getContentType();
        if (contentType != null) {
            String normalized = contentType.toLowerCase(Locale.ROOT);
            int idx = normalized.indexOf(';');
            if (idx > -1) {
                normalized = normalized.substring(0, idx).trim();
            }
            if (!ALLOWED_MIME.contains(normalized)) {
                addArchivoError(response, ImportacionErrorCodigo.CSV_INVALIDO, "file",
                        "Tipo de archivo no permitido");
                return response;
            }
        }

        Usuario usuarioRef = resolveUsuarioReferencia();
        CsvParseResult parseResult;
        try (BufferedReader reader = new BufferedReader(
                new InputStreamReader(file.getInputStream(), StandardCharsets.UTF_8))) {
            parseResult = new CsvProductoParser().parse(reader);
        } catch (ImportacionCsvException ex) {
            addArchivoError(response, ex.getCodigo(), ex.getCampo(), ex.getMessage());
            return response;
        } catch (IOException ex) {
            log.warn("Error leyendo CSV de importacion: {}", ex.getMessage());
            addArchivoError(response, ImportacionErrorCodigo.CSV_INVALIDO, "file",
                    "No se pudo leer el archivo CSV");
            return response;
        }

        response.setTotalFilas(parseResult.getTotalFilas());
        log.info("Importacion productos CSV: usuarioId={}, archivo={}, bytes={}, totalFilas={}",
                usuarioRef.getId(), safeFilename(file.getOriginalFilename()), file.getSize(), parseResult.getTotalFilas());

        List<RowContext> contexts = parseResult.getRows().stream()
                .map(RowContext::new)
                .collect(Collectors.toList());

        Map<String, List<RowContext>> rowsPorCodigo = new HashMap<>();
        for (RowContext ctx : contexts) {
            ctx.codigoInventarioTrim = trimToEmpty(ctx.row.getCodigoInventario());
            ctx.categoriaTrim = trimToEmpty(ctx.row.getCategoria());
            ctx.descripcionTrim = trimToEmpty(ctx.row.getDescripcion());
            if (!ctx.codigoInventarioTrim.isEmpty()) {
                rowsPorCodigo.computeIfAbsent(ctx.codigoInventarioTrim, k -> new ArrayList<>()).add(ctx);
            }
        }

        Set<String> codigos = rowsPorCodigo.keySet();
        Set<String> codigosExistentes = new HashSet<>();
        if (!codigos.isEmpty()) {
            codigosExistentes.addAll(productoRepository.findCodigosInventarioExistentes(codigos));
        }

        Set<String> categoriasBuscadas = contexts.stream()
                .map(ctx -> trimToEmpty(ctx.row.getCategoria()))
                .filter(v -> !v.isEmpty())
                .collect(Collectors.toSet());
        Map<String, Categoria> categoriaPorNombre = new HashMap<>();
        if (!categoriasBuscadas.isEmpty()) {
            List<Categoria> categorias = categoriaRepository.findByNombreTrimmedIn(categoriasBuscadas);
            for (Categoria categoria : categorias) {
                if (categoria != null && categoria.getNombre() != null) {
                    categoriaPorNombre.put(categoria.getNombre().trim(), categoria);
                }
            }
        }

        for (RowContext ctx : contexts) {
            validarBasico(ctx, codigosExistentes, categoriaPorNombre);
        }

        Set<String> codigosProcesados = new HashSet<>();
        for (RowContext ctx : contexts) {
            String codigo = ctx.codigoInventarioTrim;
            if (codigo.isEmpty()) {
                continue;
            }
            if (codigosProcesados.contains(codigo)) {
                ctx.errors.clear();
                ctx.addError(ImportacionErrorCodigo.DUPLICADO_EN_ARCHIVO, "codInventario",
                        "El codigo ya fue procesado anteriormente en el archivo, se inserto la primera ocurrencia");
                continue;
            }
            if (ctx.errors.isEmpty()) {
                codigosProcesados.add(codigo);
            }
        }

        List<RowContext> validRows = contexts.stream()
                .filter(ctx -> ctx.errors.isEmpty())
                .collect(Collectors.toList());

        if (dryRun) {
            response.setInsertados(validRows.size());
            response.setRechazados(response.getTotalFilas() - response.getInsertados());
            response.setErrores(collectErrors(contexts));
            logResumen(response);
            logRechazados(response);
            log.info("Importacion en dryRun=true, no se insertaron registros.");
            return response;
        }

        List<ImportacionItemInsertado> itemsInsertados = new ArrayList<>();
        if (!validRows.isEmpty()) {
            boolean batchOk = intentarBatchInsert(validRows, usuarioRef, itemsInsertados);
            if (!batchOk) {
                insertarPorFila(validRows, usuarioRef, itemsInsertados);
            }
        }

        response.setItemsInsertados(itemsInsertados);
        response.setErrores(collectErrors(contexts));
        response.setInsertados(itemsInsertados.size());
        response.setRechazados(response.getTotalFilas() - response.getInsertados());
        logResumen(response);
        logRechazados(response);
        return response;
    }

    private boolean intentarBatchInsert(List<RowContext> validRows, Usuario usuarioRef,
                                        List<ImportacionItemInsertado> itemsInsertados) {
        try {
            List<Producto> productos = new ArrayList<>();
            for (RowContext ctx : validRows) {
                productos.add(buildProducto(ctx, usuarioRef));
            }
            txTemplate.execute(status -> {
                productoRepository.saveAll(productos);
                productoRepository.flush();
                return null;
            });
            for (int i = 0; i < validRows.size(); i++) {
                Producto producto = productos.get(i);
                RowContext ctx = validRows.get(i);
                itemsInsertados.add(buildItemInsertado(ctx, producto));
            }
            return true;
        } catch (Exception ex) {
            log.warn("Fallo batch insert de productos: {}", ex.getMessage());
            return false;
        }
    }

    private void insertarPorFila(List<RowContext> validRows, Usuario usuarioRef,
                                 List<ImportacionItemInsertado> itemsInsertados) {
        for (RowContext ctx : validRows) {
            try {
                Producto producto = buildProducto(ctx, usuarioRef);
                txTemplateRequiresNew.execute(status -> {
                    productoRepository.save(producto);
                    productoRepository.flush();
                    return null;
                });
                itemsInsertados.add(buildItemInsertado(ctx, producto));
            } catch (Exception ex) {
                ctx.addError(ImportacionErrorCodigo.ERROR_INSERCION, "codigoInventario",
                        "No se pudo insertar el producto");
                log.warn("Error insertando fila {} codigo {}: {}", ctx.row.getFila(), ctx.codigoInventarioTrim,
                        ex.getMessage());
            }
        }
    }

    private void validarBasico(RowContext ctx, Set<String> codigosExistentes,
                               Map<String, Categoria> categoriaPorNombre) {
        if (ctx.descripcionTrim.isEmpty()) {
            ctx.addError(ImportacionErrorCodigo.NOMBRE_OBLIGATORIO, "descripcion",
                    "La descripcion es obligatoria");
        }

        if (ctx.codigoInventarioTrim.isEmpty()) {
            ctx.addError(ImportacionErrorCodigo.CODIGO_OBLIGATORIO, "codInventario",
                    "El codInventario es obligatorio");
        } else {
            if (ctx.codigoInventarioTrim.length() > 50) {
                ctx.addError(ImportacionErrorCodigo.CSV_INVALIDO, "codInventario",
                        "El codInventario supera el maximo permitido");
            }
        }

        ctx.precioUnitario = parsePrecio(ctx, ctx.row.getPrecioUnitario(), "precioUnitario");
        ctx.precioCompra = parsePrecio(ctx, ctx.row.getPrecioCompra(), "precioCompra");
        ctx.precioMayor = parsePrecio(ctx, ctx.row.getPrecioMayor(), "precioMayor");
        ctx.precioR = parsePrecioOptional(ctx, ctx.row.getPrecioR(), "precioR");
        ctx.estado = parseEstado(ctx, ctx.row.getEstado());

        if (ctx.categoriaTrim.isEmpty()) {
            ctx.addError(ImportacionErrorCodigo.CATEGORIA_OBLIGATORIA, "desccategoria",
                    "La desccategoria es obligatoria");
        } else {
            Categoria categoria = categoriaPorNombre.get(ctx.categoriaTrim);
            if (categoria == null) {
                ctx.addError(ImportacionErrorCodigo.CATEGORIA_NO_EXISTE, "desccategoria",
                        "La categoria '" + ctx.categoriaTrim + "' no existe en el sistema");
            } else {
                ctx.categoria = categoria;
            }
        }

        if (!ctx.codigoInventarioTrim.isEmpty() && codigosExistentes.contains(ctx.codigoInventarioTrim)) {
            ctx.addError(ImportacionErrorCodigo.DUPLICADO_EN_BD, "codInventario",
                    "El codigo_inventario ya existe en la base de datos");
        }
    }

    private BigDecimal parsePrecio(RowContext ctx, String raw, String campo) {
        String value = trimToEmpty(raw);
        if (value.isEmpty()) {
            return BigDecimal.ZERO;
        }
        try {
            BigDecimal parsed = new BigDecimal(value);
            if (parsed.compareTo(BigDecimal.ZERO) < 0) {
                ctx.addError(ImportacionErrorCodigo.PRECIO_NEGATIVO, campo,
                        "El precio no puede ser negativo");
                return null;
            }
            return parsed;
        } catch (NumberFormatException ex) {
            ctx.addError(ImportacionErrorCodigo.PRECIO_INVALIDO, campo,
                    "El precio no es numerico");
            return null;
        }
    }

    private BigDecimal parsePrecioOptional(RowContext ctx, String raw, String campo) {
        String value = trimToEmpty(raw);
        if (value.isEmpty()) {
            return null;
        }
        try {
            BigDecimal parsed = new BigDecimal(value);
            if (parsed.compareTo(BigDecimal.ZERO) < 0) {
                ctx.addError(ImportacionErrorCodigo.PRECIO_NEGATIVO, campo,
                        "El precio no puede ser negativo");
                return null;
            }
            return parsed;
        } catch (NumberFormatException ex) {
            ctx.addError(ImportacionErrorCodigo.PRECIO_INVALIDO, campo,
                    "El precio no es numerico");
            return null;
        }
    }

    private EstadoRegistro parseEstado(RowContext ctx, String raw) {
        String value = trimToEmpty(raw);
        if (value.isEmpty()) {
            return null;
        }
        try {
            return EstadoRegistro.from(value);
        } catch (IllegalArgumentException ex) {
            ctx.addError(ImportacionErrorCodigo.CSV_INVALIDO, "estado",
                    "El estado debe ser ACTIVO o INACTIVO");
            return null;
        }
    }

    private Producto buildProducto(RowContext ctx, Usuario usuarioRef) {
        Producto producto = new Producto();
        producto.setNombre(ctx.descripcionTrim);
        producto.setDetalle(null);
        producto.setCategoria(ctx.categoria);
        producto.setModelo(null);
        producto.setCodigoInventario(ctx.codigoInventarioTrim);
        producto.setEstado(ctx.estado != null ? ctx.estado : EstadoRegistro.ACTIVO);
        producto.setPrecioCompra(ctx.precioCompra != null ? ctx.precioCompra : BigDecimal.ZERO);
        producto.setPrecioMayor(ctx.precioMayor != null ? ctx.precioMayor : BigDecimal.ZERO);
        producto.setPrecioPreferencial(BigDecimal.ZERO);
        producto.setPrecioOferta(null);
        producto.setPrecioUnitario(ctx.precioUnitario != null ? ctx.precioUnitario : BigDecimal.ZERO);
        producto.setPrecioR(ctx.precioR);
        producto.setAfectoIgv(Boolean.TRUE);
        producto.setTipoIgv(TipoIgv.GRAVADO);
        producto.setFoto(null);
        producto.setUsuario(usuarioRef);
        return producto;
    }

    private ImportacionItemInsertado buildItemInsertado(RowContext ctx, Producto producto) {
        ImportacionItemInsertado item = new ImportacionItemInsertado();
        item.setFila(ctx.row.getFila());
        item.setProductoId(producto.getId());
        item.setCodigoInventario(ctx.codigoInventarioTrim);
        item.setCategoriaId(ctx.categoria != null ? ctx.categoria.getId() : null);
        return item;
    }

    private Usuario resolveUsuarioReferencia() {
        Usuario usuarioActual = obtenerUsuarioActual();
        if (usuarioActual == null || usuarioActual.getId() == null) {
            if (usuarioFallbackId > 0) {
                usuarioActual = usuarioRepository.findById(usuarioFallbackId)
                        .orElseThrow(() -> new IllegalStateException("Usuario fallback no existe"));
            } else {
                throw new IllegalStateException("No hay usuario autenticado y no hay fallback configurado");
            }
        }
        Usuario usuarioRef = new Usuario();
        usuarioRef.setId(usuarioActual.getId());
        return usuarioRef;
    }

    private Usuario obtenerUsuarioActual() {
        Authentication auth = SecurityContextHolder.getContext().getAuthentication();
        if (auth == null) {
            return null;
        }
        Object principal = auth.getPrincipal();
        if (principal instanceof CustomUserDetails) {
            return ((CustomUserDetails) principal).getUsuario();
        }
        if (auth.getName() != null) {
            return usuarioRepository.findByUsuarioIgnoreCase(auth.getName()).orElse(null);
        }
        return null;
    }

    private void addArchivoError(ImportacionProductosResponse response, ImportacionErrorCodigo code,
                                 String campo, String mensaje) {
        ImportacionErrorItem item = new ImportacionErrorItem();
        item.setFila(0);
        item.setCampo(campo);
        item.setCodigoError(code.name());
        item.setMensaje(mensaje);
        response.getErrores().add(item);
    }

    private List<ImportacionErrorItem> collectErrors(List<RowContext> contexts) {
        List<ImportacionErrorItem> all = new ArrayList<>();
        for (RowContext ctx : contexts) {
            all.addAll(ctx.errors);
        }
        return all;
    }

    private void logResumen(ImportacionProductosResponse response) {
        log.info("Resumen importacion productos: insertados={}, rechazados={}",
                response.getInsertados(), response.getRechazados());
    }

    private void logRechazados(ImportacionProductosResponse response) {
        for (ImportacionErrorItem error : response.getErrores()) {
            log.warn("Fila rechazada {} codigo {} error {}",
                    error.getFila(), error.getCodigoInventario(), error.getCodigoError());
        }
    }

    private String trimToEmpty(String value) {
        return value == null ? "" : value.trim();
    }

    private String safeFilename(String name) {
        return name == null ? "" : name;
    }

    private static class RowContext {
        private final CsvProductoRow row;
        private final List<ImportacionErrorItem> errors = new ArrayList<>();
        private String descripcionTrim = "";
        private String categoriaTrim = "";
        private String codigoInventarioTrim = "";
        private BigDecimal precioUnitario;
        private BigDecimal precioCompra;
        private BigDecimal precioMayor;
        private BigDecimal precioR;
        private EstadoRegistro estado;
        private Categoria categoria;

        private RowContext(CsvProductoRow row) {
            this.row = row;
        }

        private void addError(ImportacionErrorCodigo code, String campo, String mensaje) {
            ImportacionErrorItem item = new ImportacionErrorItem();
            item.setFila(row.getFila());
            item.setCodigoInventario(codigoInventarioTrim.isEmpty() ? null : codigoInventarioTrim);
            item.setCategoria(categoriaTrim.isEmpty() ? null : categoriaTrim);
            item.setCampo(campo);
            item.setCodigoError(code.name());
            item.setMensaje(mensaje);
            errors.add(item);
        }
    }
}
