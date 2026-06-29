package com.think.security_filters.service;

import com.think.security_filters.models.UserEntity;

public interface IUserService  {


    UserEntity findByUsername(String username);



    
}
