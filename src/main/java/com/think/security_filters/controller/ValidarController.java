package com.think.security_filters.controller;


import java.util.Date;

import org.springframework.http.ResponseEntity;
import org.springframework.security.authentication.AuthenticationManager;
import org.springframework.security.authentication.UsernamePasswordAuthenticationToken;
import org.springframework.security.core.Authentication;
import org.springframework.web.bind.annotation.PostMapping;
import org.springframework.web.bind.annotation.RequestBody;
import org.springframework.web.bind.annotation.RequestMapping;
import org.springframework.web.bind.annotation.RestController;

import com.think.security_filters.service.impl.DatabaseUserDetailsService;

import io.jsonwebtoken.Claims;

import com.think.security_filters.dto.Credentials;
import com.think.security_filters.jwt.interfaces.JwtProvider;

@RestController
@RequestMapping("/validar")
public class ValidarController {


    private final DatabaseUserDetailsService userDetailsService;
    
    private AuthenticationManager authenticationManager;

    private final JwtProvider jwtProvider;

    public ValidarController(
            DatabaseUserDetailsService userDetailsService, 
            AuthenticationManager authenticationManager, 
            JwtProvider jwtProvider) {

        this.userDetailsService = userDetailsService;
        this.authenticationManager = authenticationManager;
        this.jwtProvider = jwtProvider;
    }



    @PostMapping
    public ResponseEntity<String> testValidar(@RequestBody Credentials credentials) {

        Authentication usernamePasswordAuthenticationToken = 
                new UsernamePasswordAuthenticationToken(
                        credentials.username(),
                        credentials.password());

        Authentication authentication = authenticationManager.authenticate(usernamePasswordAuthenticationToken);
            
        String token = jwtProvider.generateToken(authentication);

        return ResponseEntity.ok(token);


        // userDetailsService.loadUserByUsername(credentials.username());

        // if (authentication != null) {
        //     System.out.println("Authenticated: " + authentication.isAuthenticated());
        // }

        // var token = jwtProvider.generateToken(authentication);
        // System.out.println("Generated Token: " + token);


        // //provamos los otros metodos del jwtProvider
        // String username = jwtProvider.extractUsername(token);
        // System.out.println("Extracted Username: " + username);

        // Date expiration = jwtProvider.extractExpiration(token);
        // System.out.println("Token Expiration: " + expiration);

        // Claims claims = jwtProvider.extractClaims(token);
        // System.out.println(claims);

    }
    

}
