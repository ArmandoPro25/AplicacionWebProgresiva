package com.proyecto.servicios.service;

import com.proyecto.servicios.model.catalogo.CatalogoRequest;
import com.proyecto.servicios.model.catalogo.CatalogoResponse;
import com.proyecto.servicios.model.catalogo.CategoriaResponse;

import java.util.List;

public interface CatalogoService {

    CatalogoResponse consultar(CatalogoRequest request);

    List<CategoriaResponse> categorias();
}