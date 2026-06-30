package com.think.security_filters.jwt;

import java.time.LocalDateTime;
import java.util.Date;
import java.util.List;

import javax.crypto.SecretKey;

import org.springframework.security.core.Authentication;
import org.springframework.security.core.GrantedAuthority;
import org.springframework.security.core.userdetails.UserDetails;
import org.springframework.stereotype.Component;

import com.think.security_filters.jwt.interfaces.JwtProvider;
import com.think.security_filters.jwt.utils.CreateSecretKey;
import com.think.security_filters.properties.JwtProperties;

import io.jsonwebtoken.Claims;
import io.jsonwebtoken.Jwts;
import lombok.RequiredArgsConstructor;


@Component
@RequiredArgsConstructor
public class JwtProviderImpl implements JwtProvider {
    
    private final CreateSecretKey createSecretKey;
    private final JwtProperties jwtProperties;

    @Override
    public String generateToken(Authentication authentication) {


        UserDetails user = (UserDetails) authentication.getPrincipal();

        SecretKey signingKey = createSecretKey.getSigningKey(jwtProperties.getSecret());
        String issuer = jwtProperties.getIssuer();
        Date now = new Date();

        Date expiration = new Date(now.getTime() + jwtProperties.getExpiration());   
        
        List<String> roles = authentication
                        .getAuthorities()
                        .stream()
                        .map(GrantedAuthority::getAuthority)
                        .toList();        

        var token =  Jwts.builder()
                .subject(user.getUsername())
                .issuer(issuer)
                .signWith(signingKey)
                .issuedAt(now)
                .expiration(expiration)
                .claim("roles", roles)
                .compact();

        return token;
    }

    @Override
    public String extractUsername(String token) {
        return extractClaims(token)
                    .getSubject();
    }

    @Override
    public Claims extractClaims(String token) {
        SecretKey signingKey = createSecretKey.getSigningKey(jwtProperties.getSecret());
        return Jwts.parser()
                .verifyWith(signingKey)
                .build()
                .parseSignedClaims(token)
                .getPayload();

    }

    @Override
    public Date extractExpiration(String token) {
        return extractClaims(token)
                .getExpiration();
    }

    @Override
    public boolean isExpired(String token) {
        return extractExpiration(token)
            .before(new Date());
    }

    @Override
    public boolean validateToken(String token) {
        return !isExpired(token);
    }

}
