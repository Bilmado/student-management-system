package com.university.sms.config;

import lombok.Getter;
import lombok.Setter;
import org.springframework.boot.context.properties.ConfigurationProperties;
import org.springframework.stereotype.Component;

/** All custom settings under "app." in application.properties, in one typed object. */
@Component
@ConfigurationProperties(prefix = "app")
@Getter
@Setter
public class AppProperties {

    private Jwt jwt = new Jwt();
    private Attendance attendance = new Attendance();
    private Risk risk = new Risk();
    private Mail mail = new Mail();
    private Seed seed = new Seed();
    /** Folder where assignment uploads are stored. */
    private String uploadDir = "uploads";
    /** Folder where database backups are written. */
    private String backupDir = "backups";

    @Getter
    @Setter
    public static class Jwt {
        /** Base64 encoded key, at least 32 bytes. Override with the JWT_SECRET environment variable. */
        private String secret;
        private long expirationMs = 86_400_000L;
    }

    @Getter
    @Setter
    public static class Attendance {
        /** Alert when attendance falls below this percentage. */
        private double threshold = 75.0;
        /** Do not alert until a student has at least this many attendance records. */
        private int minRecords = 4;
    }

    @Getter
    @Setter
    public static class Risk {
        private double gpaThreshold = 2.0;
        private double failScore = 60.0;
    }

    @Getter
    @Setter
    public static class Mail {
        /** When false, emails are only written to the log. */
        private boolean enabled = false;
        private String from = "no-reply@school.local";
    }

    @Getter
    @Setter
    public static class Seed {
        /** Insert sample data on first start (only when the users table is empty). */
        private boolean enabled = true;
    }
}
