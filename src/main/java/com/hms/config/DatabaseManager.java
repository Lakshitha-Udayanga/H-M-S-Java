package com.hms.config;

import com.hms.model.HmsException;
import com.zaxxer.hikari.HikariConfig;
import com.zaxxer.hikari.HikariDataSource;
import org.slf4j.Logger;
import org.slf4j.LoggerFactory;

import java.sql.Connection;
import java.sql.SQLException;

public final class DatabaseManager {
    private static final Logger log = LoggerFactory.getLogger(DatabaseManager.class);
    private static volatile HikariDataSource dataSource;
    private static volatile boolean mysqlActive;
    private static volatile String activeDatabaseLabel = "Not Connected";

    private DatabaseManager() {}

    @FunctionalInterface
    public interface TransactionWork<T> {
        T execute(Connection conn) throws SQLException;
    }

    public static synchronized void initialize() {
        if (dataSource != null && !dataSource.isClosed()) {
            return;
        }
        AppConfig cfg = AppConfig.getInstance();
        String mode = cfg.getDbMode();

        if ("MYSQL".equals(mode)) {
            connectMysql(cfg);
        } else if ("H2".equals(mode)) {
            connectH2(cfg.getH2Url(), cfg.getH2Username(), cfg.getH2Password());
        } else {
            // AUTO mode: try MySQL first, fall back to embedded H2 cleanly
            try {
                connectMysql(cfg);
            } catch (Exception ex) {
                log.warn("MySQL unavailable ({}). Falling back to embedded H2 MySQL-compatible database.", ex.getMessage());
                connectH2(cfg.getH2Url(), cfg.getH2Username(), cfg.getH2Password());
            }
        }
        DatabaseInitializer.initializeSchemaAndSeed();
    }

    public static synchronized void initializeForTest(String h2JdbcUrl) {
        shutdown();
        connectH2(h2JdbcUrl, "sa", "");
        DatabaseInitializer.initializeSchemaAndSeed();
    }

    private static void connectMysql(AppConfig cfg) {
        HikariConfig hc = new HikariConfig();
        hc.setJdbcUrl(cfg.getMysqlUrl());
        hc.setUsername(cfg.getMysqlUsername());
        hc.setPassword(cfg.getMysqlPassword());
        hc.setMaximumPoolSize(cfg.getPoolMaxSize());
        hc.setMinimumIdle(cfg.getPoolMinIdle());
        hc.setConnectionTimeout(2500);
        hc.setPoolName("SmartHMS-MySQL-Pool");
        dataSource = new HikariDataSource(hc);
        mysqlActive = true;
        activeDatabaseLabel = "MySQL 8 (Connected)";
        log.info("Connected to MySQL 8 database successfully.");
    }

    private static void connectH2(String url, String user, String pass) {
        HikariConfig hc = new HikariConfig();
        hc.setJdbcUrl(url);
        hc.setUsername(user);
        hc.setPassword(pass);
        hc.setDriverClassName("org.h2.Driver");
        hc.setMaximumPoolSize(10);
        hc.setMinimumIdle(2);
        hc.setPoolName("SmartHMS-H2-Pool");
        dataSource = new HikariDataSource(hc);
        mysqlActive = false;
        activeDatabaseLabel = "H2 Embedded (MySQL Mode)";
        log.info("Connected to H2 embedded database ({}).", url);
    }

    public static Connection getConnection() throws SQLException {
        if (dataSource == null || dataSource.isClosed()) {
            initialize();
        }
        return dataSource.getConnection();
    }

    public static <T> T executeInTransaction(TransactionWork<T> work) {
        try (Connection conn = getConnection()) {
            boolean previousAutoCommit = conn.getAutoCommit();
            conn.setAutoCommit(false);
            try {
                T result = work.execute(conn);
                conn.commit();
                return result;
            } catch (Exception ex) {
                try {
                    conn.rollback();
                } catch (SQLException rollbackEx) {
                    log.error("Transaction rollback failed", rollbackEx);
                }
                if (ex instanceof HmsException) {
                    throw (HmsException) ex;
                }
                throw new HmsException("Database transaction failed: " + ex.getMessage(), ex);
            } finally {
                try {
                    conn.setAutoCommit(previousAutoCommit);
                } catch (SQLException ignored) {}
            }
        } catch (SQLException ex) {
            throw new HmsException("Database connection error: " + ex.getMessage(), ex);
        }
    }

    public static boolean isMysqlActive() {
        return mysqlActive;
    }

    public static String getActiveDatabaseLabel() {
        return activeDatabaseLabel;
    }

    public static synchronized void shutdown() {
        if (dataSource != null && !dataSource.isClosed()) {
            dataSource.close();
        }
        dataSource = null;
    }
}
