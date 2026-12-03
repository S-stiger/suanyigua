package com.xiaoyan.feature.auth.dto;

/** dev-mode 下返回 devCode 方便本地联调；生产环境该字段为 null。 */
public class CodeVO {

    private final boolean sent;
    private final String devCode;

    public CodeVO(boolean sent, String devCode) {
        this.sent = sent;
        this.devCode = devCode;
    }

    public boolean isSent() {
        return sent;
    }

    public String getDevCode() {
        return devCode;
    }
}
