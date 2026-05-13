package com.xiaoyi.inbox.config;

import io.micronaut.context.annotation.ConfigurationProperties;

@ConfigurationProperties("inbox")
public class InboxProperties {
    private boolean enabled = true;
    private final Write write = new Write();
    private final Gating gating = new Gating();

    public boolean isEnabled() {
        return enabled;
    }

    public void setEnabled(boolean enabled) {
        this.enabled = enabled;
    }

    public Write getWrite() {
        return write;
    }

    public Gating getGating() {
        return gating;
    }

    public static class Write {
        private boolean enabled = true;

        public boolean isEnabled() {
            return enabled;
        }

        public void setEnabled(boolean enabled) {
            this.enabled = enabled;
        }
    }

    public static class Gating {
        private boolean enabled = true;

        public boolean isEnabled() {
            return enabled;
        }

        public void setEnabled(boolean enabled) {
            this.enabled = enabled;
        }
    }
}
