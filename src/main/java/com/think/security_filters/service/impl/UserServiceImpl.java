package com.think.security_filters.service.impl;

import org.springframework.stereotype.Service;
import org.springframework.transaction.annotation.Transactional;

import com.think.security_filters.models.UserEntity;
import com.think.security_filters.repository.IUserRepository;
import com.think.security_filters.service.IUserService;


import lombok.RequiredArgsConstructor;

@Service
@RequiredArgsConstructor
public class UserServiceImpl implements IUserService {

    private final IUserRepository userRepository;

    @Transactional(readOnly = true)
    @Override
    public UserEntity findByUsername(String username) {
        return userRepository.findByUsername(username);
    }










    


}
