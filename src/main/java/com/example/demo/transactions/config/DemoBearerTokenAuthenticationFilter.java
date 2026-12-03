package com.example.demo.transactions.config;

import jakarta.servlet.FilterChain;
import jakarta.servlet.ServletException;
import jakarta.servlet.http.HttpServletRequest;
import jakarta.servlet.http.HttpServletResponse;
import org.springframework.http.HttpHeaders;
import org.springframework.security.authentication.BadCredentialsException;
import org.springframework.security.core.Authentication;
import org.springframework.security.core.authority.SimpleGrantedAuthority;
import org.springframework.security.core.context.SecurityContext;
import org.springframework.security.core.context.SecurityContextHolder;
import org.springframework.security.web.AuthenticationEntryPoint;
import org.springframework.web.filter.OncePerRequestFilter;

import java.io.IOException;
import java.nio.charset.StandardCharsets;
import java.security.MessageDigest;
import java.util.HashSet;
import java.util.List;
import java.util.Set;

public class DemoBearerTokenAuthenticationFilter extends OncePerRequestFilter {

    private static final String BEARER_PREFIX = "Bearer ";

    private final List<DemoAuthProperties.Token> tokens;
    private final AuthenticationEntryPoint authenticationEntryPoint;

    public DemoBearerTokenAuthenticationFilter(
            DemoAuthProperties properties,
            AuthenticationEntryPoint authenticationEntryPoint) {
        this.tokens = properties.tokens();
        this.authenticationEntryPoint = authenticationEntryPoint;
        Set<String> configuredTokens = new HashSet<>();
        for (DemoAuthProperties.Token token : tokens) {
            if (!configuredTokens.add(token.value())) {
                throw new IllegalStateException("Demo Bearer tokens must be unique");
            }
        }
    }

    @Override
    protected void doFilterInternal(
            HttpServletRequest request,
            HttpServletResponse response,
            FilterChain filterChain) throws ServletException, IOException {
        String authorization = request.getHeader(HttpHeaders.AUTHORIZATION);
        if (authorization == null) {
            filterChain.doFilter(request, response);
            return;
        }
        if (!authorization.regionMatches(true, 0, BEARER_PREFIX, 0, BEARER_PREFIX.length())) {
            reject(request, response);
            return;
        }

        String presentedToken = authorization.substring(BEARER_PREFIX.length());
        DemoAuthProperties.Token matchedToken = findToken(presentedToken);
        if (presentedToken.isBlank() || matchedToken == null) {
            reject(request, response);
            return;
        }

        Authentication authentication = new org.springframework.security.authentication.UsernamePasswordAuthenticationToken(
                matchedToken.userId(),
                null,
                matchedToken.authorities().stream().map(SimpleGrantedAuthority::new).toList());
        SecurityContext context = SecurityContextHolder.createEmptyContext();
        context.setAuthentication(authentication);
        SecurityContextHolder.setContext(context);
        filterChain.doFilter(request, response);
    }

    private DemoAuthProperties.Token findToken(String presentedToken) {
        byte[] presentedHash = sha256(presentedToken);
        DemoAuthProperties.Token match = null;
        for (DemoAuthProperties.Token token : tokens) {
            if (MessageDigest.isEqual(presentedHash, sha256(token.value()))) {
                match = token;
            }
        }
        return match;
    }

    private byte[] sha256(String value) {
        try {
            return MessageDigest.getInstance("SHA-256").digest(value.getBytes(StandardCharsets.UTF_8));
        } catch (java.security.NoSuchAlgorithmException exception) {
            throw new IllegalStateException("SHA-256 is unavailable", exception);
        }
    }

    private void reject(HttpServletRequest request, HttpServletResponse response)
            throws IOException, ServletException {
        authenticationEntryPoint.commence(request, response, new BadCredentialsException("Invalid Bearer token"));
    }
}
