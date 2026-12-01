package com.proyecto.servicios.client;

import com.proyecto.servicios.model.producto.ProductoListResponse;
import org.springframework.cloud.openfeign.FeignClient;
import org.springframework.http.MediaType;
import org.springframework.http.ResponseEntity;
import org.springframework.web.bind.annotation.GetMapping;
import org.springframework.web.bind.annotation.PathVariable;
import org.springframework.web.bind.annotation.RequestHeader;

@FeignClient(name = "productService", url = "${product-service.url}")
public interface ProductoServiceClient {

    @GetMapping(value = "/sistema/service/getProductList.do", produces = MediaType.APPLICATION_XML_VALUE)
    ProductoListResponse getProductList(
            @RequestHeader("Authorization") String authorization,
            @RequestHeader(value = "X-API-Key", required = false) String apiKey);

    @GetMapping(value = "/sistema/images/gestopago/referencias/{idServicio}.jpg")
    ResponseEntity<byte[]> getReferenceImage(
            @PathVariable("idServicio") Integer idServicio,
            @RequestHeader("Authorization") String authorization,
            @RequestHeader(value = "X-API-Key", required = false) String apiKey);

    @GetMapping(value = "/sistema/images/gestopago/servicios/{idServicio}.png")
    ResponseEntity<byte[]> getServiceLogo(
            @PathVariable("idServicio") Integer idServicio,
            @RequestHeader("Authorization") String authorization,
            @RequestHeader(value = "X-API-Key", required = false) String apiKey);
}