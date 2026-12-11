package edu.whu.minispring.library.notice;

import java.util.Objects;

/**
 * GoF Adapter adapting incompatible LegacySmsClient.pushText(phone, text)
 * to the library NoticeSender.send(recipient, message) interface.
 */
public class SmsNoticeAdapter implements NoticeSender {
    private final LegacySmsClient legacySmsClient;

    public SmsNoticeAdapter(LegacySmsClient legacySmsClient) {
        this.legacySmsClient = Objects.requireNonNull(legacySmsClient, "legacySmsClient must not be null");
    }

    @Override
    public void send(String recipient, String message) {
        boolean accepted = legacySmsClient.pushText(recipient, message);
        if (!accepted) {
            throw new NoticeDeliveryException(
                    "LegacySmsClient failed to deliver SMS to recipient '" + recipient + "'");
        }
    }
}
