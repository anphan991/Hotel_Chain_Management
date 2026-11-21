package com.hotel.chain.security.handler;

import com.hotel.chain.security.jwt.JwtTokenProvider;
import jakarta.servlet.ServletException;
import jakarta.servlet.http.Cookie;
import jakarta.servlet.http.HttpServletRequest;
import jakarta.servlet.http.HttpServletResponse;
import org.springframework.security.core.Authentication;
import org.springframework.security.web.authentication.SavedRequestAwareAuthenticationSuccessHandler;
import org.springframework.stereotype.Component;

import java.io.IOException;

@Component
public class LoginSuccessHandler extends SavedRequestAwareAuthenticationSuccessHandler {

    private final JwtTokenProvider jwtTokenProvider;

    public LoginSuccessHandler(JwtTokenProvider jwtTokenProvider) {
        this.jwtTokenProvider = jwtTokenProvider;
        setDefaultTargetUrl("/?loginSuccess=true");
    }

    @Override
    public void onAuthenticationSuccess(
        HttpServletRequest request,
        HttpServletResponse response,
        Authentication authentication
    ) throws ServletException, IOException {
        String rememberParam = request.getParameter("remember-me");
        boolean rememberMe = "on".equalsIgnoreCase(rememberParam) || "true".equalsIgnoreCase(rememberParam);

        String token = jwtTokenProvider.generateToken(authentication, rememberMe);
        long maxAgeSeconds = (rememberMe
            ? jwtTokenProvider.getRefreshTokenExpirationMs()
            : jwtTokenProvider.getAccessTokenExpirationMs()) / 1000;

        Cookie cookie = new Cookie(jwtTokenProvider.getCookieName(), token);
        cookie.setHttpOnly(true);
        cookie.setPath("/");
        cookie.setMaxAge((int) Math.max(maxAgeSeconds, 3600));
        response.addCookie(cookie);

        super.onAuthenticationSuccess(request, response, authentication);
    }
}
