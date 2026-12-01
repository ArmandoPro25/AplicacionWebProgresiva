package com.proyecto.servicios.controller;

import com.proyecto.servicios.model.ApiResponse;
import com.proyecto.servicios.model.catalogo.CatalogoRequest;
import com.proyecto.servicios.model.catalogo.CatalogoResponse;
import com.proyecto.servicios.model.catalogo.CategoriaResponse;
import com.proyecto.servicios.model.catalogo.ImagenReferencia;
import com.proyecto.servicios.service.CatalogoService;
import jakarta.validation.Valid;
import org.springframework.http.CacheControl;
import org.springframework.http.HttpStatus;
import org.springframework.http.ResponseEntity;
import org.springframework.web.bind.annotation.GetMapping;
import org.springframework.web.bind.annotation.PathVariable;
import org.springframework.web.bind.annotation.PostMapping;
import org.springframework.web.bind.annotation.RequestBody;
import org.springframework.web.bind.annotation.RestController;

import java.time.Duration;
import java.util.List;

@RestController
public class CatalogoController {

    private final CatalogoService catalogoService;

    public CatalogoController(CatalogoService catalogoService) {
        this.catalogoService = catalogoService;
    }

    @PostMapping("/catalogo")
    public ResponseEntity<ApiResponse<CatalogoResponse>> consultar(@Valid @RequestBody CatalogoRequest request) {
        return ResponseEntity.ok(ApiResponse.exito(HttpStatus.OK, "Catálogo consultado correctamente",
                catalogoService.consultar(request)));
    }

    @PostMapping("/catalogo/categorias")
    public ResponseEntity<ApiResponse<List<CategoriaResponse>>> categorias() {
        return ResponseEntity.ok(ApiResponse.exito(HttpStatus.OK, "Categorías consultadas correctamente",
                catalogoService.categorias()));
    }

    @GetMapping("/catalogo/servicios/{idServicio}/imagen-referencia")
    public ResponseEntity<byte[]> imagenReferencia(@PathVariable Integer idServicio) {
        ImagenReferencia imagen = catalogoService.obtenerImagenReferencia(idServicio);
        return respuestaImagen(imagen);
    }

    @GetMapping("/catalogo/servicios/{idServicio}/logo")
    public ResponseEntity<byte[]> logoServicio(@PathVariable Integer idServicio) {
        ImagenReferencia logo = catalogoService.obtenerLogoServicio(idServicio);
        return respuestaImagen(logo);
    }

    private ResponseEntity<byte[]> respuestaImagen(ImagenReferencia imagen) {
        return ResponseEntity.ok()
                .contentType(imagen.tipoContenido())
                .cacheControl(CacheControl.maxAge(Duration.ofHours(24)).cachePrivate())
                .body(imagen.contenido());
    }
}