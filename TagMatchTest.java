package org.matebook.tap;

public final class TagMatchTest {
    private static void check(boolean ok) {
        if (!ok) throw new AssertionError("Unexpected NFC match");
    }

    public static void main(String[] args) {
        String host = "consumer.huawei.com";
        String path = "/support/HuaweiShare/";
        check(TagMatch.accepts("application/vnd.huawei.handoff.ndefmsg", null, null, null));
        check(TagMatch.accepts(null, "https", host, path));
        check(TagMatch.accepts(null, "HTTP", "CONSUMER.HUAWEI.COM", path));
        check(!TagMatch.accepts(null, null, null, null));
        check(!TagMatch.accepts("text/plain", "https", host, null));
        check(!TagMatch.accepts(null, "https", host + ".invalid", path));
        check(!TagMatch.accepts(null, "https", host, "/unrelated"));
        check(!TagMatch.accepts(null, "file", host, path));
        System.out.println("All eight NFC recognition cases passed.");
    }
}
