package com.think.security_filters.jwt.interfaces;

import org.springframework.security.core.Authentication;

public interface JwtProvider {

    String generateToken(Authentication authentication);

}
