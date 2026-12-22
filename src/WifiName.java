package io.github.hunter23912.seuwlan;

enum WifiName {
    CAMPUS, UNKNOWN, OTHER;

    static WifiName classify(String raw) {
        if (raw==null) return UNKNOWN;
        String s=raw.trim();
        if (s.length()>=2 && s.startsWith("\"") && s.endsWith("\""))
            s=s.substring(1,s.length()-1);
        if (s.isEmpty() || "<unknown ssid>".equalsIgnoreCase(s) || "0x".equals(s))
            return UNKNOWN;
        return "seu-wlan".equalsIgnoreCase(s) ? CAMPUS : OTHER;
    }
}
