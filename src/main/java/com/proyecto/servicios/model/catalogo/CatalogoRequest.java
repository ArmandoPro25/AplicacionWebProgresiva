package com.proyecto.servicios.model.catalogo;

import jakarta.validation.constraints.Max;
import jakarta.validation.constraints.Min;
import jakarta.validation.constraints.Size;
import lombok.Getter;
import lombok.Setter;

@Getter
@Setter
public class CatalogoRequest {

    @Min(value = 0, message = "La página no puede ser negativa")
    private int pagina = 0;

    @Min(value = 1, message = "El tamaño mínimo es 1")
    @Max(value = 50, message = "El tamaño máximo es 50")
    private int tamano = 12;

    @Size(max = 60, message = "La búsqueda debe tener máximo 60 caracteres")
    private String busqueda;

    @Min(value = 0, message = "La categoría no es válida")
    private Integer idCategoria = 0;
}