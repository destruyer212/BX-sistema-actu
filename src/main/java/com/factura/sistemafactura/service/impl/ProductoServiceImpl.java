package com.factura.sistemafactura.service.impl;

import com.factura.sistemafactura.dto.almacen.productos.MotivoBloqueoTipoIgv;
import com.factura.sistemafactura.dto.almacen.productos.ProductoListadoResponse;
import com.factura.sistemafactura.dto.almacen.productos.ProductoRequest;
import com.factura.sistemafactura.dto.almacen.productos.ProductoResponse;
import com.factura.sistemafactura.dto.almacen.productos.ProductoFotoResponse;
import com.factura.sistemafactura.dto.almacen.productos.ProductoStockAlmacenResponse;
import com.factura.sistemafactura.entity.catalogos.Categoria;
import com.factura.sistemafactura.config.security.CustomUserDetails;
import com.factura.sistemafactura.entity.enums.EstadoRegistro;
import com.factura.sistemafactura.entity.catalogos.Marca;
import com.factura.sistemafactura.entity.catalogos.Modelo;
import com.factura.sistemafactura.entity.almacen.Almacen;
import com.factura.sistemafactura.entity.almacen.Producto;
import com.factura.sistemafactura.entity.almacen.StockAlmacen;
import com.factura.sistemafactura.entity.personas.Usuario;
import com.factura.sistemafactura.entity.enums.TipoIgv;
import com.factura.sistemafactura.repository.facturacion.ComprobanteVentaDetalleRepository;
import com.factura.sistemafactura.repository.facturacion.NotaPedidoDetalleRepository;
import com.factura.sistemafactura.repository.almacen.AlmacenRepository;
import com.factura.sistemafactura.repository.catalogos.CategoriaRepository;
import com.factura.sistemafactura.repository.catalogos.ModeloRepository;
import com.factura.sistemafactura.repository.almacen.ProductoRepository;
import com.factura.sistemafactura.repository.almacen.StockAlmacenRepository;
import com.factura.sistemafactura.repository.personas.UsuarioRepository;
import com.factura.sistemafactura.service.almacen.ProductoService;
import com.factura.sistemafactura.service.storage.StorageService;
import org.slf4j.Logger;
import org.slf4j.LoggerFactory;
import org.springframework.beans.factory.annotation.Value;
import org.springframework.data.domain.Page;
import org.springframework.data.domain.Pageable;
import org.springframework.data.jpa.domain.Specification;
import org.springframework.security.core.Authentication;
import org.springframework.security.core.context.SecurityContextHolder;
import org.springframework.stereotype.Service;
import org.springframework.transaction.annotation.Transactional;
import org.springframework.util.StringUtils;
import org.springframework.web.multipart.MultipartFile;

import javax.persistence.criteria.Join;
import javax.persistence.criteria.JoinType;
import javax.persistence.criteria.Root;
import javax.persistence.criteria.Subquery;
import java.net.URI;
import java.net.URLDecoder;
import java.math.BigDecimal;
import java.time.LocalDate;
import java.time.LocalDateTime;
import java.nio.charset.StandardCharsets;
import java.util.Comparator;
import java.util.Collections;
import java.util.HashMap;
import java.util.List;
import java.util.Locale;
import java.util.Map;
import java.util.Set;
import java.util.UUID;
import java.util.stream.Collectors;

@Service
public class ProductoServiceImpl implements ProductoService {

    private static final Logger log = LoggerFactory.getLogger(ProductoServiceImpl.class);
    private static final List<Long> ALMACENES_DEFECTO = List.of(1L, 2L, 3L);
    private static final Set<String> ALLOWED_EXT = Set.of("jpg", "jpeg", "png", "webp");
    private static final int FOTO_PRESIGN_MINUTES = 10;

    private final ProductoRepository productoRepository;
    private final CategoriaRepository categoriaRepository;
    private final StockAlmacenRepository stockAlmacenRepository;
    private final AlmacenRepository almacenRepository;
    private final UsuarioRepository usuarioRepository;
    private final ModeloRepository modeloRepository;
    private final ComprobanteVentaDetalleRepository comprobanteVentaDetalleRepository;
    private final NotaPedidoDetalleRepository notaPedidoDetalleRepository;
    private final StorageService storageService;

    @Value("${upload.maxFileSizeBytes:5242880}")
    private long maxFotoBytes;

    @Value("${upload.allowedMimeTypes:image/jpeg,image/jpg,image/png,image/webp}")
    private String allowedMimeTypes;

    @Value("${aws.s3.prefix.productos:productos/imagenes}")
    private String fotoPrefix;

    @Value("${aws.s3.bucket:}")
    private String s3Bucket;

    public ProductoServiceImpl(ProductoRepository productoRepository,
                               CategoriaRepository categoriaRepository,
                               StockAlmacenRepository stockAlmacenRepository,
                               AlmacenRepository almacenRepository,
                               UsuarioRepository usuarioRepository,
                               ModeloRepository modeloRepository,
                               ComprobanteVentaDetalleRepository comprobanteVentaDetalleRepository,
                               NotaPedidoDetalleRepository notaPedidoDetalleRepository,
                               StorageService storageService) {
        this.productoRepository = productoRepository;
        this.categoriaRepository = categoriaRepository;
        this.stockAlmacenRepository = stockAlmacenRepository;
        this.almacenRepository = almacenRepository;
        this.usuarioRepository = usuarioRepository;
        this.modeloRepository = modeloRepository;
        this.comprobanteVentaDetalleRepository = comprobanteVentaDetalleRepository;
        this.notaPedidoDetalleRepository = notaPedidoDetalleRepository;
        this.storageService = storageService;
    }

    @Override
    @Transactional(readOnly = true)
    public Page<ProductoListadoResponse> listar(String texto,
                                                Long categoriaId,
                                                Long marcaId,
                                                Long modeloId,
                                                EstadoRegistro estado,
                                                LocalDate fechaInicio,
                                                LocalDate fechaFin,
                                                String stockOperador,
                                                Integer stockValor,
                                                Pageable pageable) {
        Specification<Producto> spec = buildSpecification(texto, categoriaId, marcaId, modeloId, estado,
                fechaInicio, fechaFin, stockOperador, stockValor);
        Page<Producto> page = productoRepository.findAll(spec, pageable);
        List<Long> productoIds = page.getContent().stream().map(Producto::getId).toList();
        Map<Long, Map<Long, Integer>> stocks = obtenerStocksPorProducto(productoIds);
        return page.map(producto -> {
            Map<Long, Integer> stockProducto = stocks.getOrDefault(producto.getId(), Collections.emptyMap());
            int stock1 = stockProducto.getOrDefault(1L, 0);
            int stock2 = stockProducto.getOrDefault(2L, 0);
            int stock3 = stockProducto.getOrDefault(3L, 0);
            return ProductoListadoResponse.from(producto, stock1, stock2, stock3);
        });
    }

    @Override
    @Transactional(readOnly = true)
    public ProductoResponse obtener(Long id) {
        Producto producto = productoRepository.findById(id)
                .orElseThrow(() -> new IllegalArgumentException("Producto no encontrado"));
        int stock1 = obtenerStock(producto.getId(), 1L);
        int stock2 = obtenerStock(producto.getId(), 2L);
        int stock3 = obtenerStock(producto.getId(), 3L);
        ProductoResponse dto = ProductoResponse.from(producto, stock1, stock2, stock3);
        aplicarBloqueoTipoIgv(dto, producto.getId(), esAdministrador(obtenerUsuarioActual()));
        return dto;
    }

    @Override
    @Transactional
    public ProductoResponse crear(ProductoRequest request) {
        Categoria categoria = categoriaRepository.findById(request.getCategoriaId())
                .orElseThrow(() -> new IllegalArgumentException("Categoría no encontrada"));

        productoRepository.findByCodigoInventarioIgnoreCase(request.getCodigoInventario())
                .ifPresent(p -> { throw new IllegalArgumentException("Código inventario ya existe"); });

        Producto p = new Producto();
        Modelo modelo = obtenerModeloValido(request.getModeloId());
        asignarValoresProducto(p, request, categoria, modelo, true);
        Producto saved = productoRepository.save(p);

        actualizarStockInicial(saved.getId(), request.getStockAlmacen1(), 1L);
        actualizarStockInicial(saved.getId(), request.getStockAlmacen2(), 2L);
        actualizarStockInicial(saved.getId(), request.getStockAlmacen3(), 3L);

        ProductoResponse resp = ProductoResponse.from(saved, request.getStockAlmacen1(), request.getStockAlmacen2(), request.getStockAlmacen3());
        aplicarBloqueoTipoIgv(resp, saved.getId(), esAdministrador(obtenerUsuarioActual()));
        return resp;
    }

    @Override
    @Transactional
    public ProductoResponse actualizar(Long id, ProductoRequest request) {
        Producto p = productoRepository.findById(id)
                .orElseThrow(() -> new IllegalArgumentException("Producto no encontrado"));
        Categoria categoria = categoriaRepository.findById(request.getCategoriaId())
                .orElseThrow(() -> new IllegalArgumentException("Categoría no encontrada"));

        productoRepository.findByCodigoInventarioIgnoreCase(request.getCodigoInventario())
                .filter(other -> !other.getId().equals(id))
                .ifPresent(other -> { throw new IllegalArgumentException("Código inventario ya existe"); });

        Modelo modelo = obtenerModeloValido(request.getModeloId());
        asignarValoresProducto(p, request, categoria, modelo, false);
        Producto saved = productoRepository.save(p);

        actualizarStockInicial(saved.getId(), request.getStockAlmacen1(), 1L);
        actualizarStockInicial(saved.getId(), request.getStockAlmacen2(), 2L);
        actualizarStockInicial(saved.getId(), request.getStockAlmacen3(), 3L);

        int stock1 = obtenerStock(saved.getId(), 1L);
        int stock2 = obtenerStock(saved.getId(), 2L);
        int stock3 = obtenerStock(saved.getId(), 3L);
        ProductoResponse resp = ProductoResponse.from(saved, stock1, stock2, stock3);
        aplicarBloqueoTipoIgv(resp, saved.getId(), esAdministrador(obtenerUsuarioActual()));
        return resp;
    }

    @Override
    @Transactional
    public ProductoResponse toggleEstado(Long id) {
        Producto p = productoRepository.findById(id)
                .orElseThrow(() -> new IllegalArgumentException("Producto no encontrado"));
        boolean activar = EstadoRegistro.INACTIVO.equals(p.getEstado());
        p.setEstado(activar ? EstadoRegistro.ACTIVO : EstadoRegistro.INACTIVO);
        p.setFechaBaja(activar ? null : java.time.LocalDateTime.now());
        Producto saved = productoRepository.save(p);
        int stock1 = obtenerStock(saved.getId(), 1L);
        int stock2 = obtenerStock(saved.getId(), 2L);
        int stock3 = obtenerStock(saved.getId(), 3L);
        ProductoResponse resp = ProductoResponse.from(saved, stock1, stock2, stock3);
        aplicarBloqueoTipoIgv(resp, saved.getId(), esAdministrador(obtenerUsuarioActual()));
        return resp;
    }

    private void asignarValoresProducto(Producto p, ProductoRequest request, Categoria categoria, Modelo modelo,
            boolean esNuevo) {
        p.setCodigoInventario(request.getCodigoInventario());
        p.setNombre(request.getNombre());
        p.setDetalle(request.getDetalle());
        p.setCategoria(categoria);
        p.setModelo(modelo);
        p.setPrecioUnitario(BigDecimal.valueOf(request.getPrecioUnitario()));
        p.setPrecioCompra(BigDecimal.valueOf(request.getPrecioCompra()));
        p.setPrecioMayor(BigDecimal.valueOf(request.getPrecioMayor()));
        p.setPrecioPreferencial(BigDecimal.valueOf(request.getPrecioPreferencial()));
        p.setPrecioOferta(request.getPrecioOferta() != null ? BigDecimal.valueOf(request.getPrecioOferta()) : null);
        p.setEstado(EstadoRegistro.ACTIVO);
        p.setFoto(normalizeFotoKey(request.getFoto()));
        TipoIgv tipoIgv = esNuevo
                ? TipoIgv.GRAVADO
                : (p.getTipoIgv() != null ? p.getTipoIgv() : TipoIgv.GRAVADO);
        p.setTipoIgv(tipoIgv);
        p.setAfectoIgv(tipoIgv == TipoIgv.GRAVADO);
        Usuario usuario = obtenerUsuarioActual();
        if (usuario != null && usuario.getId() != null) {
            Usuario ref = new Usuario();
            ref.setId(usuario.getId());
            p.setUsuario(ref);
        } else if (p.getUsuario() == null) {
            throw new IllegalStateException("No se pudo resolver el usuario autenticado para registrar el producto");
        }
    }

    private boolean esAdministrador(Usuario usuario) {
        if (usuario == null || usuario.getRol() == null || usuario.getRol().getNombre() == null) {
            return false;
        }
        return "ADMINISTRADOR".equalsIgnoreCase(usuario.getRol().getNombre());
    }

    private boolean productoUsadoEnVentasONotas(Long productoId) {
        return comprobanteVentaDetalleRepository.existsByProductoId(productoId)
                || notaPedidoDetalleRepository.existsByProductoId(productoId);
    }

    private void aplicarBloqueoTipoIgv(ProductoResponse resp, Long productoId, boolean esAdmin) {
        boolean usado = productoId != null && productoUsadoEnVentasONotas(productoId);
        boolean bloqueo = usado || !esAdmin;
        resp.setBloqueoTipoIgv(bloqueo);
        if (usado) {
            resp.setMotivoBloqueoTipoIgv(MotivoBloqueoTipoIgv.USO);
            resp.setPuedeEditarIgv(false);
            return;
        }
        resp.setMotivoBloqueoTipoIgv(!esAdmin ? MotivoBloqueoTipoIgv.ROL : null);
        resp.setPuedeEditarIgv(esAdmin);
    }

    @Override
    @Transactional
    public ProductoFotoResponse actualizarFoto(Long id, MultipartFile file) {
        if (file == null || file.isEmpty()) {
            throw new IllegalArgumentException("No se envió archivo");
        }
        String contentType = file.getContentType() != null ? file.getContentType().toLowerCase(Locale.ROOT) : "";
        String traceId = UUID.randomUUID().toString();
        Usuario usuario = obtenerUsuarioActual();
        Long userId = usuario != null ? usuario.getId() : null;
        log.info("[PROD_FOTO_SUBIR] traceId={} productoId={} userId={} size={} mime={}",
                traceId, id, userId, file.getSize(), contentType);
        if (file.getSize() > maxFotoBytes) {
            throw new IllegalArgumentException("El archivo supera el límite de 5MB");
        }
        if (!parseMimeTypes(allowedMimeTypes).contains(contentType)) {
            throw new IllegalArgumentException("Solo se permiten imagenes jpg/jpeg/png/webp");
        }
        String filename = StringUtils.cleanPath(file.getOriginalFilename() != null ? file.getOriginalFilename() : "");
        if (!filename.isBlank()) {
            String ext = StringUtils.getFilenameExtension(filename);
            if (ext == null || !ALLOWED_EXT.contains(ext.toLowerCase(Locale.ROOT))) {
                throw new IllegalArgumentException("Formato de archivo no permitido");
            }
        }

        Producto p = productoRepository.findById(id)
                .orElseThrow(() -> new IllegalArgumentException("Producto no encontrado"));
        String folder = buildProductoFolder(id);
        String url = storageService.upload(file, folder);
        String key = normalizeFotoKey(url);
        p.setFoto(key);
        productoRepository.save(p);
        String presigned = key != null ? storageService.presignGetUrl(key, FOTO_PRESIGN_MINUTES) : null;
        log.info("[PROD_FOTO_SUBIR] traceId={} productoId={} key={}", traceId, id, key);
        return new ProductoFotoResponse(presigned, key, key != null);
    }

    @Override
    @Transactional
    public ProductoFotoResponse obtenerFoto(Long id) {
        Producto p = productoRepository.findById(id)
                .orElseThrow(() -> new IllegalArgumentException("Producto no encontrado"));
        String raw = p.getFoto();
        String key = normalizeFotoKey(raw);
        if (!StringUtils.hasText(key)) {
            return new ProductoFotoResponse(null, null, false);
        }
        if (raw == null || !raw.equals(key)) {
            p.setFoto(key);
            productoRepository.save(p);
        }
        String presigned = storageService.presignGetUrl(key, FOTO_PRESIGN_MINUTES);
        log.info("[PROD_FOTO_PRESIGN] productoId={} key={}", id, key);
        return new ProductoFotoResponse(presigned, key, true);
    }

    @Override
    @Transactional(readOnly = true)
    public List<ProductoStockAlmacenResponse> obtenerStockPorAlmacen(Long productoId) {
        if (productoId == null || !productoRepository.existsById(productoId)) {
            throw new IllegalArgumentException("Producto no encontrado");
        }
        List<Almacen> almacenes = almacenRepository.findByEstadoIgnoreCase("ACTIVO");
        if (almacenes == null || almacenes.isEmpty()) {
            return Collections.emptyList();
        }
        List<StockAlmacen> stocks = stockAlmacenRepository.findByProductoId(productoId);
        Map<Long, Integer> stockMap = new HashMap<>();
        for (StockAlmacen stock : stocks) {
            if (stock.getAlmacen() == null || stock.getAlmacen().getId() == null) {
                continue;
            }
            Integer valor = stock.getStock() != null ? stock.getStock() : 0;
            stockMap.put(stock.getAlmacen().getId(), valor);
        }
        almacenes.sort(Comparator.comparing(Almacen::getNumero, Comparator.nullsLast(Integer::compareTo)));
        return almacenes.stream()
                .map(almacen -> {
                    String nombre = almacen.getNombre();
                    if (nombre == null && almacen.getNumero() != null) {
                        nombre = "Almacén " + almacen.getNumero();
                    }
                    return new ProductoStockAlmacenResponse(
                            almacen.getId(),
                            nombre,
                            stockMap.getOrDefault(almacen.getId(), 0),
                            almacen.getEstado()
                    );
                })
                .collect(Collectors.toList());
    }

    private Modelo obtenerModeloValido(Long modeloId) {
        if (modeloId == null) return null;
        Modelo modelo = modeloRepository.findById(modeloId)
                .orElseThrow(() -> new IllegalArgumentException("Modelo no encontrado"));
        if (!modelo.isActivo()) {
            throw new IllegalArgumentException("El modelo está inactivo");
        }
        Marca marca = modelo.getMarca();
        if (marca == null || !marca.isActivo()) {
            throw new IllegalArgumentException("La marca asociada al modelo está inactiva");
        }
        return modelo;
    }

    private int obtenerStock(Long productoId, Long almacenId) {
        return stockAlmacenRepository.findByProductoIdAndAlmacenId(productoId, almacenId)
                .map(StockAlmacen::getStock)
                .orElse(0);
    }

    private Map<Long, Map<Long, Integer>> obtenerStocksPorProducto(List<Long> productoIds) {
        if (productoIds == null || productoIds.isEmpty()) {
            return Collections.emptyMap();
        }
        List<StockAlmacen> stocks = stockAlmacenRepository.findByProductoIdInAndAlmacenIdIn(
                productoIds,
                ALMACENES_DEFECTO
        );
        Map<Long, Map<Long, Integer>> resultado = new HashMap<>();
        for (StockAlmacen stock : stocks) {
            if (stock.getProducto() == null || stock.getAlmacen() == null) {
                continue;
            }
            Long productoId = stock.getProducto().getId();
            Long almacenId = stock.getAlmacen().getId();
            if (productoId == null || almacenId == null) {
                continue;
            }
            resultado.computeIfAbsent(productoId, key -> new HashMap<>())
                    .put(almacenId, stock.getStock());
        }
        return resultado;
    }

    private Specification<Producto> buildSpecification(String texto,
                                                       Long categoriaId,
                                                       Long marcaId,
                                                       Long modeloId,
                                                       EstadoRegistro estado,
                                                       LocalDate fechaInicio,
                                                       LocalDate fechaFin,
                                                       String stockOperador,
                                                       Integer stockValor) {
        Specification<Producto> spec = Specification.where(null);

        if (texto != null && !texto.isBlank()) {
            String query = texto.trim().toLowerCase(Locale.ROOT);
            spec = spec.and((root, cq, cb) -> cb.or(
                    cb.like(cb.lower(root.get("nombre")), "%" + query + "%"),
                    cb.like(cb.lower(root.get("codigoInventario")), "%" + query + "%")
            ));
        }
        if (categoriaId != null && categoriaId > 0) {
            spec = spec.and((root, cq, cb) -> cb.equal(root.get("categoria").get("id"), categoriaId));
        }
        if (modeloId != null && modeloId > 0) {
            spec = spec.and((root, cq, cb) -> cb.equal(root.get("modelo").get("id"), modeloId));
        }
        if (marcaId != null && marcaId > 0) {
            spec = spec.and((root, cq, cb) -> {
                Join<Object, Object> modeloJoin = root.join("modelo", JoinType.LEFT);
                Join<Object, Object> marcaJoin = modeloJoin.join("marca", JoinType.LEFT);
                return cb.equal(marcaJoin.get("id"), marcaId);
            });
        }
        if (estado != null) {
            spec = spec.and((root, cq, cb) -> cb.equal(root.get("estado"), estado));
        }
        if (fechaInicio != null) {
            LocalDateTime desde = fechaInicio.atStartOfDay();
            spec = spec.and((root, cq, cb) -> cb.greaterThanOrEqualTo(root.get("fechaCreacion"), desde));
        }
        if (fechaFin != null) {
            LocalDateTime hasta = fechaFin.plusDays(1).atStartOfDay();
            spec = spec.and((root, cq, cb) -> cb.lessThan(root.get("fechaCreacion"), hasta));
        }
        if (stockOperador != null && !stockOperador.isBlank() && stockValor != null && stockValor >= 0) {
            String oper = stockOperador.trim().toLowerCase(Locale.ROOT);
            spec = spec.and((root, cq, cb) -> {
                Subquery<Long> subquery = cq.subquery(Long.class);
                Root<StockAlmacen> stockRoot = subquery.from(StockAlmacen.class);
                subquery.select(cb.coalesce(cb.sum(stockRoot.get("stock")), 0L));
                subquery.where(
                        cb.equal(stockRoot.get("producto").get("id"), root.get("id")),
                        stockRoot.get("almacen").get("id").in(ALMACENES_DEFECTO)
                );
                if ("menor".equals(oper)) {
                    return cb.lt(subquery, stockValor.longValue());
                }
                if ("mayor".equals(oper)) {
                    return cb.gt(subquery, stockValor.longValue());
                }
                return cb.conjunction();
            });
        }
        return spec;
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

    private void actualizarStockInicial(Long productoId, Integer valor, Long almacenId) {
        if (valor == null) return;
        if (!almacenRepository.existsById(almacenId)) return;
        StockAlmacen stock = stockAlmacenRepository.findByProductoIdAndAlmacenId(productoId, almacenId)
                .orElseGet(() -> {
                    StockAlmacen s = new StockAlmacen();
                    Producto ref = new Producto();
                    ref.setId(productoId);
                    s.setProducto(ref);
                    s.setAlmacen(almacenRepository.findById(almacenId).orElseThrow(() -> new IllegalArgumentException("Almacén no encontrado")));
                    return s;
                });
        stock.setStock(valor);
        stockAlmacenRepository.save(stock);
    }

    private Set<String> parseMimeTypes(String raw) {
        if (raw == null || raw.isBlank()) {
            return Set.of();
        }
        return List.of(raw.split(",")).stream()
                .map(value -> value.trim().toLowerCase(Locale.ROOT))
                .filter(StringUtils::hasText)
                .collect(java.util.stream.Collectors.toSet());
    }

    private String buildProductoFolder(Long productoId) {
        String prefix = fotoPrefix != null ? fotoPrefix.trim() : "";
        if (!StringUtils.hasText(prefix)) {
            prefix = "productos/imagenes";
        }
        if (productoId == null) {
            return prefix;
        }
        return prefix.endsWith("/") ? prefix + productoId : prefix + "/" + productoId;
    }

    private String normalizeFotoKey(String value) {
        if (!StringUtils.hasText(value)) {
            return null;
        }
        String trimmed = value.trim();
        if (trimmed.startsWith("http://") || trimmed.startsWith("https://") || trimmed.startsWith("s3://")) {
            return extractKeyFromUrl(trimmed);
        }
        if (trimmed.startsWith("/")) {
            return trimmed.substring(1);
        }
        return trimmed;
    }

    private String extractKeyFromUrl(String url) {
        try {
            URI uri = URI.create(url);
            String path = uri.getPath();
            if (!StringUtils.hasText(path)) {
                return url;
            }
            String decoded = URLDecoder.decode(path, StandardCharsets.UTF_8);
            String key = decoded.startsWith("/") ? decoded.substring(1) : decoded;
            if (StringUtils.hasText(s3Bucket)) {
                String bucketPrefix = s3Bucket.trim() + "/";
                if (key.startsWith(bucketPrefix)) {
                    key = key.substring(bucketPrefix.length());
                }
            }
            return key;
        } catch (Exception ex) {
            return url;
        }
    }
}
