package com.think.security_filters.service.impl;

import java.util.List;

import org.springframework.stereotype.Service;

import com.think.security_filters.models.UserRoleEntity;
import com.think.security_filters.repository.IUserRoleRepository;
import com.think.security_filters.service.IUserRoleService;

import lombok.RequiredArgsConstructor;

@Service
@RequiredArgsConstructor
public class UserRoleServiceImpl implements IUserRoleService {

    private final IUserRoleRepository userRoleRepository;

    @Override
    public List<UserRoleEntity> findByUserId(Long userId) {
        return userRoleRepository.findByUserId(userId);
    }

    

}
