package com.think.security_filters.repository;

import org.springframework.data.jpa.repository.JpaRepository;

import com.think.security_filters.models.RoleEntity;



public interface IRoleRepository extends JpaRepository<RoleEntity, Long> {
}
