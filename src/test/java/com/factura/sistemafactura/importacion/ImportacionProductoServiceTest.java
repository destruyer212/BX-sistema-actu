package com.factura.sistemafactura.importacion;

import com.factura.sistemafactura.config.security.CustomUserDetails;
import com.factura.sistemafactura.entity.almacen.Producto;
import com.factura.sistemafactura.entity.catalogos.Categoria;
import com.factura.sistemafactura.entity.personas.Usuario;
import com.factura.sistemafactura.importacion.dto.ImportacionErrorCodigo;
import com.factura.sistemafactura.importacion.dto.ImportacionProductosResponse;
import com.factura.sistemafactura.importacion.service.ImportacionProductoService;
import com.factura.sistemafactura.repository.almacen.ProductoRepository;
import com.factura.sistemafactura.repository.catalogos.CategoriaRepository;
import com.factura.sistemafactura.repository.personas.UsuarioRepository;
import org.junit.jupiter.api.AfterEach;
import org.junit.jupiter.api.BeforeEach;
import org.junit.jupiter.api.Test;
import org.springframework.mock.web.MockMultipartFile;
import org.springframework.security.authentication.UsernamePasswordAuthenticationToken;
import org.springframework.security.core.context.SecurityContextHolder;
import org.springframework.transaction.TransactionDefinition;
import org.springframework.transaction.TransactionStatus;
import org.springframework.transaction.support.SimpleTransactionStatus;

import java.nio.charset.StandardCharsets;
import java.util.List;

import static org.junit.jupiter.api.Assertions.assertEquals;
import static org.junit.jupiter.api.Assertions.assertTrue;
import static org.mockito.ArgumentMatchers.anyCollection;
import static org.mockito.ArgumentMatchers.anyList;
import static org.mockito.Mockito.doNothing;
import static org.mockito.Mockito.mock;
import static org.mockito.Mockito.when;

class ImportacionProductoServiceTest {

        private ProductoRepository productoRepository;
        private CategoriaRepository categoriaRepository;
        private UsuarioRepository usuarioRepository;
        private ImportacionProductoService service;

        @BeforeEach
        void setUp() {
                productoRepository = mock(ProductoRepository.class);
                categoriaRepository = mock(CategoriaRepository.class);
                usuarioRepository = mock(UsuarioRepository.class);
                service = new ImportacionProductoService(
                                productoRepository,
                                categoriaRepository,
                                usuarioRepository,
                                new NoopTransactionManager(),
                                5L * 1024 * 1024,
                                0L);

                Usuario usuario = new Usuario();
                usuario.setId(1L);
                CustomUserDetails principal = new CustomUserDetails(usuario);
                SecurityContextHolder.getContext().setAuthentication(
                                new UsernamePasswordAuthenticationToken(principal, null, List.of()));
        }

        @AfterEach
        void tearDown() {
                SecurityContextHolder.clearContext();
        }

        @Test
        void importar_insertaPrimeraOcurrenciaDuplicada() {
                String csv = String.join("\n",
                                "id;desccategoria;descripcion;codInventario;precioUnitario;precioCompra;precioMayor",
                                "1;CAT;Producto A;ABC123;10;5;8",
                                "2;CAT;Producto B;ABC123;11;6;9");
                MockMultipartFile file = new MockMultipartFile("file", "productos.csv", "text/csv",
                                csv.getBytes(StandardCharsets.UTF_8));

                Categoria categoria = new Categoria();
                categoria.setId(5L);
                categoria.setNombre("CAT");
                when(categoriaRepository.findByNombreTrimmedIn(anyCollection())).thenReturn(List.of(categoria));
                when(productoRepository.findCodigosInventarioExistentes(anyCollection())).thenReturn(List.of());

                ImportacionProductosResponse response = service.importar(file, false);

                assertEquals(2, response.getTotalFilas());
                assertEquals(1, response.getInsertados());
                assertEquals(1, response.getRechazados());
                assertEquals(1, response.getErrores().stream()
                                .filter(e -> ImportacionErrorCodigo.DUPLICADO_EN_ARCHIVO.name()
                                                .equals(e.getCodigoError()))
                                .count());
        }

        @Test
        void importar_rechazaCategoriaInexistente() {
                String csv = String.join("\n",
                                "id;desccategoria;descripcion;codInventario;precioUnitario;precioCompra;precioMayor",
                                "1;NO_EXISTE;Producto A;ABC123;10;5;8");
                MockMultipartFile file = new MockMultipartFile("file", "productos.csv", "text/csv",
                                csv.getBytes(StandardCharsets.UTF_8));

                when(categoriaRepository.findByNombreTrimmedIn(anyCollection())).thenReturn(List.of());
                when(productoRepository.findCodigosInventarioExistentes(anyCollection())).thenReturn(List.of());

                ImportacionProductosResponse response = service.importar(file, true);

                assertEquals(1, response.getTotalFilas());
                assertEquals(0, response.getInsertados());
                assertEquals(1, response.getRechazados());
                assertTrue(response.getErrores().stream()
                                .anyMatch(e -> ImportacionErrorCodigo.CATEGORIA_NO_EXISTE.name()
                                                .equals(e.getCodigoError())));
        }

        @Test
        void importar_insertaCorrecto() {
                String csv = String.join("\n",
                                "id;desccategoria;descripcion;codInventario;precioUnitario;precioCompra;precioMayor",
                                "1;CAT;Producto A;ABC123;10;5;8");
                MockMultipartFile file = new MockMultipartFile("file", "productos.csv", "text/csv",
                                csv.getBytes(StandardCharsets.UTF_8));

                Categoria categoria = new Categoria();
                categoria.setId(5L);
                categoria.setNombre("CAT");
                when(categoriaRepository.findByNombreTrimmedIn(anyCollection())).thenReturn(List.of(categoria));
                when(productoRepository.findCodigosInventarioExistentes(anyCollection())).thenReturn(List.of());
                when(productoRepository.saveAll(anyList())).thenAnswer(invocation -> {
                        List<Producto> productos = invocation.getArgument(0);
                        long id = 100L;
                        for (Producto producto : productos) {
                                producto.setId(id++);
                        }
                        return productos;
                });
                doNothing().when(productoRepository).flush();

                ImportacionProductosResponse response = service.importar(file, false);

                assertEquals(1, response.getTotalFilas());
                assertEquals(1, response.getInsertados());
                assertEquals(0, response.getRechazados());
                assertEquals(1, response.getItemsInsertados().size());
                assertEquals("ABC123", response.getItemsInsertados().get(0).getCodigoInventario());
                assertEquals(100L, response.getItemsInsertados().get(0).getProductoId());
        }

        @Test
        void importar_primeraFilaInvalida_segundaValida_terceraDuplicada() {
                String csv = String.join("\n",
                                "id;desccategoria;descripcion;codInventario;precioUnitario;precioCompra;precioMayor",
                                "1;NO_EXISTE;Producto A;ABC123;10;5;8",
                                "2;CAT;Producto B;ABC123;11;6;9",
                                "3;CAT;Producto C;ABC123;12;7;10");
                MockMultipartFile file = new MockMultipartFile("file", "productos.csv", "text/csv",
                                csv.getBytes(StandardCharsets.UTF_8));

                Categoria categoria = new Categoria();
                categoria.setId(5L);
                categoria.setNombre("CAT");
                when(categoriaRepository.findByNombreTrimmedIn(anyCollection())).thenReturn(List.of(categoria));
                when(productoRepository.findCodigosInventarioExistentes(anyCollection())).thenReturn(List.of());
                when(productoRepository.saveAll(anyList())).thenAnswer(invocation -> {
                        List<Producto> productos = invocation.getArgument(0);
                        long id = 200L;
                        for (Producto producto : productos) {
                                producto.setId(id++);
                        }
                        return productos;
                });
                doNothing().when(productoRepository).flush();

                ImportacionProductosResponse response = service.importar(file, false);

                assertEquals(3, response.getTotalFilas());
                assertEquals(1, response.getInsertados());
                assertEquals(2, response.getRechazados());
                assertTrue(response.getErrores().stream()
                                .anyMatch(e -> e.getFila() == 1
                                                && ImportacionErrorCodigo.CATEGORIA_NO_EXISTE.name()
                                                                .equals(e.getCodigoError())));
                assertTrue(response.getErrores().stream()
                                .anyMatch(e -> e.getFila() == 3
                                                && ImportacionErrorCodigo.DUPLICADO_EN_ARCHIVO.name()
                                                                .equals(e.getCodigoError())));
        }

        private static final class NoopTransactionManager implements org.springframework.transaction.PlatformTransactionManager {
                @Override
                public TransactionStatus getTransaction(TransactionDefinition definition) {
                        return new SimpleTransactionStatus();
                }

                @Override
                public void commit(TransactionStatus status) {
                        // No-op for unit tests.
                }

                @Override
                public void rollback(TransactionStatus status) {
                        // No-op for unit tests.
                }
        }
}
