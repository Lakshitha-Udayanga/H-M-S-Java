package com.hms.config;

import org.slf4j.Logger;
import org.slf4j.LoggerFactory;

import java.io.IOException;
import java.io.InputStream;
import java.nio.file.Files;
import java.nio.file.Path;
import java.nio.file.Paths;
import java.util.Properties;

public class AppConfig {
    private static final Logger log = LoggerFactory.getLogger(AppConfig.class);
    private static final AppConfig INSTANCE = new AppConfig();

    private final Properties props = new Properties();

    private AppConfig() {
        load();
    }

    public static AppConfig getInstance() {
        return INSTANCE;
    }

    private void load() {
        try (InputStream is = getClass().getResourceAsStream("/config.properties.example")) {
            if (is != null) {
                props.load(is);
            }
        } catch (IOException ex) {
            log.warn("Could not load default config template from classpath", ex);
        }

        Path external = Paths.get("config.properties");
        if (Files.exists(external)) {
            try (InputStream fis = Files.newInputStream(external)) {
                props.load(fis);
                log.info("Loaded external configuration from {}", external.toAbsolutePath());
            } catch (IOException ex) {
                log.warn("Failed reading external config.properties; using defaults", ex);
            }
        }
    }

    public String getDbMode() {
        return props.getProperty("db.mode", "AUTO").trim().toUpperCase();
    }

    public String getMysqlUrl() {
        return props.getProperty("db.mysql.url",
                "jdbc:mysql://localhost:3306/smart_hms?createDatabaseIfNotExist=true&useSSL=false&allowPublicKeyRetrieval=true&serverTimezone=Asia/Colombo");
    }

    public String getMysqlUsername() {
        return props.getProperty("db.mysql.username", "root");
    }

    public String getMysqlPassword() {
        return props.getProperty("db.mysql.password", "");
    }

    public String getH2Url() {
        return props.getProperty("db.h2.url",
                "jdbc:h2:./data/smart_hms_db;MODE=MySQL;DATABASE_TO_LOWER=TRUE;AUTO_SERVER=TRUE");
    }

    public String getH2Username() {
        return props.getProperty("db.h2.username", "sa");
    }

    public String getH2Password() {
        return props.getProperty("db.h2.password", "");
    }

    public int getPoolMaxSize() {
        return Integer.parseInt(props.getProperty("db.pool.maxSize", "10"));
    }

    public int getPoolMinIdle() {
        return Integer.parseInt(props.getProperty("db.pool.minIdle", "2"));
    }

    public String getDefaultTheme() {
        return props.getProperty("ui.defaultTheme", "LIGHT").trim().toUpperCase();
    }
}
