package com.proyecto.servicios.service;

import com.proyecto.servicios.model.catalogo.CatalogoRequest;
import com.proyecto.servicios.model.catalogo.CatalogoResponse;
import com.proyecto.servicios.model.catalogo.CategoriaResponse;
import com.proyecto.servicios.model.catalogo.ImagenReferencia;

import java.util.List;

public interface CatalogoService {

    CatalogoResponse consultar(CatalogoRequest request);

    List<CategoriaResponse> categorias();

    ImagenReferencia obtenerImagenReferencia(Integer idServicio);

    ImagenReferencia obtenerLogoServicio(Integer idServicio);
}