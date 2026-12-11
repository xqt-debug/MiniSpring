package edu.whu.minispring.library.notice;

import java.util.Objects;

/**
 * 短信通知适配器（适配器模式）：
 * 组合不可修改的 LegacySmsClient，将其 pushText(phone, text) 适配为 NoticeSender.send()，
 * 并将返回 false 统一映射为明确的 NoticeDeliveryException。
 */
public class SmsNoticeAdapter implements NoticeSender {
    private final LegacySmsClient legacySmsClient;

    public SmsNoticeAdapter(LegacySmsClient legacySmsClient) {
        this.legacySmsClient = Objects.requireNonNull(legacySmsClient, "LegacySmsClient 不能为空");
    }

    @Override
    public void send(String recipient, String message) {
        boolean accepted = legacySmsClient.pushText(recipient, message);
        if (!accepted) {
            throw new NoticeDeliveryException("第三方短信网关发送失败，接收者: '" + recipient + "'");
        }
    }
}
