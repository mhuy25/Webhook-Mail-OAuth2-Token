package com.example.VpBankMailOAuth2Token.dto.request;

import lombok.Data;
import lombok.NoArgsConstructor;

import java.util.List;

@Data
public class APIRequest extends APIRequestDto {
    private List<NotificationValue> value;

    @Data
    @NoArgsConstructor
    public static class NotificationValue {
        private String subscriptionId;
        private String changeType;
        private String resource;
        private String tenantId;
        private String clientState;
        private String id;
    }
}
