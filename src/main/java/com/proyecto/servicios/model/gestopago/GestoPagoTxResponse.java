package com.proyecto.servicios.model.gestopago;

import jakarta.xml.bind.annotation.XmlAccessType;
import jakarta.xml.bind.annotation.XmlAccessorType;
import jakarta.xml.bind.annotation.XmlElement;
import jakarta.xml.bind.annotation.XmlRootElement;
import lombok.Getter;
import lombok.Setter;

@Getter
@Setter
@XmlRootElement(name = "RESPONSE")
@XmlAccessorType(XmlAccessType.FIELD)
public class GestoPagoTxResponse {

    @XmlElement(name = "NUM_AUTORIZACION")
    private String numAutorizacion;

    @XmlElement(name = "ID_TX")
    private Long idTx;

    @XmlElement(name = "MENSAJE")
    private Mensaje mensaje;

    @Getter
    @Setter
    @XmlAccessorType(XmlAccessType.FIELD)
    public static class Mensaje {

        @XmlElement(name = "CODIGO")
        private String codigo;

        @XmlElement(name = "TEXTO")
        private String texto;

        @XmlElement(name = "ID_TX")
        private Long idTx;
    }

    public String codigo() {
        return mensaje != null ? mensaje.getCodigo() : null;
    }

    public Long idTransaccionProveedor() {
        if (idTx != null) {
            return idTx;
        }
        return mensaje != null ? mensaje.getIdTx() : null;
    }
}