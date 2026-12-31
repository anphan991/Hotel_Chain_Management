package com.hotel.chain.security.handler;

import com.hotel.chain.security.jwt.JwtTokenProvider;
import jakarta.servlet.ServletException;
import jakarta.servlet.http.HttpServletRequest;
import jakarta.servlet.http.HttpServletResponse;
import org.springframework.http.HttpHeaders;
import org.springframework.http.ResponseCookie;
import org.springframework.security.core.Authentication;
import org.springframework.security.web.authentication.SavedRequestAwareAuthenticationSuccessHandler;
import org.springframework.security.web.savedrequest.HttpSessionRequestCache;
import org.springframework.security.web.savedrequest.RequestCache;
import org.springframework.security.web.savedrequest.SavedRequest;
import org.springframework.stereotype.Component;

import java.io.IOException;
import java.net.URI;

@Component
public class LoginSuccessHandler extends SavedRequestAwareAuthenticationSuccessHandler {

    private final JwtTokenProvider jwtTokenProvider;
    private final RequestCache requestCache = new HttpSessionRequestCache();

    public LoginSuccessHandler(JwtTokenProvider jwtTokenProvider) {
        this.jwtTokenProvider = jwtTokenProvider;
        setDefaultTargetUrl("/?loginSuccess=true");
        setRequestCache(this.requestCache);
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

        ResponseCookie cookie = ResponseCookie.from(jwtTokenProvider.getCookieName(), token)
            .httpOnly(true)
            .secure(request.isSecure())
            .sameSite("Lax")
            .path("/")
            .maxAge(Math.max(maxAgeSeconds, 3600))
            .build();
        response.addHeader(HttpHeaders.SET_COOKIE, cookie.toString());

        SavedRequest savedRequest = requestCache.getRequest(request, response);
        if (savedRequest != null && isNonPageRedirectUrl(savedRequest.getRedirectUrl())) {
            requestCache.removeRequest(request, response);
        }

        super.onAuthenticationSuccess(request, response, authentication);
    }

    private boolean isNonPageRedirectUrl(String redirectUrl) {
        if (redirectUrl == null || redirectUrl.isBlank()) {
            return false;
        }
        try {
            String path = URI.create(redirectUrl).getPath();
            if (path == null) {
                return false;
            }
            return "/error".equals(path)
                || path.startsWith("/error/")
                || "/favicon.ico".equals(path)
                || path.startsWith("/.well-known/")
                || path.startsWith("/api/")
                || path.startsWith("/ws/");
        } catch (IllegalArgumentException ex) {
            return true;
        }
    }
}
