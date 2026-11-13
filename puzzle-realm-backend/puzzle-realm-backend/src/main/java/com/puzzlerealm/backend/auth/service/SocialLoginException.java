package com.puzzlerealm.backend.auth.service;

/** A social sign-in that must be refused. The {@code code} is a safe, fixed token shown to the client. */
public class SocialLoginException extends RuntimeException {
    public enum Reason {
        /** The provider returned no e-mail address. */
        EMAIL_UNAVAILABLE("email_unavailable"),
        /** The provider does not vouch for the e-mail address. */
        EMAIL_UNVERIFIED("email_unverified"),
        /** A password account already uses this e-mail; linking silently would allow account pre-hijacking. */
        EMAIL_IN_USE("email_in_use"),
        ACCOUNT_DISABLED("account_disabled");

        private final String code;

        Reason(String code) {
            this.code = code;
        }

        public String code() {
            return code;
        }
    }

    private final Reason reason;

    public SocialLoginException(Reason reason) {
        super(reason.name());
        this.reason = reason;
    }

    public Reason reason() {
        return reason;
    }
}
