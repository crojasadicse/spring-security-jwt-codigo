package com.think.security_filters.controller;

import org.springframework.web.bind.annotation.RequestMapping;
import org.springframework.web.bind.annotation.RestController;
import org.springframework.web.bind.annotation.GetMapping;
import org.springframework.web.bind.annotation.RequestParam;


@RequestMapping("/api/client")
@RestController
public class ClientController {


    @GetMapping
    public String getMethodName(@RequestParam String param) {
        return new String();
    }
    
    

}
