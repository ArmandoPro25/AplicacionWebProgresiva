package com.proyecto.servicios.service.Impl;

import com.proyecto.servicios.client.ProductoServiceClient;
import com.proyecto.servicios.entity.gestopago.GestoPagoToken;
import com.proyecto.servicios.exception.ImagenReferenciaNoEncontradaException;
import com.proyecto.servicios.exception.OperacionInvalidaException;
import com.proyecto.servicios.exception.ProductoServiceException;
import com.proyecto.servicios.model.catalogo.ImagenReferencia;
import com.proyecto.servicios.model.producto.Producto;
import com.proyecto.servicios.model.producto.ProductoListResponse;
import com.proyecto.servicios.service.GestoPagoTokenService;
import feign.FeignException;
import feign.RetryableException;
import org.junit.jupiter.api.BeforeEach;
import org.junit.jupiter.api.Test;
import org.junit.jupiter.api.extension.ExtendWith;
import org.mockito.InjectMocks;
import org.mockito.Mock;
import org.mockito.junit.jupiter.MockitoExtension;
import org.springframework.http.MediaType;
import org.springframework.http.ResponseEntity;
import org.springframework.test.util.ReflectionTestUtils;

import java.nio.charset.StandardCharsets;
import java.util.List;
import java.util.Optional;

import static org.junit.jupiter.api.Assertions.*;
import static org.mockito.ArgumentMatchers.*;
import static org.mockito.Mockito.*;

@ExtendWith(MockitoExtension.class)
class ProductoServiceImplTest {

    private static final byte[] PNG_BYTES = new byte[]{
            (byte) 0x89, 0x50, 0x4E, 0x47, 0x0D, 0x0A, 0x1A, 0x0A, 0x00, 0x00
    };

    private static final byte[] JPEG_BYTES = new byte[]{
            (byte) 0xFF, (byte) 0xD8, (byte) 0xFF, (byte) 0xE0, 0x00, 0x10
    };

    @Mock
    private ProductoServiceClient productServiceClient;

    @Mock
    private GestoPagoTokenService gestoPagoTokenService;

    @InjectMocks
    private ProductoServiceImpl productoService;

    private GestoPagoToken tokenActivo;

    @BeforeEach
    void setUp() {
        ReflectionTestUtils.setField(productoService, "idDistribuidor", 123);
        ReflectionTestUtils.setField(productoService, "codigoDispositivo", "DISP-TEST");
        ReflectionTestUtils.setField(productoService, "apiKey", "");
        ReflectionTestUtils.setField(productoService, "cacheTtlMinutos", 60L);

        tokenActivo = new GestoPagoToken();
        tokenActivo.setToken("token-de-prueba");

        lenient().when(gestoPagoTokenService.obtenerTokenActivo(anyInt(), anyString()))
                .thenReturn(Optional.of(tokenActivo));
    }

    @Test
    void obtenerListaProductos_exitoso_devuelveLaLista() {
        Producto producto = new Producto();
        producto.setIdProducto(200);
        producto.setIdServicio(71);
        producto.setProducto("Amazon $100");

        ProductoListResponse response = new ProductoListResponse();
        response.setProductos(List.of(producto));

        when(productServiceClient.getProductList(anyString(), isNull()))
                .thenReturn(response);

        List<Producto> resultado = productoService.obtenerListaProductos();

        assertEquals(1, resultado.size());
        assertEquals("Amazon $100", resultado.get(0).getProducto());
        verify(productServiceClient).getProductList("Bearer token-de-prueba", null);
    }

    @Test
    void obtenerListaProductos_noAutorizado_lanzaProductServiceException() {
        FeignException.Unauthorized errorAuth = mock(FeignException.Unauthorized.class);
        when(errorAuth.status()).thenReturn(401);

        when(productServiceClient.getProductList(anyString(), isNull())).thenThrow(errorAuth);

        ProductoServiceException ex = assertThrows(ProductoServiceException.class,
                () -> productoService.obtenerListaProductos());

        assertTrue(ex.getMessage().contains("autenticar"));
    }

    @Test
    void obtenerListaProductos_timeout_lanzaProductServiceException() {
        RetryableException timeoutException = mock(RetryableException.class);

        when(productServiceClient.getProductList(anyString(), isNull())).thenThrow(timeoutException);

        ProductoServiceException ex = assertThrows(ProductoServiceException.class,
                () -> productoService.obtenerListaProductos());

        assertTrue(ex.getMessage().contains("no respondió a tiempo"));
    }

    @Test
    void obtenerListaProductos_respuestaNoExitosa_lanzaProductServiceException() {
        FeignException errorGenerico = mock(FeignException.class);
        when(errorGenerico.status()).thenReturn(500);

        when(productServiceClient.getProductList(anyString(), isNull())).thenThrow(errorGenerico);

        ProductoServiceException ex = assertThrows(ProductoServiceException.class,
                () -> productoService.obtenerListaProductos());

        assertTrue(ex.getMessage().contains("respondió con un error"));
    }

    @Test
    void obtenerListaProductos_errorDeComunicacion_lanzaProductServiceException() {
        when(productServiceClient.getProductList(anyString(), isNull()))
                .thenThrow(new RuntimeException("Connection reset"));

        ProductoServiceException ex = assertThrows(ProductoServiceException.class,
                () -> productoService.obtenerListaProductos());

        assertTrue(ex.getMessage().contains("comunicarse"));
    }

    @Test
    void obtenerListaProductos_sinTokenVigente_lanzaProductServiceException() {
        when(gestoPagoTokenService.obtenerTokenActivo(anyInt(), anyString()))
                .thenReturn(Optional.empty());

        ProductoServiceException ex = assertThrows(ProductoServiceException.class,
                () -> productoService.obtenerListaProductos());

        assertTrue(ex.getMessage().contains("token vigente"));
    }

    @Test
    void obtenerImagenReferencia_png_detectaMediaTypePngYUsaCache() {
        ReflectionTestUtils.setField(productoService, "apiKey", "mi-api-key");

        ResponseEntity<byte[]> respuesta = ResponseEntity.ok()
                .contentType(MediaType.APPLICATION_OCTET_STREAM)
                .body(PNG_BYTES);

        when(productServiceClient.getReferenceImage(79, "Bearer token-de-prueba", "mi-api-key"))
                .thenReturn(respuesta);

        ImagenReferencia primera = productoService.obtenerImagenReferencia(79);
        ImagenReferencia segunda = productoService.obtenerImagenReferencia(79);

        assertArrayEquals(PNG_BYTES, primera.contenido());
        assertEquals(MediaType.IMAGE_PNG, primera.tipoContenido());
        assertArrayEquals(PNG_BYTES, segunda.contenido());
        verify(productServiceClient, times(1))
                .getReferenceImage(79, "Bearer token-de-prueba", "mi-api-key");
    }

    @Test
    void obtenerImagenReferencia_jpeg_detectaMediaTypeJpeg() {
        ResponseEntity<byte[]> respuesta = ResponseEntity.ok()
                .contentType(MediaType.IMAGE_JPEG)
                .body(JPEG_BYTES);

        when(productServiceClient.getReferenceImage(80, "Bearer token-de-prueba", null))
                .thenReturn(respuesta);

        ImagenReferencia resultado = productoService.obtenerImagenReferencia(80);

        assertArrayEquals(JPEG_BYTES, resultado.contenido());
        assertEquals(MediaType.IMAGE_JPEG, resultado.tipoContenido());
    }

    @Test
    void obtenerImagenReferencia_404_lanzaNoEncontradaYCacheaAusencia() {
        FeignException.NotFound notFound = mock(FeignException.NotFound.class);
        when(productServiceClient.getReferenceImage(999, "Bearer token-de-prueba", null))
                .thenThrow(notFound);

        assertThrows(ImagenReferenciaNoEncontradaException.class,
                () -> productoService.obtenerImagenReferencia(999));
        assertThrows(ImagenReferenciaNoEncontradaException.class,
                () -> productoService.obtenerImagenReferencia(999));

        verify(productServiceClient, times(1))
                .getReferenceImage(999, "Bearer token-de-prueba", null);
    }

    @Test
    void obtenerImagenReferencia_respuestaHtml200_lanzaNoEncontrada() {
        byte[] html = "<html><body>Not Found</body></html>".getBytes(StandardCharsets.UTF_8);
        ResponseEntity<byte[]> respuesta = ResponseEntity.ok()
                .contentType(MediaType.TEXT_HTML)
                .body(html);

        when(productServiceClient.getReferenceImage(123, "Bearer token-de-prueba", null))
                .thenReturn(respuesta);

        assertThrows(ImagenReferenciaNoEncontradaException.class,
                () -> productoService.obtenerImagenReferencia(123));
    }

    @Test
    void obtenerImagenReferencia_idInvalido_lanzaOperacionInvalida() {
        assertThrows(OperacionInvalidaException.class,
                () -> productoService.obtenerImagenReferencia(0));
        assertThrows(OperacionInvalidaException.class,
                () -> productoService.obtenerImagenReferencia(-5));

        verifyNoInteractions(productServiceClient);
    }

    @Test
    void obtenerImagenReferencia_noAutorizado_lanzaProductoServiceException() {
        FeignException.Unauthorized errorAuth = mock(FeignException.Unauthorized.class);
        when(errorAuth.status()).thenReturn(401);
        when(productServiceClient.getReferenceImage(79, "Bearer token-de-prueba", null))
                .thenThrow(errorAuth);

        ProductoServiceException ex = assertThrows(ProductoServiceException.class,
                () -> productoService.obtenerImagenReferencia(79));

        assertTrue(ex.getMessage().contains("autenticar"));
    }

    @Test
    void obtenerImagenReferencia_timeout_lanzaProductoServiceException() {
        RetryableException timeout = mock(RetryableException.class);
        when(productServiceClient.getReferenceImage(79, "Bearer token-de-prueba", null))
                .thenThrow(timeout);

        ProductoServiceException ex = assertThrows(ProductoServiceException.class,
                () -> productoService.obtenerImagenReferencia(79));

        assertTrue(ex.getMessage().contains("no respondió a tiempo"));
    }

    @Test
    void obtenerLogoServicio_png_devuelveLogoYNoColisionaConReferencia() {
        ResponseEntity<byte[]> respLogo = ResponseEntity.ok()
                .contentType(MediaType.IMAGE_PNG)
                .body(PNG_BYTES);
        ResponseEntity<byte[]> respRef = ResponseEntity.ok()
                .contentType(MediaType.IMAGE_JPEG)
                .body(JPEG_BYTES);

        when(productServiceClient.getServiceLogo(79, "Bearer token-de-prueba", null))
                .thenReturn(respLogo);
        when(productServiceClient.getReferenceImage(79, "Bearer token-de-prueba", null))
                .thenReturn(respRef);

        ImagenReferencia logo1 = productoService.obtenerLogoServicio(79);
        ImagenReferencia logo2 = productoService.obtenerLogoServicio(79);
        ImagenReferencia ref = productoService.obtenerImagenReferencia(79);

        assertArrayEquals(PNG_BYTES, logo1.contenido());
        assertEquals(MediaType.IMAGE_PNG, logo1.tipoContenido());
        assertArrayEquals(PNG_BYTES, logo2.contenido());
        assertArrayEquals(JPEG_BYTES, ref.contenido());
        assertEquals(MediaType.IMAGE_JPEG, ref.tipoContenido());

        verify(productServiceClient, times(1)).getServiceLogo(79, "Bearer token-de-prueba", null);
        verify(productServiceClient, times(1)).getReferenceImage(79, "Bearer token-de-prueba", null);
    }

    @Test
    void obtenerLogoServicio_404_lanzaNoEncontrada() {
        FeignException.NotFound notFound = mock(FeignException.NotFound.class);
        when(productServiceClient.getServiceLogo(999, "Bearer token-de-prueba", null))
                .thenThrow(notFound);

        ImagenReferenciaNoEncontradaException ex = assertThrows(ImagenReferenciaNoEncontradaException.class,
                () -> productoService.obtenerLogoServicio(999));

        assertTrue(ex.getMessage().contains("logo"));
    }
}
