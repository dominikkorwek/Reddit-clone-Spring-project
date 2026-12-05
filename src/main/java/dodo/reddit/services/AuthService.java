package dodo.reddit.services;

import dodo.reddit.ReqRes.LoginRequest;
import dodo.reddit.ReqRes.AuthResponse;
import dodo.reddit.ReqRes.RefreshTokenRequest;
import dodo.reddit.ReqRes.SignRequest;
import dodo.reddit.models.User.User;
import dodo.reddit.models.User.UserRoleEnum;
import dodo.reddit.repositories.UserRepository;
import jakarta.transaction.Transactional;
import lombok.RequiredArgsConstructor;
import lombok.extern.slf4j.Slf4j;
import org.springframework.context.annotation.Scope;
import org.springframework.security.authentication.AuthenticationManager;
import org.springframework.security.authentication.UsernamePasswordAuthenticationToken;
import org.springframework.security.core.Authentication;
import org.springframework.security.core.context.SecurityContextHolder;
import org.springframework.security.crypto.password.PasswordEncoder;
import org.springframework.stereotype.Service;

import java.time.Instant;

@Service
@RequiredArgsConstructor
@Transactional
@Scope("singleton")
@Slf4j
public class AuthService {

    private final PasswordEncoder encoder;
    private final UserRepository userRepository;
    private final AuthenticationManager authenticationManager;
    private final TokenService tokenService;

    @Transactional
    public boolean singUp(SignRequest request){
        if (isBlank(request.username()) || isBlank(request.password()) || isBlank(request.email()))
            return false;

        User user = User.builder()
                .username(request.username())
                .email(request.email())
                .password(encoder.encode(request.password()))
                .created(Instant.now())
                .enabled(true)
                .role(UserRoleEnum.USER)
                .build();

        if(userRepository.findUserByUsernameOrEmail(user.getUsername(), user.getEmail())
                .isPresent()){
            return false;
        }

        userRepository.save(user);
        return true;
    }

    public AuthResponse login(LoginRequest request){
        Authentication authentication = new UsernamePasswordAuthenticationToken(request.username(),request.password());
        authentication = authenticationManager.authenticate(authentication);
        SecurityContextHolder.getContext().setAuthentication(authentication);
        User user = userRepository.findByUsername(authentication.getName()).orElseThrow();

        return  AuthResponse.builder()
                .jwtToken(tokenService.generateJwtToken(authentication))
                .refreshToken(tokenService.generateRefreshToken(user).getToken())
                .user(user.getUsername())
                .expires(tokenService.getExpirationInDays())
                .build();
    }

    public AuthResponse refreshToken(RefreshTokenRequest request){
        // The refresh endpoint is public and stateless, so the user comes from
        // the stored refresh token, not from the security context.
        User user = tokenService.getUserForRefreshToken(request.refreshToken());
        Authentication authentication = new UsernamePasswordAuthenticationToken(
                user.getUsername(), null, user.getAuthorities());

        return AuthResponse.builder()
                .jwtToken(tokenService.generateJwtToken(authentication))
                .refreshToken(request.refreshToken())
                .user(user.getUsername())
                .expires(tokenService.getExpirationInDays())
                .build();
    }


    private static boolean isBlank(String s){
        return s == null || s.isBlank();
    }

    public User getCurrentUser(){
        String username = SecurityContextHolder.getContext().getAuthentication().getName();
        return userRepository.findByUsername(username).orElseThrow();
    }
}
