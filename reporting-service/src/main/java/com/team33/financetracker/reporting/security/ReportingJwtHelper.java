package com.team33.financetracker.reporting.security;

import com.fasterxml.jackson.databind.JsonNode;
import com.fasterxml.jackson.databind.ObjectMapper;
import org.springframework.stereotype.Component;

import java.util.Base64;

@Component
public class ReportingJwtHelper {

    private final ObjectMapper objectMapper;

    public ReportingJwtHelper(ObjectMapper objectMapper) {
        this.objectMapper = objectMapper;
    }

    public JwtPayload decodeToken(String authHeader) {
        if (authHeader == null || !authHeader.startsWith("Bearer ")) {
            return null;
        }

        String token = authHeader.substring(7);
        String[] parts = token.split("\\.");
        if (parts.length < 2) {
            return null;
        }

        try {
            String payloadJson = new String(Base64.getUrlDecoder().decode(parts[1]));
            JsonNode node = objectMapper.readTree(payloadJson);

            Long uid = null;
            if (node.has("uid")) {
                uid = node.get("uid").asLong();
            }

            String role = null;
            if (node.has("role")) {
                role = node.get("role").asText();
            }

            return new JwtPayload(uid, role);
        } catch (Exception e) {
            return null;
        }
    }

    public static class JwtPayload {
        private final Long uid;
        private final String role;

        public JwtPayload(Long uid, String role) {
            this.uid = uid;
            this.role = role;
        }

        public Long getUid() {
            return uid;
        }

        public String getRole() {
            return role;
        }
    }
}
