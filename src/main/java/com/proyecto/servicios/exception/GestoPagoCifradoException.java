package com.proyecto.servicios.exception;

public class GestoPagoCifradoException extends RuntimeException {
    public GestoPagoCifradoException(String message) { super(message); }
    public GestoPagoCifradoException(String message, Throwable cause) { super(message, cause); }
}