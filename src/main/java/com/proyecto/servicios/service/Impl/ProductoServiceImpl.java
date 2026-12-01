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
import com.proyecto.servicios.service.ProductoService;
import feign.FeignException;
import feign.RetryableException;
import lombok.extern.slf4j.Slf4j;
import org.springframework.beans.factory.annotation.Value;
import org.springframework.http.MediaType;
import org.springframework.http.ResponseEntity;
import org.springframework.stereotype.Service;

import java.time.Instant;
import java.util.Iterator;
import java.util.LinkedHashMap;
import java.util.List;
import java.util.Map;

@Service
@Slf4j
public class ProductoServiceImpl implements ProductoService {

    private static final int MAX_ENTRADAS_CACHE_IMAGENES = 200;
    private static final long MAX_BYTES_CACHE_IMAGENES = 20L * 1024L * 1024L;
    private static final long MAX_BYTES_IMAGEN_INDIVIDUAL = 5L * 1024L * 1024L;
    private static final long TTL_NO_ENCONTRADA_SEGUNDOS = 600L;
    private static final MediaType IMAGE_WEBP = MediaType.parseMediaType("image/webp");

    private final ProductoServiceClient productServiceClient;
    private final GestoPagoTokenService gestoPagoTokenService;
    private final Object cacheLock = new Object();
    private final Map<ClaveImagen, EntradaCacheImagen> cacheImagenes = new LinkedHashMap<>(32, 0.75f, true);
    private long bytesEnCache = 0L;

    @Value("${gestopago.auth.id-distribuidor}")
    private Integer idDistribuidor;

    @Value("${gestopago.auth.codigo-dispositivo}")
    private String codigoDispositivo;

    @Value("${product-service.api-key:}")
    private String apiKey;

    @Value("${product-service.reference-image-cache-ttl-minutes:60}")
    private long cacheTtlMinutos = 60;

    public ProductoServiceImpl(ProductoServiceClient productServiceClient,
                                GestoPagoTokenService gestoPagoTokenService) {
        this.productServiceClient = productServiceClient;
        this.gestoPagoTokenService = gestoPagoTokenService;
    }

    @Override
    public ProductoListResponse consultarServicioExterno() {
        log.info("Iniciando invocación al servicio externo de productos");

        String authorization = obtenerAuthorization();
        String apiKeyHeader = obtenerApiKeyHeader();

        try {
            ProductoListResponse response = productServiceClient.getProductList(authorization, apiKeyHeader);
            log.info("Invocación al servicio externo de productos finalizada correctamente");
            return response;

        } catch (FeignException.Unauthorized | FeignException.Forbidden e) {
            log.error("Error de autenticación al consumir el servicio externo de productos (status={})", e.status());
            throw new ProductoServiceException("No fue posible autenticar con el servicio externo de productos", e);

        } catch (RetryableException e) {
            log.error("Timeout al consumir el servicio externo de productos");
            throw new ProductoServiceException("El servicio externo de productos no respondió a tiempo", e);

        } catch (FeignException e) {
            log.error("Respuesta no exitosa del servicio externo de productos (status={})", e.status());
            throw new ProductoServiceException("El servicio externo de productos respondió con un error", e);

        } catch (Exception e) {
            log.error("Error de comunicación al consumir el servicio externo de productos");
            throw new ProductoServiceException("Ocurrió un error al comunicarse con el servicio externo de productos", e);
        }
    }

    @Override
    public List<Producto> obtenerListaProductos() {
        return consultarServicioExterno().getProductos();
    }

    @Override
    public ImagenReferencia obtenerImagenReferencia(Integer idServicio) {
        return obtenerImagen(TipoImagen.REFERENCIA, idServicio);
    }

    @Override
    public ImagenReferencia obtenerLogoServicio(Integer idServicio) {
        return obtenerImagen(TipoImagen.LOGO, idServicio);
    }

    private ImagenReferencia obtenerImagen(TipoImagen tipo, Integer idServicio) {
        if (idServicio == null || idServicio <= 0) {
            throw new OperacionInvalidaException("El identificador de servicio debe ser mayor a cero");
        }

        ClaveImagen clave = new ClaveImagen(tipo, idServicio);
        EntradaCacheImagen entrada = obtenerDeCache(clave);
        Instant ahora = Instant.now();
        if (entrada != null && entrada.expiraEn().isAfter(ahora)) {
            if (entrada.imagen() == null) {
                throw new ImagenReferenciaNoEncontradaException(tipo.mensajeNoEncontrada(idServicio));
            }
            return entrada.imagen();
        }

        String authorization = obtenerAuthorization();
        String apiKeyHeader = obtenerApiKeyHeader();

        log.info("Consultando {} en GestoPago (idServicio={})", tipo.etiqueta, idServicio);
        try {
            ResponseEntity<byte[]> respuesta = tipo == TipoImagen.LOGO
                    ? productServiceClient.getServiceLogo(idServicio, authorization, apiKeyHeader)
                    : productServiceClient.getReferenceImage(idServicio, authorization, apiKeyHeader);

            byte[] contenido = respuesta != null ? respuesta.getBody() : null;
            MediaType contentTypeHeader = respuesta != null ? respuesta.getHeaders().getContentType() : null;
            MediaType tipoDetectado = detectarTipoImagen(contenido, contentTypeHeader);

            if (contenido == null || contenido.length == 0 || tipoDetectado == null) {
                log.info("GestoPago no devolvió {} válido para idServicio={}", tipo.etiqueta, idServicio);
                guardarEnCache(clave, null, ahora.plusSeconds(TTL_NO_ENCONTRADA_SEGUNDOS));
                throw new ImagenReferenciaNoEncontradaException(tipo.mensajeNoEncontrada(idServicio));
            }

            ImagenReferencia imagen = new ImagenReferencia(contenido, tipoDetectado);
            long ttlSegundos = Math.max(0L, cacheTtlMinutos) * 60L;
            if (ttlSegundos > 0) {
                guardarEnCache(clave, imagen, ahora.plusSeconds(ttlSegundos));
            }
            return imagen;

        } catch (ImagenReferenciaNoEncontradaException e) {
            throw e;

        } catch (FeignException.NotFound e) {
            log.info("No existe {} en GestoPago (idServicio={})", tipo.etiqueta, idServicio);
            guardarEnCache(clave, null, ahora.plusSeconds(TTL_NO_ENCONTRADA_SEGUNDOS));
            throw new ImagenReferenciaNoEncontradaException(tipo.mensajeNoEncontrada(idServicio));

        } catch (FeignException.Unauthorized | FeignException.Forbidden e) {
            log.error("Error de autenticación al consultar {} (idServicio={}, status={})",
                    tipo.etiqueta, idServicio, e.status());
            throw new ProductoServiceException("No fue posible autenticar con el servicio externo de productos", e);

        } catch (RetryableException e) {
            log.error("Timeout al consultar {} (idServicio={})", tipo.etiqueta, idServicio);
            throw new ProductoServiceException("El servicio externo de productos no respondió a tiempo", e);

        } catch (FeignException e) {
            log.error("Respuesta no exitosa al consultar {} (idServicio={}, status={})",
                    tipo.etiqueta, idServicio, e.status());
            throw new ProductoServiceException("El servicio externo de productos respondió con un error", e);

        } catch (Exception e) {
            log.error("Error de comunicación al consultar {} (idServicio={})", tipo.etiqueta, idServicio);
            throw new ProductoServiceException("Ocurrió un error al comunicarse con el servicio externo de productos", e);
        }
    }

    private String obtenerAuthorization() {
        GestoPagoToken tokenActivo = gestoPagoTokenService
                .obtenerTokenActivo(idDistribuidor, codigoDispositivo)
                .orElseThrow(() -> new ProductoServiceException("No hay un token vigente de GestoPago disponible"));
        return "Bearer " + tokenActivo.getToken();
    }

    private String obtenerApiKeyHeader() {
        return (apiKey == null || apiKey.isBlank()) ? null : apiKey;
    }

    private EntradaCacheImagen obtenerDeCache(ClaveImagen clave) {
        synchronized (cacheLock) {
            return cacheImagenes.get(clave);
        }
    }

    private void guardarEnCache(ClaveImagen clave, ImagenReferencia imagen, Instant expiraEn) {
        long tamanoNuevo = (imagen != null && imagen.contenido() != null) ? imagen.contenido().length : 0L;
        if (tamanoNuevo > MAX_BYTES_IMAGEN_INDIVIDUAL) {
            return;
        }
        synchronized (cacheLock) {
            EntradaCacheImagen previa = cacheImagenes.remove(clave);
            if (previa != null) {
                bytesEnCache -= previa.tamanoBytes();
            }

            Instant ahora = Instant.now();
            Iterator<Map.Entry<ClaveImagen, EntradaCacheImagen>> it = cacheImagenes.entrySet().iterator();
            while (it.hasNext()) {
                Map.Entry<ClaveImagen, EntradaCacheImagen> entry = it.next();
                if (!entry.getValue().expiraEn().isAfter(ahora)) {
                    bytesEnCache -= entry.getValue().tamanoBytes();
                    it.remove();
                }
            }

            Iterator<Map.Entry<ClaveImagen, EntradaCacheImagen>> lru = cacheImagenes.entrySet().iterator();
            while (lru.hasNext() && (cacheImagenes.size() >= MAX_ENTRADAS_CACHE_IMAGENES
                    || bytesEnCache + tamanoNuevo > MAX_BYTES_CACHE_IMAGENES)) {
                Map.Entry<ClaveImagen, EntradaCacheImagen> masAntigua = lru.next();
                bytesEnCache -= masAntigua.getValue().tamanoBytes();
                lru.remove();
            }

            cacheImagenes.put(clave, new EntradaCacheImagen(imagen, expiraEn, tamanoNuevo));
            bytesEnCache += tamanoNuevo;
        }
    }

    private MediaType detectarTipoImagen(byte[] bytes, MediaType headerContentType) {
        if (bytes == null || bytes.length == 0) {
            return null;
        }
        if (esPng(bytes)) {
            return MediaType.IMAGE_PNG;
        }
        if (esJpeg(bytes)) {
            return MediaType.IMAGE_JPEG;
        }
        if (esGif(bytes)) {
            return MediaType.IMAGE_GIF;
        }
        if (esWebp(bytes)) {
            return IMAGE_WEBP;
        }
        if (headerContentType != null && "image".equalsIgnoreCase(headerContentType.getType())) {
            return headerContentType;
        }
        return null;
    }

    private boolean esPng(byte[] b) {
        return b.length >= 8
                && (b[0] & 0xFF) == 0x89 && b[1] == 0x50 && b[2] == 0x4E && b[3] == 0x47
                && b[4] == 0x0D && b[5] == 0x0A && b[6] == 0x1A && b[7] == 0x0A;
    }

    private boolean esJpeg(byte[] b) {
        return b.length >= 3
                && (b[0] & 0xFF) == 0xFF && (b[1] & 0xFF) == 0xD8 && (b[2] & 0xFF) == 0xFF;
    }

    private boolean esGif(byte[] b) {
        return b.length >= 6
                && b[0] == 'G' && b[1] == 'I' && b[2] == 'F' && b[3] == '8';
    }

    private boolean esWebp(byte[] b) {
        return b.length >= 12
                && b[0] == 'R' && b[1] == 'I' && b[2] == 'F' && b[3] == 'F'
                && b[8] == 'W' && b[9] == 'E' && b[10] == 'B' && b[11] == 'P';
    }

    private enum TipoImagen {
        REFERENCIA("imagen de referencia", "No existe imagen de referencia para el servicio "),
        LOGO("logo de servicio", "No existe logo para el servicio ");

        private final String etiqueta;
        private final String prefijoNoEncontrada;

        TipoImagen(String etiqueta, String prefijoNoEncontrada) {
            this.etiqueta = etiqueta;
            this.prefijoNoEncontrada = prefijoNoEncontrada;
        }

        String mensajeNoEncontrada(Integer idServicio) {
            return prefijoNoEncontrada + idServicio;
        }
    }

    private record ClaveImagen(TipoImagen tipo, Integer idServicio) {
    }

    private record EntradaCacheImagen(ImagenReferencia imagen, Instant expiraEn, long tamanoBytes) {
    }
}
