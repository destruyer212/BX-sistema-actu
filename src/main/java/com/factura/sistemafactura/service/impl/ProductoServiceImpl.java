package com.factura.sistemafactura.service.impl;

import com.factura.sistemafactura.dto.almacen.productos.MotivoBloqueoTipoIgv;
import com.factura.sistemafactura.dto.almacen.productos.ProductoRequest;
import com.factura.sistemafactura.dto.almacen.productos.ProductoResponse;
import com.factura.sistemafactura.dto.almacen.productos.ProductoFotoResponse;
import com.factura.sistemafactura.entity.catalogos.Categoria;
import com.factura.sistemafactura.config.security.CustomUserDetails;
import com.factura.sistemafactura.entity.enums.EstadoRegistro;
import com.factura.sistemafactura.entity.catalogos.Marca;
import com.factura.sistemafactura.entity.catalogos.Modelo;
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
import com.factura.sistemafactura.service.almacen.CloudinaryService;
import com.factura.sistemafactura.service.almacen.ProductoService;
import org.slf4j.Logger;
import org.slf4j.LoggerFactory;
import org.springframework.data.domain.Page;
import org.springframework.data.domain.PageRequest;
import org.springframework.data.domain.Pageable;
import org.springframework.data.domain.Sort;
import org.springframework.security.core.Authentication;
import org.springframework.security.core.context.SecurityContextHolder;
import org.springframework.stereotype.Service;
import org.springframework.transaction.annotation.Transactional;
import org.springframework.util.StringUtils;
import org.springframework.web.multipart.MultipartFile;

import java.math.BigDecimal;
import java.util.Locale;
import java.util.Set;
import java.util.UUID;

@Service
public class ProductoServiceImpl implements ProductoService {

    private static final Logger log = LoggerFactory.getLogger(ProductoServiceImpl.class);
    private static final long MAX_FOTO_BYTES = 5 * 1024 * 1024;
    private static final Set<String> ALLOWED_MIME = Set.of(
            "image/jpeg",
            "image/jpg",
            "image/png",
            "image/webp"
    );
    private static final Set<String> ALLOWED_EXT = Set.of("jpg", "jpeg", "png", "webp");
    private static final String FOTO_FOLDER = "productos/imagenes";

    private final ProductoRepository productoRepository;
    private final CategoriaRepository categoriaRepository;
    private final StockAlmacenRepository stockAlmacenRepository;
    private final AlmacenRepository almacenRepository;
    private final UsuarioRepository usuarioRepository;
    private final ModeloRepository modeloRepository;
    private final ComprobanteVentaDetalleRepository comprobanteVentaDetalleRepository;
    private final NotaPedidoDetalleRepository notaPedidoDetalleRepository;
    private final CloudinaryService cloudinaryService;

    public ProductoServiceImpl(ProductoRepository productoRepository,
                               CategoriaRepository categoriaRepository,
                               StockAlmacenRepository stockAlmacenRepository,
                               AlmacenRepository almacenRepository,
                               UsuarioRepository usuarioRepository,
                               ModeloRepository modeloRepository,
                               ComprobanteVentaDetalleRepository comprobanteVentaDetalleRepository,
                               NotaPedidoDetalleRepository notaPedidoDetalleRepository,
                               CloudinaryService cloudinaryService) {
        this.productoRepository = productoRepository;
        this.categoriaRepository = categoriaRepository;
        this.stockAlmacenRepository = stockAlmacenRepository;
        this.almacenRepository = almacenRepository;
        this.usuarioRepository = usuarioRepository;
        this.modeloRepository = modeloRepository;
        this.comprobanteVentaDetalleRepository = comprobanteVentaDetalleRepository;
        this.notaPedidoDetalleRepository = notaPedidoDetalleRepository;
        this.cloudinaryService = cloudinaryService;
    }

    @Override
    @Transactional(readOnly = true)
    public Page<ProductoResponse> listar(Pageable pageable) {
        Usuario usuario = obtenerUsuarioActual();
        boolean esAdmin = esAdministrador(usuario);
        Pageable orden = PageRequest.of(
                pageable.getPageNumber(),
                pageable.getPageSize(),
                Sort.by(Sort.Direction.DESC, "fechaCreacion")
                        .and(Sort.by(Sort.Direction.DESC, "id"))
        );
        return productoRepository.findAll(orden)
                .map(p -> {
                    int stock1 = obtenerStock(p.getId(), 1L);
                    int stock2 = obtenerStock(p.getId(), 2L);
                    int stock3 = obtenerStock(p.getId(), 3L);
                    ProductoResponse dto = ProductoResponse.from(p, stock1, stock2, stock3);
                    aplicarBloqueoTipoIgv(dto, p.getId(), esAdmin);
                    return dto;
                });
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
        p.setFoto(request.getFoto());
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
        if (file.getSize() > MAX_FOTO_BYTES) {
            throw new IllegalArgumentException("El archivo supera el límite de 5MB");
        }
        if (!ALLOWED_MIME.contains(contentType)) {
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
        String url = cloudinaryService.upload(file, FOTO_FOLDER);
        p.setFoto(url);
        productoRepository.save(p);
        return new ProductoFotoResponse(url, true);
    }

    @Override
    @Transactional(readOnly = true)
    public String obtenerFotoUrl(Long id) {
        Producto p = productoRepository.findById(id)
                .orElseThrow(() -> new IllegalArgumentException("Producto no encontrado"));
        return p.getFoto();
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
}
