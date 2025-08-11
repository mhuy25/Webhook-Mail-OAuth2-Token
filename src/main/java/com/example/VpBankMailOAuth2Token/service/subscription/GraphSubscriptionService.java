package com.example.VpBankMailOAuth2Token.service.subscription;

import com.example.VpBankMailOAuth2Token.entity.OutLookSubscription;
import com.example.VpBankMailOAuth2Token.repository.OutLookSubscriptionRepository;
import com.example.VpBankMailOAuth2Token.service.mail.MailService;
import com.fasterxml.jackson.databind.JsonNode;
import com.fasterxml.jackson.databind.ObjectMapper;
import lombok.RequiredArgsConstructor;
import lombok.extern.slf4j.Slf4j;
import org.springframework.beans.factory.annotation.Value;
import org.springframework.http.*;
import org.springframework.stereotype.Service;
import org.springframework.web.client.RestTemplate;

import java.time.LocalDateTime;
import java.time.OffsetDateTime;
import java.util.HashMap;
import java.util.Map;

@RequiredArgsConstructor
@Service
@Slf4j
public class GraphSubscriptionService {
    @Value("${azure.domain-url}")
    private String domainUrl;
    private final MailService mailService;
    private final OutLookSubscriptionRepository SubscriptionRepo;

    public void createMailSubscription(String email) {
        try {
            OutLookSubscription sub = SubscriptionRepo.findByEmail(email).orElse(null);
            if (sub != null && sub.getExpirationDateTime().isAfter(LocalDateTime.now().plusMinutes(5))) return;
            String accessToken = mailService.getValidAccessToken(email);
            RestTemplate rest = new RestTemplate();
            HttpHeaders headers = new HttpHeaders();
            headers.setBearerAuth(accessToken);
            headers.setContentType(MediaType.APPLICATION_JSON);

            Map<String, Object> body = new HashMap<>();
            body.put("changeType", "created");
            body.put("notificationUrl", domainUrl + "/api/webhook/outlook");
            body.put("resource", "/me/mailFolders('inbox')/messages");
            body.put("expirationDateTime", OffsetDateTime.now().plusDays(3).toString());
            body.put("clientState", "secretClientState");

            HttpEntity<Map<String, Object>> req = new HttpEntity<>(body, headers);

            ResponseEntity<String> resp = rest.postForEntity(
                    "https://graph.microsoft.com/v1.0/subscriptions", req, String.class);
            System.out.println("Subscription response: " + resp.getBody());
            ObjectMapper objectMapper = new ObjectMapper();
            JsonNode jsonNode = objectMapper.readTree(resp.getBody());
            String subId = jsonNode.get("id").asText();
            String resource = jsonNode.get("resource").asText();
            //String clientState = jsonNode.get("clientState").asText();
            String expirationStr = jsonNode.get("expirationDateTime").asText();
            LocalDateTime expirationDateTime = OffsetDateTime.parse(expirationStr).toLocalDateTime();
            OutLookSubscription entity = new OutLookSubscription();
            HttpEntity<Void> httpEntity = new HttpEntity<>(headers);
            ResponseEntity<String> meResp = rest.exchange("https://graph.microsoft.com/v1.0/me", HttpMethod.GET, httpEntity, String.class
            );
            String userId = objectMapper.readTree(meResp.getBody()).get("id").asText();
            entity.setId(subId);
            entity.setEmail(email);
            entity.setResource(resource);
            entity.setExpirationDateTime(expirationDateTime);
            entity.setCreatedTime(LocalDateTime.now());
            entity.setUpdatedTime(LocalDateTime.now());
            entity.setUserId(userId);
            SubscriptionRepo.save(entity);
        } catch (Exception e) {
            log.error(e.getMessage());
        }
    }
}
