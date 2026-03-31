package com.uat.module.auth;

import com.uat.common.exception.BizException;
import com.uat.module.auth.dto.AuthResponse;
import com.uat.module.auth.dto.LoginRequest;
import com.uat.security.JwtUtil;
import com.uat.security.UserPrincipal;
import lombok.RequiredArgsConstructor;
import org.springframework.security.authentication.AuthenticationManager;
import org.springframework.security.authentication.UsernamePasswordAuthenticationToken;
import org.springframework.security.core.Authentication;
import org.springframework.stereotype.Service;

@Service
@RequiredArgsConstructor
public class AuthService {

    private final AuthenticationManager authenticationManager;
    private final JwtUtil jwtUtil;

    public AuthResponse login(LoginRequest request) {
        Authentication authentication;
        try {
            authentication = authenticationManager.authenticate(
                    new UsernamePasswordAuthenticationToken(request.getUsername(), request.getPassword()));
        } catch (Exception exception) {
            throw new BizException(401, "invalid username or password");
        }
        UserPrincipal principal = (UserPrincipal) authentication.getPrincipal();
        return AuthResponse.builder()
                .token(jwtUtil.generateToken(principal))
                .userId(principal.userId())
                .username(principal.username())
                .realName(principal.realName())
                .role(principal.role())
                .build();
    }
}
