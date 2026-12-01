package com.proyecto.servicios.controller;

import com.proyecto.servicios.exception.GlobalExceptionHandler;
import com.proyecto.servicios.exception.ImagenReferenciaNoEncontradaException;
import com.proyecto.servicios.exception.OperacionInvalidaException;
import com.proyecto.servicios.model.catalogo.ImagenReferencia;
import com.proyecto.servicios.service.CatalogoService;
import org.junit.jupiter.api.BeforeEach;
import org.junit.jupiter.api.Test;
import org.junit.jupiter.api.extension.ExtendWith;
import org.mockito.Mock;
import org.mockito.junit.jupiter.MockitoExtension;
import org.springframework.http.MediaType;
import org.springframework.test.web.servlet.MockMvc;
import org.springframework.test.web.servlet.setup.MockMvcBuilders;

import static org.mockito.Mockito.when;
import static org.springframework.test.web.servlet.request.MockMvcRequestBuilders.get;
import static org.springframework.test.web.servlet.result.MockMvcResultMatchers.*;

@ExtendWith(MockitoExtension.class)
class CatalogoControllerTest {

    private static final byte[] PNG_BYTES = new byte[]{
            (byte) 0x89, 0x50, 0x4E, 0x47, 0x0D, 0x0A, 0x1A, 0x0A
    };

    @Mock
    private CatalogoService catalogoService;

    private MockMvc mockMvc;

    @BeforeEach
    void setUp() {
        mockMvc = MockMvcBuilders.standaloneSetup(new CatalogoController(catalogoService))
                .setControllerAdvice(new GlobalExceptionHandler())
                .build();
    }

    @Test
    void imagenReferencia_exitoso_devuelveImagenYCacheControl() throws Exception {
        when(catalogoService.obtenerImagenReferencia(79))
                .thenReturn(new ImagenReferencia(PNG_BYTES, MediaType.IMAGE_PNG));

        mockMvc.perform(get("/catalogo/servicios/79/imagen-referencia"))
                .andExpect(status().isOk())
                .andExpect(content().contentType(MediaType.IMAGE_PNG))
                .andExpect(header().string("Cache-Control", "max-age=86400, private"))
                .andExpect(content().bytes(PNG_BYTES));
    }

    @Test
    void imagenReferencia_noEncontrada_devuelve404Json() throws Exception {
        when(catalogoService.obtenerImagenReferencia(999))
                .thenThrow(new ImagenReferenciaNoEncontradaException("No existe imagen de referencia para el servicio 999"));

        mockMvc.perform(get("/catalogo/servicios/999/imagen-referencia"))
                .andExpect(status().isNotFound())
                .andExpect(jsonPath("$.status").value(404))
                .andExpect(jsonPath("$.mensaje").value("No existe imagen de referencia para el servicio 999"));
    }

    @Test
    void imagenReferencia_idInvalido_devuelve422Json() throws Exception {
        when(catalogoService.obtenerImagenReferencia(0))
                .thenThrow(new OperacionInvalidaException("El identificador de servicio debe ser mayor a cero"));

        mockMvc.perform(get("/catalogo/servicios/0/imagen-referencia"))
                .andExpect(status().isUnprocessableEntity())
                .andExpect(jsonPath("$.status").value(422));
    }

    @Test
    void logoServicio_exitoso_devuelvePngYCacheControl() throws Exception {
        when(catalogoService.obtenerLogoServicio(79))
                .thenReturn(new ImagenReferencia(PNG_BYTES, MediaType.IMAGE_PNG));

        mockMvc.perform(get("/catalogo/servicios/79/logo"))
                .andExpect(status().isOk())
                .andExpect(content().contentType(MediaType.IMAGE_PNG))
                .andExpect(header().string("Cache-Control", "max-age=86400, private"))
                .andExpect(content().bytes(PNG_BYTES));
    }

    @Test
    void logoServicio_noEncontrado_devuelve404Json() throws Exception {
        when(catalogoService.obtenerLogoServicio(999))
                .thenThrow(new ImagenReferenciaNoEncontradaException("No existe logo para el servicio 999"));

        mockMvc.perform(get("/catalogo/servicios/999/logo"))
                .andExpect(status().isNotFound())
                .andExpect(jsonPath("$.status").value(404))
                .andExpect(jsonPath("$.mensaje").value("No existe logo para el servicio 999"));
    }
}
