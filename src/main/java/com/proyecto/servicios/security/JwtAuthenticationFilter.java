package com.proyecto.servicios.security;

import com.proyecto.servicios.service.SesionService;
import io.jsonwebtoken.JwtException;
import jakarta.servlet.FilterChain;
import jakarta.servlet.ServletException;
import jakarta.servlet.http.HttpServletRequest;
import jakarta.servlet.http.HttpServletResponse;
import lombok.extern.slf4j.Slf4j;
import org.springframework.lang.NonNull;
import org.springframework.security.authentication.UsernamePasswordAuthenticationToken;
import org.springframework.security.core.context.SecurityContextHolder;
import org.springframework.security.core.userdetails.UserDetails;
import org.springframework.security.core.userdetails.UsernameNotFoundException;
import org.springframework.security.web.authentication.WebAuthenticationDetailsSource;
import org.springframework.stereotype.Component;
import org.springframework.web.filter.OncePerRequestFilter;

import java.io.IOException;

@Component
@Slf4j
public class JwtAuthenticationFilter extends OncePerRequestFilter {

    private final JwtService jwtService;
    private final CustomUserDetailsService userDetailsService;
    private final SesionService sesionService;

    public JwtAuthenticationFilter(JwtService jwtService, CustomUserDetailsService userDetailsService,
                                   SesionService sesionService) {
        this.jwtService = jwtService;
        this.userDetailsService = userDetailsService;
        this.sesionService = sesionService;
    }

    @Override
    protected void doFilterInternal(@NonNull HttpServletRequest request, @NonNull HttpServletResponse response,
                                     @NonNull FilterChain filterChain) throws ServletException, IOException {
        String header = request.getHeader("Authorization");

        if (header == null || !header.startsWith("Bearer ")) {
            filterChain.doFilter(request, response);
            return;
        }

        String token = header.substring(7);
        try {
            autenticar(token, request);
        } catch (JwtException | IllegalArgumentException | UsernameNotFoundException e) {
            // Token inválido, expirado o de un usuario inexistente: se deja sin autenticar y el punto de entrada responde 401
            log.debug("Token rechazado (tipo={})", e.getClass().getSimpleName());
        }
        filterChain.doFilter(request, response);
    }

    private void autenticar(String token, HttpServletRequest request) {
        // Solo los tokens de acceso abren la API; el token temporal del 2FA nunca autentica
        if (!JwtService.TIPO_ACCESO.equals(jwtService.extraerTipo(token))
                || SecurityContextHolder.getContext().getAuthentication() != null) {
            return;
        }
        // La sesión debe seguir activa en base de datos: cerrarla en otro lado invalida el token al instante
        if (!sesionService.esSesionActiva(jwtService.extraerJti(token))) {
            return;
        }
        UserDetails userDetails = userDetailsService.loadUserByUsername(jwtService.extraerCorreo(token));
        if (userDetails.isEnabled() && jwtService.esTokenValido(token, userDetails)) {
            UsernamePasswordAuthenticationToken authToken =
                    new UsernamePasswordAuthenticationToken(userDetails, null, userDetails.getAuthorities());
            authToken.setDetails(new WebAuthenticationDetailsSource().buildDetails(request));
            SecurityContextHolder.getContext().setAuthentication(authToken);
        }
    }
}