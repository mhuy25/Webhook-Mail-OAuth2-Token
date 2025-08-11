package com.example.VpBankMailOAuth2Token.service.mail;

import com.example.VpBankMailOAuth2Token.entity.RefreshToken;
import com.example.VpBankMailOAuth2Token.kafka.dto.KafkaMailMessage;
import com.example.VpBankMailOAuth2Token.kafka.producer.EventProducer;
import com.example.VpBankMailOAuth2Token.kafka.topic.KafkaTopic;
import com.example.VpBankMailOAuth2Token.repository.RefreshTokenRepository;
import lombok.RequiredArgsConstructor;
import lombok.extern.slf4j.Slf4j;
import org.springframework.beans.factory.annotation.Value;
import org.springframework.http.*;
import org.springframework.stereotype.Service;
import org.springframework.util.LinkedMultiValueMap;
import org.springframework.util.MultiValueMap;
import org.springframework.web.client.RestTemplate;

import java.time.LocalDateTime;
import java.util.Map;

@Service
@RequiredArgsConstructor
@Slf4j
public class MailService {
    @Value("${graph.client-id}")
    private String clientId;
    @Value("${graph.client-secret}")
    private String clientSecret;
    @Value("${azure.redirect-uri}")
    private String redirectUri;
    private final RefreshTokenRepository repo;
    private final EventProducer eventProducer;

    public void saveOrUpdate(String email, String accessToken, String refreshToken, int expiresIn) {
        RefreshToken entity = repo.findByMsEmail(email).orElse(new RefreshToken());
        entity.setMsEmail(email);
        entity.setMsAccessToken(accessToken);
        entity.setMsRefreshToken(refreshToken);
        entity.setMsAccessTokenExpiredTime(LocalDateTime.now().plusSeconds(expiresIn));
        repo.save(entity);
    }

    public String getValidAccessToken(String email) {
        RefreshToken token = repo.findByMsEmail(email)
                .orElseThrow(() -> new RuntimeException("User chưa đăng nhập"));
        if (token.getMsAccessTokenExpiredTime().isBefore(LocalDateTime.now().plusMinutes(2))) {
            refreshToken(token);
        }
        return token.getMsAccessToken();
    }

    // Hàm refresh token nếu access_token đã hết hạn
    public void refreshToken(RefreshToken token) {
        RestTemplate rest = new RestTemplate();
        HttpHeaders headers = new HttpHeaders();
        headers.setContentType(MediaType.APPLICATION_FORM_URLENCODED);
        MultiValueMap<String, String> map = new LinkedMultiValueMap<>();
        map.add("client_id", clientId);
        map.add("client_secret", clientSecret);
        map.add("grant_type", "refresh_token");
        map.add("refresh_token", token.getMsRefreshToken());
        map.add("redirect_uri", redirectUri);
        map.add("scope", "openid profile offline_access Mail.Read User.Read");
        HttpEntity<MultiValueMap<String, String>> req = new HttpEntity<>(map, headers);

        ResponseEntity<Map> resp = rest.postForEntity("https://login.microsoftonline.com/common/oauth2/v2.0/token", req, Map.class);
        Map<String, Object> body = resp.getBody();
        String newAccessToken = (String) body.get("access_token");
        Integer expiresIn = (Integer) body.get("expires_in");
        String newRefreshToken = (String) body.get("refresh_token");

        token.setMsAccessToken(newAccessToken);
        token.setMsAccessTokenExpiredTime(LocalDateTime.now().plusSeconds(expiresIn));
        if (newRefreshToken != null) {
            token.setMsRefreshToken(newRefreshToken);
        }
        repo.save(token);
    }

    public void SendToKafka(KafkaMailMessage message) {
        eventProducer.produceEvent(KafkaTopic.RECEIVED_EMAIL,message);
    }

    public KafkaMailMessage getMailDetail(String messageId, String accessToken) {
        RestTemplate rest = new RestTemplate();
        HttpHeaders headers = new HttpHeaders();
        headers.setBearerAuth(accessToken);
        HttpEntity<?> entity = new HttpEntity<>(headers);

        String url = "https://graph.microsoft.com/v1.0/me/messages/" + messageId;
        ResponseEntity<Map> resp = rest.exchange(url, HttpMethod.GET, entity, Map.class);

        Map<String, Object> mail = resp.getBody();
        KafkaMailMessage mc = new KafkaMailMessage();
        mc.setSubject((String) mail.get("subject"));
        mc.setContent((String) ((Map)mail.get("body")).get("content"));
        return mc;
    }

    public String resolveEmailFromResource(String resource) {
        if (resource.startsWith("/users/")) {
            String[] arr = resource.split("/");
            if (arr.length > 2) return arr[2];
        }
        return null;
    }

    public String parseUserIdFromResource(String resource) {
        if (resource != null && resource.startsWith("Users/")) {
            String[] arr = resource.split("/");
            if (arr.length >= 2) return arr[1];
        }
        return null;
    }

    public String parseMessageIdFromResource(String resource) {
        if (resource != null && resource.startsWith("Users/")) {
            String[] arr = resource.split("/");
            if (arr.length >= 4 && "Messages".equals(arr[2])) {
                return arr[3];
            }
        }
        return null;
    }
}
