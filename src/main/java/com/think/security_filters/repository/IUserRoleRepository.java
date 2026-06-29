package com.think.security_filters.repository;

import java.util.List;

import org.springframework.data.jpa.repository.JpaRepository;

import com.think.security_filters.models.UserRoleEntity;



public interface IUserRoleRepository extends JpaRepository<UserRoleEntity, Long> {


    List<UserRoleEntity> findByUserId(Long userId);

}
