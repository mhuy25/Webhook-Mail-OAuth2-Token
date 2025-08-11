package com.example.VpBankMailOAuth2Token.controller;

import com.example.VpBankMailOAuth2Token.dto.request.APIRequest;
import com.example.VpBankMailOAuth2Token.entity.OutLookSubscription;
import com.example.VpBankMailOAuth2Token.kafka.dto.KafkaMailMessage;
import com.example.VpBankMailOAuth2Token.repository.OutLookSubscriptionRepository;
import com.example.VpBankMailOAuth2Token.service.mail.MailService;
import jakarta.servlet.http.HttpServletRequest;
import jakarta.servlet.http.HttpServletResponse;
import lombok.RequiredArgsConstructor;
import lombok.extern.slf4j.Slf4j;
import org.springframework.web.bind.annotation.*;

import java.io.IOException;

@Slf4j
@RestController
@RequiredArgsConstructor
@RequestMapping("/api/webhook")
public class WebhookController {
    private final OutLookSubscriptionRepository subscriptionRepo;
    private final MailService mailService;

    @PostMapping(value = "/outlook", params = "validationToken")
    public void onOutlookWebhook(HttpServletRequest request,
                                 HttpServletResponse response) throws IOException {
        String validationToken = request.getParameter("validationToken");
        if (validationToken != null) {
            response.setStatus(200);
            response.setContentType("text/plain; charset=utf-8");
            response.getWriter().write(validationToken);
            response.getWriter().flush();
            return;
        }
        response.setStatus(200);
    }

    @PostMapping("/outlook")
    public void onNotification(@RequestBody APIRequest notification, HttpServletResponse response) throws IOException {
        response.setStatus(200);
        try {
            if (notification != null && notification.getValue() != null) {
                for (APIRequest.NotificationValue notif : notification.getValue()) {
                    String userId = mailService.parseUserIdFromResource(notif.getResource());
                    String email = subscriptionRepo.findByUserId(userId)
                            .map(OutLookSubscription::getEmail)
                            .orElse(mailService.resolveEmailFromResource(notif.getResource()));
                    String messageId = mailService.parseMessageIdFromResource(notif.getResource());
                    String accessToken = mailService.getValidAccessToken(email);
                    KafkaMailMessage content = mailService.getMailDetail(messageId, accessToken);

                    mailService.SendToKafka(content);
                }
            }
        } catch (Exception e) {
            log.error("Webhook xử lý lỗi: ", e);
        }
    }
}

