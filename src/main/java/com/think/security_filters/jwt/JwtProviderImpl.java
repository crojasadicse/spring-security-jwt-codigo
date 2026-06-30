package com.think.security_filters.jwt;

import javax.crypto.SecretKey;

import org.springframework.security.core.Authentication;
import org.springframework.security.core.userdetails.UserDetails;
import org.springframework.stereotype.Component;

import com.think.security_filters.jwt.interfaces.JwtProvider;
import com.think.security_filters.jwt.utils.CreateSecretKey;
import com.think.security_filters.properties.JwtProperties;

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


        var token =  Jwts.builder()
                .subject(user.getUsername())
                .signWith(signingKey)
                .compact();

        return token;
    }

}
