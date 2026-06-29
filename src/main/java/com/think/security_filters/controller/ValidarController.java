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

@RestController
@RequestMapping("/validar")
public class ValidarController {


    private final DatabaseUserDetailsService userDetailsService;
    
    private final ApplicationContext applicationContext;

    private AuthenticationManager authenticationManager;

    public ValidarController(DatabaseUserDetailsService userDetailsService, ApplicationContext applicationContext, AuthenticationManager authenticationManager) {
        this.userDetailsService = userDetailsService;
        this.applicationContext = applicationContext;
        this.authenticationManager = authenticationManager;
    }



    @PostMapping
    public void testValidar(@RequestBody Credentials credentials) {



        Authentication usernamePasswordAuthenticationToken = 
                new UsernamePasswordAuthenticationToken(
                        credentials.username(),
                        credentials.password());

        Authentication authentication = authenticationManager.authenticate(usernamePasswordAuthenticationToken);
            
        userDetailsService.loadUserByUsername(credentials.username());


        SecurityContextHolder
                .getContext()
                .setAuthentication(authentication);                        



        if (authentication != null) {
            System.out.println("Authenticated: " + authentication.isAuthenticated());
        }


        Map<String, AuthenticationProvider> providers =
                applicationContext.getBeansOfType(AuthenticationProvider.class);

        providers.forEach((name, provider) -> {

            System.out.println("--------------------");
            System.out.println("Bean: " + name);
            System.out.println("Clase: " + provider.getClass());

        
        });


        ProviderManager manager = (ProviderManager) authenticationManager;

        manager.getProviders().forEach(provider -> {
            System.out.println(provider.getClass().getName());
        });


    }
    

}
