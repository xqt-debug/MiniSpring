package edu.whu.minispring.library.notice;

import java.util.ArrayList;
import java.util.List;

/**
 * 不可修改类声明与公开方法签名的第三方模拟短信客户端。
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

    /** 仅供测试切换模拟网关可用状态，以验证返回 false 时的异常映射。 */
    public void setGatewayAvailable(boolean gatewayAvailable) {
        this.gatewayAvailable = gatewayAvailable;
    }

    public List<SentNotice> getPushedMessages() {
        return List.copyOf(pushedMessages);
    }
}
