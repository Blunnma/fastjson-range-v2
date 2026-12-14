package com.vuln.session;

/** 一条验证证据。 */
public class Evidence {
    public String t;
    public String channel;
    public String data;

    public Evidence() {
    }

    public Evidence(String t, String channel, String data) {
        this.t = t;
        this.channel = channel;
        this.data = data;
    }
}
