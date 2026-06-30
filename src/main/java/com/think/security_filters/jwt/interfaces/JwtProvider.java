package com.think.security_filters.jwt.interfaces;

import java.util.Date;

import org.springframework.security.core.Authentication;

import io.jsonwebtoken.Claims;

public interface JwtProvider {

    String generateToken(Authentication authentication);

    String extractUsername(String token);

    Claims extractClaims(String token);

    Date extractExpiration(String token);

    boolean isExpired(String token);

    boolean validateToken(String token);    

}
