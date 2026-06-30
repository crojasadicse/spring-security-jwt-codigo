package com.think.security_filters.controller;


import java.util.Map;

import org.springframework.context.ApplicationContext;
import org.springframework.security.authentication.AuthenticationManager;
import org.springframework.security.authentication.AuthenticationProvider;
import org.springframework.security.authentication.ProviderManager;
import org.springframework.security.authentication.UsernamePasswordAuthenticationToken;
import org.springframework.security.core.Authentication;
import org.springframework.security.core.context.SecurityContextHolder;
import org.springframework.security.core.userdetails.UserDetails;
import org.springframework.web.bind.annotation.PostMapping;
import org.springframework.web.bind.annotation.RequestBody;
import org.springframework.web.bind.annotation.RequestMapping;
import org.springframework.web.bind.annotation.RestController;

import com.think.security_filters.service.impl.DatabaseUserDetailsService;
import com.think.security_filters.dto.Credentials;
import com.think.security_filters.jwt.interfaces.JwtProvider;

@RestController
@RequestMapping("/validar")
public class ValidarController {


    private final DatabaseUserDetailsService userDetailsService;
    
    private final ApplicationContext applicationContext;

    private AuthenticationManager authenticationManager;


    private final JwtProvider jwtProvider;

    public ValidarController(
            DatabaseUserDetailsService userDetailsService, 
            ApplicationContext applicationContext, 
            AuthenticationManager authenticationManager, 
            JwtProvider jwtProvider) {

        this.userDetailsService = userDetailsService;
        this.applicationContext = applicationContext;
        this.authenticationManager = authenticationManager;
        this.jwtProvider = jwtProvider;
    }



    @PostMapping
    public void testValidar(@RequestBody Credentials credentials) {

        Authentication usernamePasswordAuthenticationToken = 
                new UsernamePasswordAuthenticationToken(
                        credentials.username(),
                        credentials.password());

        Authentication authentication = authenticationManager.authenticate(usernamePasswordAuthenticationToken);
            
        userDetailsService.loadUserByUsername(credentials.username());

        if (authentication != null) {
            System.out.println("Authenticated: " + authentication.isAuthenticated());
        }

        var token = jwtProvider.generateToken(authentication);
        System.out.println("Generated Token: " + token);

    }
    

}
