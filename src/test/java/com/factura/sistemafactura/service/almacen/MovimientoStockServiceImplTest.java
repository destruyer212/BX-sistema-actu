package com.factura.sistemafactura.service.almacen;

import com.factura.sistemafactura.config.security.CustomUserDetails;
import com.factura.sistemafactura.dto.almacen.stock.MovimientoRequest;
import com.factura.sistemafactura.entity.almacen.Almacen;
import com.factura.sistemafactura.entity.almacen.MovimientoCompra;
import com.factura.sistemafactura.entity.almacen.MovimientoCompraPrecio;
import com.factura.sistemafactura.entity.almacen.MovimientoStock;
import com.factura.sistemafactura.entity.almacen.OperacionCompra;
import com.factura.sistemafactura.entity.almacen.Producto;
import com.factura.sistemafactura.entity.catalogos.TipoMovimiento;
import com.factura.sistemafactura.entity.personas.Proveedor;
import com.factura.sistemafactura.entity.seguridad.Rol;
import com.factura.sistemafactura.entity.personas.Usuario;
import com.factura.sistemafactura.repository.almacen.AlmacenRepository;
import com.factura.sistemafactura.repository.almacen.MovimientoCompraComprobanteRepository;
import com.factura.sistemafactura.repository.almacen.MovimientoCompraPrecioRepository;
import com.factura.sistemafactura.repository.almacen.MovimientoCompraRepository;
import com.factura.sistemafactura.repository.almacen.MovimientoStockRepository;
import com.factura.sistemafactura.repository.almacen.OperacionCompraRepository;
import com.factura.sistemafactura.repository.almacen.ProductoRepository;
import com.factura.sistemafactura.repository.almacen.StockAlmacenRepository;
import com.factura.sistemafactura.repository.catalogos.TipoMovimientoRepository;
import com.factura.sistemafactura.repository.personas.ProveedorRepository;
import com.factura.sistemafactura.repository.personas.UsuarioRepository;
import com.factura.sistemafactura.service.impl.MovimientoStockServiceImpl;
import com.factura.sistemafactura.service.almacen.StockEventPublisher;
import org.junit.jupiter.api.AfterEach;
import org.junit.jupiter.api.BeforeEach;
import org.junit.jupiter.api.Test;
import org.mockito.ArgumentCaptor;
import org.springframework.core.env.Environment;
import org.springframework.security.authentication.UsernamePasswordAuthenticationToken;
import org.springframework.security.core.context.SecurityContextHolder;

import java.math.BigDecimal;
import java.util.Optional;

import static org.junit.jupiter.api.Assertions.assertEquals;
import static org.mockito.ArgumentMatchers.any;
import static org.mockito.Mockito.mock;
import static org.mockito.Mockito.verify;
import static org.mockito.Mockito.when;

class MovimientoStockServiceImplTest {

    private MovimientoStockRepository movimientoStockRepository;
    private ProductoRepository productoRepository;
    private AlmacenRepository almacenRepository;
    private TipoMovimientoRepository tipoMovimientoRepository;
    private StockAlmacenRepository stockAlmacenRepository;
    private UsuarioRepository usuarioRepository;
    private ProveedorRepository proveedorRepository;
    private MovimientoCompraRepository movimientoCompraRepository;
    private MovimientoCompraPrecioRepository movimientoCompraPrecioRepository;
    private MovimientoCompraComprobanteRepository movimientoCompraComprobanteRepository;
    private OperacionCompraRepository operacionCompraRepository;
    private StockEventPublisher stockEventPublisher;
    private Environment environment;
    private MovimientoStockServiceImpl service;

    @BeforeEach
    void setUp() {
        movimientoStockRepository = mock(MovimientoStockRepository.class);
        productoRepository = mock(ProductoRepository.class);
        almacenRepository = mock(AlmacenRepository.class);
        tipoMovimientoRepository = mock(TipoMovimientoRepository.class);
        stockAlmacenRepository = mock(StockAlmacenRepository.class);
        usuarioRepository = mock(UsuarioRepository.class);
        proveedorRepository = mock(ProveedorRepository.class);
        movimientoCompraRepository = mock(MovimientoCompraRepository.class);
        movimientoCompraPrecioRepository = mock(MovimientoCompraPrecioRepository.class);
        movimientoCompraComprobanteRepository = mock(MovimientoCompraComprobanteRepository.class);
        operacionCompraRepository = mock(OperacionCompraRepository.class);
        stockEventPublisher = mock(StockEventPublisher.class);
        environment = mock(Environment.class);

        service = new MovimientoStockServiceImpl(
                movimientoStockRepository,
                productoRepository,
                almacenRepository,
                tipoMovimientoRepository,
                stockAlmacenRepository,
                usuarioRepository,
                proveedorRepository,
                movimientoCompraRepository,
                movimientoCompraPrecioRepository,
                movimientoCompraComprobanteRepository,
                operacionCompraRepository,
                stockEventPublisher,
                environment
        );

        Usuario usuario = new Usuario();
        usuario.setId(1L);
        Rol rol = new Rol();
        rol.setNombre("VENDEDOR");
        usuario.setRol(rol);
        when(usuarioRepository.findById(1L)).thenReturn(Optional.of(usuario));
        when(environment.getActiveProfiles()).thenReturn(new String[0]);
        when(operacionCompraRepository.save(any(OperacionCompra.class)))
                .thenAnswer(invocation -> invocation.getArgument(0));

        CustomUserDetails principal = new CustomUserDetails(usuario);
        SecurityContextHolder.getContext().setAuthentication(
                new UsernamePasswordAuthenticationToken(principal, null));
    }

    @AfterEach
    void tearDown() {
        SecurityContextHolder.clearContext();
    }

    @Test
    void registrarMovimiento_compraActualizaPrecioCompraYRegistraHistorial() {
        Producto producto = new Producto();
        producto.setId(10L);
        producto.setPrecioCompra(new BigDecimal("20.00"));

        Almacen almacen = new Almacen();
        almacen.setId(5L);

        TipoMovimiento tipoMovimiento = new TipoMovimiento();
        tipoMovimiento.setId(1L);
        tipoMovimiento.setNombre("COMPRA");

        Proveedor proveedor = new Proveedor();
        proveedor.setId(7L);

        when(productoRepository.findById(10L)).thenReturn(Optional.of(producto));
        when(almacenRepository.findById(5L)).thenReturn(Optional.of(almacen));
        when(tipoMovimientoRepository.findById(1L)).thenReturn(Optional.of(tipoMovimiento));
        when(proveedorRepository.findById(7L)).thenReturn(Optional.of(proveedor));
        when(movimientoStockRepository.save(any(MovimientoStock.class))).thenAnswer(invocation -> {
            MovimientoStock mov = invocation.getArgument(0);
            mov.setId(99L);
            return mov;
        });
        when(movimientoCompraRepository.save(any(MovimientoCompra.class)))
                .thenAnswer(invocation -> invocation.getArgument(0));
        when(movimientoCompraPrecioRepository.save(any(MovimientoCompraPrecio.class)))
                .thenAnswer(invocation -> invocation.getArgument(0));

        MovimientoRequest request = new MovimientoRequest();
        request.setProductoId(10L);
        request.setAlmacenId(5L);
        request.setTipoMovimientoId(1L);
        request.setCantidad(3);
        request.setMotivo("Ingreso");
        request.setDetalle("Ingreso de compra");
        request.setProveedorId(7L);
        request.setCostoUnitario(new BigDecimal("30.00"));

        service.registrarMovimiento(request);

        ArgumentCaptor<Producto> productoCaptor = ArgumentCaptor.forClass(Producto.class);
        verify(productoRepository).save(productoCaptor.capture());
        assertEquals(0, productoCaptor.getValue().getPrecioCompra().compareTo(new BigDecimal("30.00")));

        ArgumentCaptor<MovimientoCompraPrecio> precioCaptor = ArgumentCaptor.forClass(MovimientoCompraPrecio.class);
        verify(movimientoCompraPrecioRepository).save(precioCaptor.capture());
        assertEquals(0, precioCaptor.getValue().getPrecio().compareTo(new BigDecimal("30.00")));
    }
}
