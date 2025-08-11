package com.example.VpBankMailOAuth2Token.mongo.mail;

import lombok.AllArgsConstructor;
import lombok.Data;
import lombok.NoArgsConstructor;
import org.springframework.data.annotation.Id;
import org.springframework.data.mongodb.core.mapping.Document;

import java.time.LocalDateTime;

@Document("mail_logs")
@Data
@NoArgsConstructor
@AllArgsConstructor
public class MailLog {
    @Id
    private String id;
    private String content;
    private LocalDateTime timestamp;
}
