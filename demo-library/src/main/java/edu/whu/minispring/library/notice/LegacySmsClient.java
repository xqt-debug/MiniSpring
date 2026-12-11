package edu.whu.minispring.library.notice;

import java.util.ArrayList;
import java.util.Collections;
import java.util.List;

/**
 * Third-party simulated SMS client whose class declaration and public pushText signature
 * must remain unchanged.
 */
public final class LegacySmsClient {
    private final List<SentNotice> pushedMessages = new ArrayList<>();
    private boolean gatewayAvailable = true;

    public LegacySmsClient() {
    }

    public boolean pushText(String phone, String text) {
        // 模拟短信网关并记录调用；不接入真实网络
        pushedMessages.add(new SentNotice("LEGACY_SMS", phone, text));
        return gatewayAvailable;
    }

    public void setGatewayAvailable(boolean gatewayAvailable) {
        this.gatewayAvailable = gatewayAvailable;
    }

    public List<SentNotice> getPushedMessages() {
        return Collections.unmodifiableList(new ArrayList<>(pushedMessages));
    }
}
