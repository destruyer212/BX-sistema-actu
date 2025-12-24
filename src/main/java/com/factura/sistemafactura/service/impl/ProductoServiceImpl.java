package com.factura.sistemafactura.service.impl;

import com.factura.sistemafactura.dto.almacen.productos.MotivoBloqueoTipoIgv;
import com.factura.sistemafactura.dto.almacen.productos.ProductoRequest;
import com.factura.sistemafactura.dto.almacen.productos.ProductoResponse;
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
import com.factura.sistemafactura.service.almacen.ProductoService;
import org.springframework.data.domain.Page;
import org.springframework.data.domain.PageRequest;
import org.springframework.data.domain.Pageable;
import org.springframework.data.domain.Sort;
import org.springframework.security.core.Authentication;
import org.springframework.security.core.context.SecurityContextHolder;
import org.springframework.stereotype.Service;
import org.springframework.transaction.annotation.Transactional;
import org.springframework.http.HttpStatus;
import org.springframework.web.server.ResponseStatusException;

import java.math.BigDecimal;

@Service
public class ProductoServiceImpl implements ProductoService {

    private final ProductoRepository productoRepository;
    private final CategoriaRepository categoriaRepository;
    private final StockAlmacenRepository stockAlmacenRepository;
    private final AlmacenRepository almacenRepository;
    private final UsuarioRepository usuarioRepository;
    private final ModeloRepository modeloRepository;
    private final ComprobanteVentaDetalleRepository comprobanteVentaDetalleRepository;
    private final NotaPedidoDetalleRepository notaPedidoDetalleRepository;

    public ProductoServiceImpl(ProductoRepository productoRepository,
                               CategoriaRepository categoriaRepository,
                               StockAlmacenRepository stockAlmacenRepository,
                               AlmacenRepository almacenRepository,
                               UsuarioRepository usuarioRepository,
                               ModeloRepository modeloRepository,
                               ComprobanteVentaDetalleRepository comprobanteVentaDetalleRepository,
                               NotaPedidoDetalleRepository notaPedidoDetalleRepository) {
        this.productoRepository = productoRepository;
        this.categoriaRepository = categoriaRepository;
        this.stockAlmacenRepository = stockAlmacenRepository;
        this.almacenRepository = almacenRepository;
        this.usuarioRepository = usuarioRepository;
        this.modeloRepository = modeloRepository;
        this.comprobanteVentaDetalleRepository = comprobanteVentaDetalleRepository;
        this.notaPedidoDetalleRepository = notaPedidoDetalleRepository;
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
        asignarValoresProducto(p, request, categoria, modelo);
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

        TipoIgv tipoIgvSolicitado = request.getTipoIgv() != null ? request.getTipoIgv()
                : (p.getTipoIgv() != null ? p.getTipoIgv() : TipoIgv.GRAVADO);
        boolean afectoSolicitado = tipoIgvSolicitado == TipoIgv.GRAVADO;
        boolean cambioIgv = (p.getTipoIgv() != tipoIgvSolicitado)
                || (p.getAfectoIgv() != null && p.getAfectoIgv() != afectoSolicitado);
        if (cambioIgv) {
            Usuario usuario = obtenerUsuarioActual();
            if (!esAdministrador(usuario)) {
                throw new ResponseStatusException(HttpStatus.FORBIDDEN, "No autorizado a cambiar Tipo IGV");
            }
            if (productoUsadoEnVentasONotas(id)) {
                throw new ResponseStatusException(HttpStatus.CONFLICT,
                        "No se puede cambiar Tipo IGV: el producto ya fue usado en ventas o notas");
            }
        }

        Modelo modelo = obtenerModeloValido(request.getModeloId());
        asignarValoresProducto(p, request, categoria, modelo);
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

    private void asignarValoresProducto(Producto p, ProductoRequest request, Categoria categoria, Modelo modelo) {
        validarPreciosProducto(request);
        TipoIgv tipoIgv = request.getTipoIgv() != null
                ? request.getTipoIgv()
                : (p.getTipoIgv() != null ? p.getTipoIgv() : TipoIgv.GRAVADO);
        boolean afecto = tipoIgv == TipoIgv.GRAVADO;
        p.setCodigoInventario(request.getCodigoInventario());
        p.setNombre(request.getNombre());
        p.setDetalle(request.getDetalle());
        p.setCategoria(categoria);
        p.setModelo(modelo);
        p.setPrecioUnitario(BigDecimal.valueOf(request.getPrecioUnitario()));
        p.setPrecioCompra(BigDecimal.valueOf(request.getPrecioCompra() != null ? request.getPrecioCompra() : 0));
        p.setPrecioMayor(BigDecimal.valueOf(request.getPrecioMayor() != null ? request.getPrecioMayor() : 0));
        p.setPrecioPreferencial(BigDecimal.valueOf(request.getPrecioPreferencial() != null ? request.getPrecioPreferencial() : 0));
        p.setPrecioOferta(BigDecimal.valueOf(request.getPrecioOferta() != null ? request.getPrecioOferta() : 0));
        p.setEstado(EstadoRegistro.ACTIVO);
        p.setFoto(request.getFoto());
        p.setTipoIgv(tipoIgv);
        p.setAfectoIgv(afecto);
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

    private void validarPreciosProducto(ProductoRequest request) {
        BigDecimal compra = toPositive(request.getPrecioCompra(), "precioCompra");
        BigDecimal oferta = toPositive(request.getPrecioOferta(), "precioOferta");
        BigDecimal preferencial = toPositive(request.getPrecioPreferencial(), "precioPreferencial");
        BigDecimal mayor = toPositive(request.getPrecioMayor(), "precioMayor");
        BigDecimal unitario = toPositive(request.getPrecioUnitario(), "precioUnitario");

        if (compra.compareTo(oferta) >= 0) {
            throw new IllegalArgumentException("Orden requerido: Compra < Oferta < Preferencial < Mayor < Unitario. Campo inválido: precioOferta debe ser mayor que precioCompra");
        }
        if (oferta.compareTo(preferencial) >= 0) {
            throw new IllegalArgumentException("Orden requerido: Compra < Oferta < Preferencial < Mayor < Unitario. Campo inválido: precioPreferencial debe ser mayor que precioOferta");
        }
        if (preferencial.compareTo(mayor) >= 0) {
            throw new IllegalArgumentException("Orden requerido: Compra < Oferta < Preferencial < Mayor < Unitario. Campo inválido: precioMayor debe ser mayor que precioPreferencial");
        }
        if (mayor.compareTo(unitario) >= 0) {
            throw new IllegalArgumentException("Orden requerido: Compra < Oferta < Preferencial < Mayor < Unitario. Campo inválido: precioUnitario debe ser mayor que precioMayor");
        }
    }

    private BigDecimal toPositive(Double value, String fieldName) {
        if (value == null) {
            throw new IllegalArgumentException("Orden requerido: Compra < Oferta < Preferencial < Mayor < Unitario. Campo inválido: " + fieldName + " es obligatorio");
        }
        BigDecimal bd = BigDecimal.valueOf(value);
        if (bd.compareTo(BigDecimal.ZERO) <= 0) {
            throw new IllegalArgumentException("Orden requerido: Compra < Oferta < Preferencial < Mayor < Unitario. Campo inválido: " + fieldName + " debe ser mayor a 0");
        }
        return bd;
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
