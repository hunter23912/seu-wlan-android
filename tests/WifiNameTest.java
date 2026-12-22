package io.github.hunter23912.seuwlan;

public class WifiNameTest {
    static void expect(WifiName expected, String... names) {
        for (String name:names) {
            if (WifiName.classify(name)!=expected) throw new AssertionError(name);
        }
    }
    public static void main(String[] args) {
        expect(WifiName.CAMPUS,"seu-wlan","\"seu-wlan\"","SEU-WLAN","\"SEU-WLAN\"","Seu-Wlan");
        expect(WifiName.UNKNOWN,null,"","<unknown ssid>","\"<unknown ssid>\"","0x");
        expect(WifiName.OTHER,"seu-wlan-guest","guest","\"seu-wlan \"","not-seu-wlan");
        System.out.println("14 Wi-Fi name cases passed");
    }
}
