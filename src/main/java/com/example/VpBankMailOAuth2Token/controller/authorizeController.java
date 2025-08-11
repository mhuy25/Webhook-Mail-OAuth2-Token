package com.example.VpBankMailOAuth2Token.controller;

import com.example.VpBankMailOAuth2Token.service.mail.MailService;
import com.example.VpBankMailOAuth2Token.service.subscription.GraphSubscriptionService;
import jakarta.servlet.http.HttpServletResponse;
import lombok.RequiredArgsConstructor;
import org.springframework.beans.factory.annotation.Value;
import org.springframework.http.*;
import org.springframework.util.LinkedMultiValueMap;
import org.springframework.util.MultiValueMap;
import org.springframework.web.bind.annotation.GetMapping;
import org.springframework.web.bind.annotation.RequestMapping;
import org.springframework.web.bind.annotation.RequestParam;
import org.springframework.web.bind.annotation.RestController;
import org.springframework.web.client.RestTemplate;

import java.io.IOException;
import java.net.URLEncoder;
import java.nio.charset.StandardCharsets;
import java.util.Map;

@RestController
@RequestMapping("/oauth")
@RequiredArgsConstructor
public class authorizeController {
    @Value("${graph.client-id}")
    private String clientId;
    @Value("${graph.client-secret}")
    private String clientSecret;
    @Value("${azure.redirect-uri}")
    private String redirectUri;
    private final MailService mailService;
    private final GraphSubscriptionService graphSubscriptionService;

    // Đường dẫn này user truy cập để login
    @GetMapping("/login")
    public void login(HttpServletResponse response) throws IOException {
        String scope = URLEncoder.encode("openid profile offline_access email User.Read Mail.Read", StandardCharsets.UTF_8);
        String url = "https://login.microsoftonline.com/common/oauth2/v2.0/authorize" +
                "?client_id=" + clientId +
                "&response_type=code" +
                "&redirect_uri=" + URLEncoder.encode(redirectUri, StandardCharsets.UTF_8) +
                "&scope=" + scope +
                "&response_mode=query" +
                "&state=xyz";
        response.sendRedirect(url);
    }

    // Đường dẫn nhận mã callback
    @GetMapping("/callback")
    public ResponseEntity<?> callback(@RequestParam String code, @RequestParam(required = false) String state) {
        // Gọi tới token endpoint để đổi code lấy token
        RestTemplate rest = new RestTemplate();
        HttpHeaders headers = new HttpHeaders();
        headers.setContentType(MediaType.APPLICATION_FORM_URLENCODED);
        MultiValueMap<String, String> map = new LinkedMultiValueMap<>();
        map.add("client_id", clientId);
        map.add("scope", "openid profile offline_access email User.Read Mail.Read");
        map.add("code", code);
        map.add("redirect_uri", redirectUri);
        map.add("grant_type", "authorization_code");
        map.add("client_secret", clientSecret);
        HttpEntity<MultiValueMap<String, String>> req = new HttpEntity<>(map, headers);

        ResponseEntity<Map> resp = rest.postForEntity("https://login.microsoftonline.com/common/oauth2/v2.0/token", req, Map.class);
        Map<String, Object> body = resp.getBody();
        String accessToken = (String) body.get("access_token");
        System.out.println("Access token: " + accessToken);
        String refreshToken = (String) body.get("refresh_token");
        Integer expiresIn = (Integer) body.get("expires_in");

        // Gọi Microsoft Graph API để lấy userId/email
        HttpHeaders h2 = new HttpHeaders();
        h2.setBearerAuth(accessToken);
        ResponseEntity<Map> graphResp = rest.exchange("https://graph.microsoft.com/v1.0/me", HttpMethod.GET, new HttpEntity<>(h2), Map.class);
        String email = (String) graphResp.getBody().get("userPrincipalName"); // hoặc "mail"

        // Lưu vào PostgreSQL
        mailService.saveOrUpdate(email, accessToken, refreshToken, expiresIn);

        // Subscribe lấy mail
        graphSubscriptionService.createMailSubscription(email);

        return ResponseEntity.ok("Đăng nhập thành công! Bạn có thể đóng tab này.");
    }
}
