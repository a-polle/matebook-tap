package org.matebook.tap;

import java.util.Locale;

final class TagMatch {
    private TagMatch() {}

    static boolean accepts(String mime, String scheme, String host, String path) {
        return "application/vnd.huawei.handoff.ndefmsg".equalsIgnoreCase(mime) ||
                (("https".equalsIgnoreCase(scheme) || "http".equalsIgnoreCase(scheme))
                && "consumer.huawei.com".equalsIgnoreCase(host) && path != null
                && path.toLowerCase(Locale.ROOT).contains("huaweishare"));
    }
}
