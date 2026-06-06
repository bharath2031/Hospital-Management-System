package com.hospital.service;

import com.twilio.rest.api.v2010.account.Message;
import com.twilio.type.PhoneNumber;
import org.slf4j.Logger;
import org.slf4j.LoggerFactory;
import org.springframework.beans.factory.annotation.Value;
import org.springframework.stereotype.Service;

/**
 * SMS Service — sends text messages via Twilio.
 * Gracefully degrades when Twilio is not configured.
 */
@Service
public class SmsService {

    private static final Logger log = LoggerFactory.getLogger(SmsService.class);

    @Value("${twilio.phone-number:}")
    private String fromPhoneNumber;

    @Value("${twilio.enabled:false}")
    private boolean enabled;

    /**
     * Send an SMS message to the specified phone number.
     * If Twilio is not configured, logs the message instead.
     */
    public void sendSms(String to, String messageBody) {
        if (!enabled || fromPhoneNumber.isEmpty()) {
            log.info("📱 [SMS SIMULATION] To: {} | Message: {}", to, messageBody);
            return;
        }

        try {
            Message message = Message.creator(
                    new PhoneNumber(to),
                    new PhoneNumber(fromPhoneNumber),
                    messageBody
            ).create();

            log.info("✅ SMS sent successfully. SID: {} | To: {}", message.getSid(), to);
        } catch (Exception e) {
            log.error("❌ Failed to send SMS to {}: {}", to, e.getMessage());
            throw new RuntimeException("SMS delivery failed: " + e.getMessage());
        }
    }
}
