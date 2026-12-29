package com.hotel.chain.security;

import jakarta.servlet.http.Cookie;
import jakarta.servlet.http.HttpServletRequest;
import jakarta.servlet.http.HttpServletResponse;
import jakarta.servlet.http.HttpSession;
import org.springframework.beans.factory.annotation.Value;
import org.springframework.http.HttpHeaders;
import org.springframework.http.ResponseCookie;
import org.springframework.stereotype.Component;
import org.springframework.util.StringUtils;

import javax.crypto.Mac;
import javax.crypto.spec.SecretKeySpec;
import java.nio.charset.StandardCharsets;
import java.security.MessageDigest;
import java.security.NoSuchAlgorithmException;
import java.time.Instant;
import java.util.Base64;
import java.util.Collections;
import java.util.LinkedHashSet;
import java.util.Set;

/**
 * Quản lý quyền sở hữu phiên đặt phòng của khách vãng lai (chưa đăng nhập)
 * qua HttpSession kết hợp cookie HttpOnly ký HMAC-SHA256.
 * Cho phép người dùng thật trên trình duyệt thao tác trọn vẹn quy trình giữ phòng
 * và xác nhận VietQR Sandbox không cần đăng nhập, đồng thời chặn truy cập trái phép từ bên ngoài.
 */
@Component
public class GuestBookingAccessService {

    public static final String GUEST_ACCESS_COOKIE_NAME = "UTE_GUEST_ACCESS";
    private static final String SESSION_HOLDS_ATTR = "UTE_GUEST_HOLD_IDS";
    private static final String SESSION_BOOKINGS_ATTR = "UTE_GUEST_BOOKING_CODES";
    private static final int MAX_TRACKED_ITEMS = 15;
    private static final long COOKIE_TTL_SECONDS = 86400L;

    private final byte[] hmacKey;

    public GuestBookingAccessService(@Value("${app.jwt.secret}") String jwtSecret) {
        this.hmacKey = deriveKey(jwtSecret);
    }

    public void grantHoldAccess(HttpServletRequest request, HttpServletResponse response, String holdSessionId) {
        if (!StringUtils.hasText(holdSessionId)) {
            return;
        }
        String normalized = holdSessionId.trim();
        LinkedHashSet<String> holds = new LinkedHashSet<>(getAllowedHoldIds(request));
        holds.add(normalized);
        trimToLimit(holds);

        LinkedHashSet<String> bookings = new LinkedHashSet<>(getAllowedBookingCodes(request));
        persistAccessState(request, response, holds, bookings);
    }

    public void grantBookingAccess(HttpServletRequest request, HttpServletResponse response, String bookingCode) {
        if (!StringUtils.hasText(bookingCode)) {
            return;
        }
        String normalized = bookingCode.trim();
        LinkedHashSet<String> holds = new LinkedHashSet<>(getAllowedHoldIds(request));
        LinkedHashSet<String> bookings = new LinkedHashSet<>(getAllowedBookingCodes(request));
        bookings.add(normalized);
        trimToLimit(bookings);

        persistAccessState(request, response, holds, bookings);
    }

    public Set<String> getAllowedHoldIds(HttpServletRequest request) {
        if (request == null) {
            return Collections.emptySet();
        }
        LinkedHashSet<String> merged = new LinkedHashSet<>();
        HttpSession session = request.getSession(false);
        if (session != null) {
            merged.addAll(readSessionSet(session.getAttribute(SESSION_HOLDS_ATTR)));
        }
        DecodedCookie payload = readVerifiedCookie(request);
        if (payload != null) {
            merged.addAll(payload.holds());
        }
        return Collections.unmodifiableSet(merged);
    }

    public Set<String> getAllowedBookingCodes(HttpServletRequest request) {
        if (request == null) {
            return Collections.emptySet();
        }
        LinkedHashSet<String> merged = new LinkedHashSet<>();
        HttpSession session = request.getSession(false);
        if (session != null) {
            merged.addAll(readSessionSet(session.getAttribute(SESSION_BOOKINGS_ATTR)));
        }
        DecodedCookie payload = readVerifiedCookie(request);
        if (payload != null) {
            merged.addAll(payload.bookings());
        }
        return Collections.unmodifiableSet(merged);
    }

    public boolean hasHoldAccess(HttpServletRequest request, String holdSessionId) {
        return StringUtils.hasText(holdSessionId)
            && getAllowedHoldIds(request).contains(holdSessionId.trim());
    }

    public boolean hasBookingAccess(HttpServletRequest request, String bookingCode) {
        return StringUtils.hasText(bookingCode)
            && getAllowedBookingCodes(request).contains(bookingCode.trim());
    }

    private void persistAccessState(
        HttpServletRequest request,
        HttpServletResponse response,
        LinkedHashSet<String> holds,
        LinkedHashSet<String> bookings
    ) {
        if (request != null) {
            HttpSession session = request.getSession(true);
            session.setAttribute(SESSION_HOLDS_ATTR, new LinkedHashSet<>(holds));
            session.setAttribute(SESSION_BOOKINGS_ATTR, new LinkedHashSet<>(bookings));
        }
        if (response != null) {
            String tokenValue = signCookieValue(holds, bookings);
            ResponseCookie cookie = ResponseCookie.from(GUEST_ACCESS_COOKIE_NAME, tokenValue)
                .httpOnly(true)
                .secure(request != null && request.isSecure())
                .sameSite("Lax")
                .path("/")
                .maxAge(COOKIE_TTL_SECONDS)
                .build();
            response.addHeader(HttpHeaders.SET_COOKIE, cookie.toString());
        }
    }

    private String signCookieValue(Set<String> holds, Set<String> bookings) {
        long issuedAt = Instant.now().getEpochSecond();
        String body = String.join(",", holds) + "|" + String.join(",", bookings) + "|" + issuedAt;
        String encodedBody = Base64.getUrlEncoder().withoutPadding()
            .encodeToString(body.getBytes(StandardCharsets.UTF_8));
        String signature = computeHmac(encodedBody);
        return encodedBody + "." + signature;
    }

    private DecodedCookie readVerifiedCookie(HttpServletRequest request) {
        Cookie[] cookies = request.getCookies();
        if (cookies == null) {
            return null;
        }
        for (Cookie cookie : cookies) {
            if (!GUEST_ACCESS_COOKIE_NAME.equals(cookie.getName()) || !StringUtils.hasText(cookie.getValue())) {
                continue;
            }
            String raw = cookie.getValue().trim();
            int dotIdx = raw.indexOf('.');
            if (dotIdx <= 0 || dotIdx >= raw.length() - 1) {
                return null;
            }
            String encodedBody = raw.substring(0, dotIdx);
            String receivedSig = raw.substring(dotIdx + 1);
            String expectedSig = computeHmac(encodedBody);
            if (!MessageDigest.isEqual(
                expectedSig.getBytes(StandardCharsets.UTF_8),
                receivedSig.getBytes(StandardCharsets.UTF_8)
            )) {
                return null;
            }
            try {
                String body = new String(Base64.getUrlDecoder().decode(encodedBody), StandardCharsets.UTF_8);
                String[] parts = body.split("\\|", -1);
                if (parts.length != 3) {
                    return null;
                }
                long issuedAt = Long.parseLong(parts[2]);
                if (Instant.now().getEpochSecond() - issuedAt > COOKIE_TTL_SECONDS) {
                    return null;
                }
                return new DecodedCookie(parseCsv(parts[0]), parseCsv(parts[1]));
            } catch (Exception ex) {
                return null;
            }
        }
        return null;
    }

    private Set<String> parseCsv(String rawCsv) {
        if (!StringUtils.hasText(rawCsv)) {
            return Collections.emptySet();
        }
        LinkedHashSet<String> set = new LinkedHashSet<>();
        for (String token : rawCsv.split(",")) {
            if (StringUtils.hasText(token)) {
                set.add(token.trim());
            }
        }
        return set;
    }

    private Set<String> readSessionSet(Object attr) {
        if (!(attr instanceof Set<?> rawSet)) {
            return Collections.emptySet();
        }
        LinkedHashSet<String> copy = new LinkedHashSet<>();
        for (Object item : rawSet) {
            if (item instanceof String s && StringUtils.hasText(s)) {
                copy.add(s.trim());
            }
        }
        return copy;
    }

    private void trimToLimit(LinkedHashSet<String> values) {
        while (values.size() > MAX_TRACKED_ITEMS) {
            String first = values.iterator().next();
            values.remove(first);
        }
    }

    private String computeHmac(String data) {
        try {
            Mac mac = Mac.getInstance("HmacSHA256");
            mac.init(new SecretKeySpec(hmacKey, "HmacSHA256"));
            byte[] digest = mac.doFinal(data.getBytes(StandardCharsets.UTF_8));
            return Base64.getUrlEncoder().withoutPadding().encodeToString(digest);
        } catch (Exception ex) {
            throw new IllegalStateException("Không thể ký xác thực phiên khách đặt phòng", ex);
        }
    }

    private static byte[] deriveKey(String rawSecret) {
        try {
            String input = (rawSecret != null ? rawSecret : "") + ":guest-booking-access";
            return MessageDigest.getInstance("SHA-256").digest(input.getBytes(StandardCharsets.UTF_8));
        } catch (NoSuchAlgorithmException ex) {
            throw new IllegalStateException("Không thể khởi tạo khóa phiên khách", ex);
        }
    }

    private record DecodedCookie(Set<String> holds, Set<String> bookings) {
    }
}
