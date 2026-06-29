package com.think.security_filters.service;

import java.util.List;

import com.think.security_filters.models.UserRoleEntity;

public interface IUserRoleService  {


     List<UserRoleEntity> findByUserId(Long userId);

}
