package chat;

import java.nio.charset.StandardCharsets;
import java.util.Base64;

public final class Protocol {
    private Protocol() {}

    public static String enc(String value) {
        if (value == null) value = "";
        return Base64.getEncoder().encodeToString(value.getBytes(StandardCharsets.UTF_8));
    }

    public static String dec(String value) {
        return new String(Base64.getDecoder().decode(value), StandardCharsets.UTF_8);
    }

    public static String line(String... parts) {
        StringBuilder b = new StringBuilder();
        for (int i = 0; i < parts.length; i++) {
            if (i > 0) b.append('\t');
            b.append(enc(parts[i]));
        }
        return b.toString();
    }

    public static String[] parse(String line) {
        String[] raw = line.split("\\t", -1);
        String[] result = new String[raw.length];
        for (int i = 0; i < raw.length; i++) result[i] = dec(raw[i]);
        return result;
    }
}
