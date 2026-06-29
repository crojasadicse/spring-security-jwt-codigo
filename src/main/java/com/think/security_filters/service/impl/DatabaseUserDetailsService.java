package com.think.security_filters.service.impl;

import java.util.List;
import java.util.stream.Collectors;

import org.springframework.security.core.userdetails.User;
import org.springframework.security.core.userdetails.UserDetails;
import org.springframework.security.core.userdetails.UserDetailsService;
import org.springframework.security.core.userdetails.UsernameNotFoundException;
import org.springframework.security.crypto.password.PasswordEncoder;
import org.springframework.stereotype.Service;
import org.springframework.transaction.annotation.Transactional;

import com.think.security_filters.models.UserEntity;
import com.think.security_filters.models.UserRoleEntity;
import com.think.security_filters.repository.IUserRepository;
import com.think.security_filters.repository.IUserRoleRepository;

import lombok.RequiredArgsConstructor;

@Service
@RequiredArgsConstructor
public class DatabaseUserDetailsService implements UserDetailsService  {

    public final IUserRepository userRepository;
    public final IUserRoleRepository userRoleRepository;
    public final PasswordEncoder passwordEncoder;


    @Transactional(readOnly = true)
    @Override
    public UserDetails loadUserByUsername(String username) throws UsernameNotFoundException {
        UserEntity user = userRepository.findByUsername(username);
        if (user == null) {
            throw new UsernameNotFoundException("User not found");
        }

        List<UserRoleEntity> roles = userRoleRepository.findByUserId(user.getId());
        String encodedPassword = user.getPassword();

        List<String> roleNames = roles.stream()
                .map(role -> role.getRole().getRoleName()) 
                .collect(Collectors.toList());


        return User.builder()
                .username(user.getUsername())
                .password(encodedPassword)
                .roles(roleNames.toArray(new String[0]))
                .build();

    }



  
}
