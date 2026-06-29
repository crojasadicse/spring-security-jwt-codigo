package com.think.security_filters.service.impl;

import org.springframework.stereotype.Service;
import com.think.security_filters.repository.IRoleRepository;
import com.think.security_filters.service.IRoleService;

import lombok.RequiredArgsConstructor;

@Service
@RequiredArgsConstructor
public class RoleServiceImpl implements IRoleService {

    private final IRoleRepository roleRepository;

 
}
