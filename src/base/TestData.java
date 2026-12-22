package base;

import java.util.UUID;

/** Non-secret defaults and per-run disposable credentials. */
public final class TestData {
    private TestData() { }

    public static String setting(String name, String fallback) {
        String value = System.getenv(name);
        return value == null || value.isBlank() ? fallback : value;
    }

    public static final String BASE_URL = setting("QA_BASE_URL", "http://localhost:3000")
            .replaceAll("/+$", "");
    public static final String PROPERTY_TITLE = setting("QA_PROPERTY_TITLE", "QA Authorization Test");
    public static final String PROPERTY_LOCATION = setting("QA_PROPERTY_LOCATION", "Amman");

    public static String uniqueEmail() {
        return "qa010-" + UUID.randomUUID() + "@example.com";
    }

    public static String freshPassword() {
        return "Qa!" + UUID.randomUUID();
    }

    public static final class Account {
        public final String email;
        public final String password;
        public final String role;

        public Account(String email, String password, String role) {
            this.email = email;
            this.password = password;
            this.role = role;
        }

        @Override
        public String toString() {
            return "Account(role=" + role + ", credentials=redacted)";
        }
    }
}
