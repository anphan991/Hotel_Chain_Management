package com.hotel.chain.service.impl;

import com.fasterxml.jackson.databind.JsonNode;
import com.fasterxml.jackson.databind.ObjectMapper;
import lombok.extern.slf4j.Slf4j;
import org.springframework.beans.factory.annotation.Value;
import org.springframework.http.MediaType;
import org.springframework.stereotype.Service;
import org.springframework.util.StringUtils;
import org.springframework.web.client.RestClient;

import javax.crypto.Mac;
import javax.crypto.spec.SecretKeySpec;
import java.nio.charset.StandardCharsets;
import java.security.MessageDigest;
import java.util.*;

/**
 * Tầng giao tiếp REST API v2 của cổng thanh toán PayOS kèm tạo/xác thực chữ ký HMAC-SHA256.
 * Tự động chuyển sang chế độ Sandbox nội bộ khi chưa cấu hình bộ khóa PayOS thật trong .env.
 */
@Slf4j
@Service
public class PayosGatewayService {

    private static final String SANDBOX_DEFAULT_CHECKSUM = "utehotel-sandbox-payos-checksum-key-2026";

    private final ObjectMapper objectMapper;
    private final RestClient restClient;
    private final String clientId;
    private final String apiKey;
    private final String checksumKey;
    private final boolean sandboxConfirmEnabled;

    public PayosGatewayService(
        ObjectMapper objectMapper,
        @Value("${app.payos.client-id:}") String clientId,
        @Value("${app.payos.api-key:}") String apiKey,
        @Value("${app.payos.checksum-key:}") String checksumKey,
        @Value("${app.payos.api-base-url:https://api-merchant.payos.vn}") String apiBaseUrl,
        @Value("${app.payos.sandbox-confirm-enabled:true}") boolean sandboxConfirmEnabled
    ) {
        this.objectMapper = objectMapper;
        this.clientId = clientId != null ? clientId.trim() : "";
        this.apiKey = apiKey != null ? apiKey.trim() : "";
        this.checksumKey = checksumKey != null ? checksumKey.trim() : "";
        this.sandboxConfirmEnabled = sandboxConfirmEnabled;
        this.restClient = RestClient.builder()
            .baseUrl(StringUtils.hasText(apiBaseUrl) ? apiBaseUrl.trim() : "https://api-merchant.payos.vn")
            .build();
    }

    public boolean isLiveConfigured() {
        return StringUtils.hasText(clientId)
            && StringUtils.hasText(apiKey)
            && StringUtils.hasText(checksumKey);
    }

    public boolean isSandboxConfirmEnabled() {
        return sandboxConfirmEnabled && !isLiveConfigured();
    }

    public PayosCreateResult createPaymentLink(
        long orderCode,
        long amountVnd,
        String description,
        List<Map<String, Object>> items,
        String buyerName,
        String buyerEmail,
        String buyerPhone,
        String returnUrl,
        String cancelUrl,
        long expiredAtEpochSeconds
    ) {
        String safeDesc = sanitizeDescription(description, orderCode);
        String canonical = "amount=" + amountVnd
            + "&cancelUrl=" + cancelUrl
            + "&description=" + safeDesc
            + "&orderCode=" + orderCode
            + "&returnUrl=" + returnUrl;
        String signature = hmacSha256Hex(canonical, effectiveChecksumKey());

        if (!isLiveConfigured()) {
            log.info("PayOS đang chạy chế độ Sandbox nội bộ cho orderCode={} (amount={} VND)", orderCode, amountVnd);
            String sandboxQr = buildSandboxVietQrPayload(orderCode, amountVnd, safeDesc);
            return new PayosCreateResult(
                true,
                orderCode,
                "SANDBOX-LINK-" + orderCode,
                returnUrl,
                sandboxQr,
                "970407",
                "190368689999",
                "UTEHOTEL COLLECTION SANDBOX",
                safeDesc
            );
        }

        Map<String, Object> body = new LinkedHashMap<>();
        body.put("orderCode", orderCode);
        body.put("amount", amountVnd);
        body.put("description", safeDesc);
        if (StringUtils.hasText(buyerName)) {
            body.put("buyerName", buyerName);
        }
        if (StringUtils.hasText(buyerEmail)) {
            body.put("buyerEmail", buyerEmail);
        }
        if (StringUtils.hasText(buyerPhone)) {
            body.put("buyerPhone", buyerPhone);
        }
        if (items != null && !items.isEmpty()) {
            body.put("items", items);
        }
        body.put("cancelUrl", cancelUrl);
        body.put("returnUrl", returnUrl);
        body.put("expiredAt", expiredAtEpochSeconds);
        body.put("signature", signature);

        try {
            String rawResponse = restClient.post()
                .uri("/v2/payment-requests")
                .header("x-client-id", clientId)
                .header("x-api-key", apiKey)
                .contentType(MediaType.APPLICATION_JSON)
                .body(body)
                .retrieve()
                .body(String.class);

            JsonNode root = objectMapper.readTree(rawResponse);
            String code = root.path("code").asText("");
            if (!"00".equals(code)) {
                String desc = root.path("desc").asText("Không thể tạo yêu cầu thanh toán VietQR");
                throw new IllegalStateException("Cổng thanh toán VietQR phản hồi lỗi (" + code + "): " + desc);
            }

            JsonNode data = root.path("data");
            return new PayosCreateResult(
                false,
                data.path("orderCode").asLong(orderCode),
                data.path("paymentLinkId").asText(""),
                data.path("checkoutUrl").asText(""),
                data.path("qrCode").asText(""),
                data.path("bin").asText("970407"),
                data.path("accountNumber").asText(""),
                data.path("accountName").asText("UTEHOTEL COLLECTION"),
                data.path("description").asText(safeDesc)
            );
        } catch (IllegalStateException ex) {
            throw ex;
        } catch (Exception ex) {
            log.error("Lỗi gọi PayOS API /v2/payment-requests cho orderCode={}: {}", orderCode, ex.getMessage(), ex);
            throw new IllegalStateException("Kết nối cổng thanh toán VietQR tạm gián đoạn. Vui lòng thử lại sau ít phút.", ex);
        }
    }

    public String queryPaymentLinkStatus(long orderCode) {
        if (!isLiveConfigured()) {
            return "PENDING";
        }
        try {
            String rawResponse = restClient.get()
                .uri("/v2/payment-requests/{orderCode}", orderCode)
                .header("x-client-id", clientId)
                .header("x-api-key", apiKey)
                .retrieve()
                .body(String.class);

            JsonNode root = objectMapper.readTree(rawResponse);
            if ("00".equals(root.path("code").asText(""))) {
                return root.path("data").path("status").asText("PENDING");
            }
        } catch (Exception ex) {
            log.warn("Không thể truy vấn trạng thái PayOS cho orderCode={}: {}", orderCode, ex.getMessage());
        }
        return "PENDING";
    }

    public void cancelPaymentLink(long orderCode, String reason) {
        if (!isLiveConfigured()) {
            return;
        }
        try {
            Map<String, Object> body = Map.of(
                "cancellationReason",
                StringUtils.hasText(reason) ? reason : "Khach hang tam ngung hoac het thoi gian giu phong 15 phut"
            );
            restClient.post()
                .uri("/v2/payment-requests/{orderCode}/cancel", orderCode)
                .header("x-client-id", clientId)
                .header("x-api-key", apiKey)
                .contentType(MediaType.APPLICATION_JSON)
                .body(body)
                .retrieve()
                .toBodilessEntity();
        } catch (Exception ex) {
            log.debug("Bỏ qua lỗi hủy link PayOS cũ orderCode={}: {}", orderCode, ex.getMessage());
        }
    }

    public boolean verifyWebhookSignature(Map<String, Object> data, String receivedSignature) {
        if (data == null || !StringUtils.hasText(receivedSignature)) {
            return false;
        }
        if (!isLiveConfigured() && !sandboxConfirmEnabled) {
            return false;
        }
        String expected = signWebhookData(data);
        return MessageDigest.isEqual(
            expected.toLowerCase(Locale.ROOT).getBytes(StandardCharsets.UTF_8),
            receivedSignature.trim().toLowerCase(Locale.ROOT).getBytes(StandardCharsets.UTF_8)
        );
    }

    public String signWebhookData(Map<String, Object> data) {
        String queryStr = buildCanonicalQueryString(data);
        return hmacSha256Hex(queryStr, effectiveChecksumKey());
    }

    String buildCanonicalQueryString(Map<String, Object> rawData) {
        if (rawData == null || rawData.isEmpty()) {
            return "";
        }
        TreeMap<String, Object> sorted = new TreeMap<>(rawData);
        sorted.remove("signature");

        StringBuilder sb = new StringBuilder();
        for (Map.Entry<String, Object> entry : sorted.entrySet()) {
            if (sb.length() > 0) {
                sb.append('&');
            }
            sb.append(entry.getKey()).append('=').append(formatWebhookValue(entry.getValue()));
        }
        return sb.toString();
    }

    private String formatWebhookValue(Object val) {
        if (val == null) {
            return "";
        }
        if (val instanceof Map<?, ?> || val instanceof Collection<?>) {
            try {
                Object normalized = normalizeNestedContainers(val);
                return objectMapper.writeValueAsString(normalized);
            } catch (Exception ex) {
                return String.valueOf(val);
            }
        }
        return String.valueOf(val);
    }

    @SuppressWarnings("unchecked")
    private Object normalizeNestedContainers(Object val) {
        if (val instanceof Map<?, ?> rawMap) {
            TreeMap<String, Object> sortedMap = new TreeMap<>();
            for (Map.Entry<?, ?> e : rawMap.entrySet()) {
                sortedMap.put(String.valueOf(e.getKey()), normalizeNestedContainers(e.getValue()));
            }
            return sortedMap;
        }
        if (val instanceof Collection<?> list) {
            List<Object> normalizedList = new ArrayList<>();
            for (Object item : list) {
                normalizedList.add(normalizeNestedContainers(item));
            }
            return normalizedList;
        }
        return val;
    }

    private String sanitizeDescription(String description, long orderCode) {
        String raw = StringUtils.hasText(description) ? description.trim() : ("TT " + orderCode);
        String ascii = raw.replaceAll("[^A-Za-z0-9 ]", "");
        if (!StringUtils.hasText(ascii)) {
            ascii = "TT " + orderCode;
        }
        return ascii.length() > 25 ? ascii.substring(0, 25) : ascii;
    }

    private String buildSandboxVietQrPayload(long orderCode, long amountVnd, String description) {
        String descTag = "08" + String.format("%02d", description.length()) + description;
        String merchantAccInfo = "0010A0000007270126000697040701121903686899990208QRIBFTTA";
        String amtStr = String.valueOf(amountVnd);
        return "00020101021238" + String.format("%02d", merchantAccInfo.length()) + merchantAccInfo
            + "530370454" + String.format("%02d", amtStr.length()) + amtStr
            + "5802VN62" + String.format("%02d", descTag.length()) + descTag
            + "6304" + String.format("%04X", Math.abs(orderCode % 65535));
    }

    private String effectiveChecksumKey() {
        if (StringUtils.hasText(checksumKey)) {
            return checksumKey;
        }
        if (sandboxConfirmEnabled) {
            return SANDBOX_DEFAULT_CHECKSUM;
        }
        throw new IllegalStateException("Chưa cấu hình PayOS checksum key cho môi trường chạy thật.");
    }

    public String hmacSha256Hex(String data, String key) {
        try {
            Mac sha256Hmac = Mac.getInstance("HmacSHA256");
            SecretKeySpec secretKey = new SecretKeySpec(key.getBytes(StandardCharsets.UTF_8), "HmacSHA256");
            sha256Hmac.init(secretKey);
            byte[] hash = sha256Hmac.doFinal(data.getBytes(StandardCharsets.UTF_8));
            StringBuilder hexString = new StringBuilder(hash.length * 2);
            for (byte b : hash) {
                String hex = Integer.toHexString(0xff & b);
                if (hex.length() == 1) {
                    hexString.append('0');
                }
                hexString.append(hex);
            }
            return hexString.toString();
        } catch (Exception ex) {
            throw new IllegalStateException("Không thể khởi tạo chữ ký HMAC-SHA256", ex);
        }
    }

    public record PayosCreateResult(
        boolean sandboxMode,
        long orderCode,
        String paymentLinkId,
        String checkoutUrl,
        String qrCode,
        String bankBin,
        String accountNumber,
        String accountName,
        String transferDescription
    ) {
    }
}
