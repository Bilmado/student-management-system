package com.university.sms.service;

import com.university.sms.config.AppProperties;
import com.university.sms.dto.BackupInfo;
import com.university.sms.exception.BadRequestException;
import com.university.sms.exception.ResourceNotFoundException;
import org.slf4j.Logger;
import org.slf4j.LoggerFactory;
import org.springframework.core.io.Resource;
import org.springframework.core.io.UrlResource;
import org.springframework.stereotype.Service;
import org.springframework.web.multipart.MultipartFile;

import javax.sql.DataSource;
import java.io.*;
import java.net.MalformedURLException;
import java.nio.charset.StandardCharsets;
import java.nio.file.Files;
import java.nio.file.Path;
import java.nio.file.Paths;
import java.nio.file.attribute.BasicFileAttributes;
import java.sql.*;
import java.time.LocalDateTime;
import java.time.ZoneId;
import java.time.format.DateTimeFormatter;
import java.util.ArrayList;
import java.util.Comparator;
import java.util.List;
import java.util.regex.Pattern;
import java.util.stream.Stream;

/**
 * Database backup and restore written in plain JDBC, so it works the same on MySQL and H2 and needs
 * no extra tools. A backup is a .sql file of INSERT statements for every table (data only; the
 * tables themselves are created by Hibernate). Restore empties every table and replays the file.
 */
@Service
public class BackupService {

    private static final Logger log = LoggerFactory.getLogger(BackupService.class);
    private static final Pattern SAFE_NAME = Pattern.compile("^[A-Za-z0-9._-]+\\.sql$");
    private static final DateTimeFormatter STAMP = DateTimeFormatter.ofPattern("yyyyMMdd-HHmmss");

    private final DataSource dataSource;
    private final Path dir;

    public BackupService(DataSource dataSource, AppProperties props) {
        this.dataSource = dataSource;
        this.dir = Paths.get(props.getBackupDir()).toAbsolutePath().normalize();
    }

    private record Db(boolean mysql, String catalog, String schema) {
        String q(String ident) {
            return mysql ? "`" + ident + "`" : "\"" + ident + "\"";
        }
    }

    private Db describe(Connection c) throws SQLException {
        boolean mysql = c.getMetaData().getDatabaseProductName().toLowerCase().contains("mysql");
        return new Db(mysql, c.getCatalog(), mysql ? null : c.getSchema());
    }

    private List<String> tables(Connection c, Db db) throws SQLException {
        List<String> out = new ArrayList<>();
        try (ResultSet rs = c.getMetaData().getTables(db.catalog(), db.schema(), "%", new String[]{"TABLE"})) {
            while (rs.next()) out.add(rs.getString("TABLE_NAME"));
        }
        out.sort(String::compareToIgnoreCase);
        return out;
    }

    public BackupInfo createBackup() {
        try {
            Files.createDirectories(dir);
            String name = "backup-" + LocalDateTime.now().format(STAMP) + ".sql";
            Path file = dir.resolve(name);
            try (Connection c = dataSource.getConnection();
                 Writer w = Files.newBufferedWriter(file, StandardCharsets.UTF_8)) {
                Db db = describe(c);
                for (String table : tables(c, db)) {
                    dumpTable(c, db, table, w);
                }
            }
            log.info("Database backup written to {}", file);
            return info(file);
        } catch (IOException | SQLException e) {
            throw new IllegalStateException("Backup failed: " + e.getMessage(), e);
        }
    }

    private void dumpTable(Connection c, Db db, String table, Writer w) throws SQLException, IOException {
        try (Statement st = c.createStatement(); ResultSet rs = st.executeQuery("SELECT * FROM " + db.q(table))) {
            ResultSetMetaData md = rs.getMetaData();
            int n = md.getColumnCount();
            StringBuilder cols = new StringBuilder();
            for (int i = 1; i <= n; i++) cols.append(i > 1 ? ", " : "").append(db.q(md.getColumnName(i)));
            while (rs.next()) {
                StringBuilder sb = new StringBuilder("INSERT INTO ").append(db.q(table))
                        .append(" (").append(cols).append(") VALUES (");
                for (int i = 1; i <= n; i++) {
                    if (i > 1) sb.append(", ");
                    sb.append(literal(rs, i, md.getColumnType(i), db.mysql()));
                }
                w.write(sb.append(");\n").toString());
            }
        }
    }

    static String literal(ResultSet rs, int i, int type, boolean mysql) throws SQLException {
        Object v = rs.getObject(i);
        if (v == null) return "NULL";
        return switch (type) {
            case Types.BIT, Types.BOOLEAN -> rs.getBoolean(i) ? "TRUE" : "FALSE";
            case Types.TINYINT, Types.SMALLINT, Types.INTEGER, Types.BIGINT, Types.DECIMAL, Types.NUMERIC,
                 Types.REAL, Types.FLOAT, Types.DOUBLE -> v.toString();
            case Types.DATE -> quote(rs.getDate(i).toString(), mysql);
            case Types.TIME -> quote(rs.getTime(i).toString(), mysql);
            case Types.TIMESTAMP, Types.TIMESTAMP_WITH_TIMEZONE -> quote(rs.getTimestamp(i).toString(), mysql);
            default -> quote(rs.getString(i), mysql);
        };
    }

    static String quote(String s, boolean mysql) {
        String escaped = s.replace("'", "''");
        if (mysql) escaped = escaped.replace("\\", "\\\\");
        return "'" + escaped + "'";
    }

    public List<BackupInfo> list() {
        if (!Files.isDirectory(dir)) return List.of();
        try (Stream<Path> files = Files.list(dir)) {
            return files.filter(p -> p.getFileName().toString().endsWith(".sql")).map(this::info)
                    .sorted(Comparator.comparing(BackupInfo::createdAt).reversed()).toList();
        } catch (IOException e) {
            throw new UncheckedIOException(e);
        }
    }

    public Resource download(String name) {
        try {
            return new UrlResource(resolve(name).toUri());
        } catch (MalformedURLException e) {
            throw new ResourceNotFoundException("Backup '" + name + "' was not found");
        }
    }

    public void delete(String name) {
        try {
            Files.delete(resolve(name));
        } catch (IOException e) {
            throw new UncheckedIOException(e);
        }
    }

    /** Uploads a backup file, then restores it. */
    public BackupInfo restoreFromUpload(MultipartFile file) {
        if (file == null || file.isEmpty()) throw new BadRequestException("Please upload a .sql backup file");
        try {
            Files.createDirectories(dir);
            Path target = dir.resolve("uploaded-" + LocalDateTime.now().format(STAMP) + ".sql");
            file.transferTo(target);
            restore(target.getFileName().toString());
            return info(target);
        } catch (IOException e) {
            throw new UncheckedIOException(e);
        }
    }

    /** Replaces ALL data with the content of the backup. Runs in one transaction: on error nothing changes. */
    public void restore(String name) {
        Path file = resolve(name);
        try (Connection c = dataSource.getConnection()) {
            Db db = describe(c);
            List<String> statements = splitStatements(Files.readString(file, StandardCharsets.UTF_8), db.mysql());
            List<String> tables = tables(c, db);
            boolean auto = c.getAutoCommit();
            c.setAutoCommit(false);
            try (Statement st = c.createStatement()) {
                st.execute(db.mysql() ? "SET FOREIGN_KEY_CHECKS = 0" : "SET REFERENTIAL_INTEGRITY FALSE");
                for (String t : tables) st.executeUpdate("DELETE FROM " + db.q(t));
                for (String sql : statements) st.execute(sql);
                c.commit();
            } catch (SQLException e) {
                c.rollback();
                throw new BadRequestException("Restore failed, nothing was changed: " + e.getMessage());
            } finally {
                try (Statement st = c.createStatement()) {
                    st.execute(db.mysql() ? "SET FOREIGN_KEY_CHECKS = 1" : "SET REFERENTIAL_INTEGRITY TRUE");
                }
                c.setAutoCommit(auto);
            }
            if (!db.mysql()) resetH2Identities(c, db, tables);
            log.info("Database restored from {} ({} statements)", file, statements.size());
        } catch (IOException | SQLException e) {
            throw new IllegalStateException("Restore failed: " + e.getMessage(), e);
        }
    }

    /** H2 does not move its id counters after explicit inserts, so continue them after the highest id. */
    private void resetH2Identities(Connection c, Db db, List<String> tables) throws SQLException {
        try (Statement st = c.createStatement()) {
            for (String t : tables) {
                try (ResultSet rs = st.executeQuery("SELECT COALESCE(MAX(id), 0) + 1 FROM " + db.q(t))) {
                    if (rs.next()) {
                        long next = rs.getLong(1);
                        st.execute("ALTER TABLE " + db.q(t) + " ALTER COLUMN id RESTART WITH " + next);
                    }
                } catch (SQLException ignored) {
                    // table without an ID column
                }
            }
        }
    }

    /** Splits a script on ';' that are outside string literals. */
    static List<String> splitStatements(String script, boolean mysql) {
        List<String> out = new ArrayList<>();
        StringBuilder cur = new StringBuilder();
        boolean inQuote = false;
        for (int i = 0; i < script.length(); i++) {
            char ch = script.charAt(i);
            if (inQuote && mysql && ch == '\\' && i + 1 < script.length()) {
                cur.append(ch).append(script.charAt(++i));
                continue;
            }
            if (ch == '\'') inQuote = !inQuote;
            if (ch == ';' && !inQuote) {
                String s = cur.toString().trim();
                if (!s.isEmpty() && !s.startsWith("--")) out.add(s);
                cur.setLength(0);
            } else {
                cur.append(ch);
            }
        }
        String rest = cur.toString().trim();
        if (!rest.isEmpty() && !rest.startsWith("--")) out.add(rest);
        return out;
    }

    private Path resolve(String name) {
        if (name == null || !SAFE_NAME.matcher(name).matches()) {
            throw new BadRequestException("Invalid backup file name");
        }
        Path p = dir.resolve(name).normalize();
        if (!p.startsWith(dir) || !Files.exists(p)) throw new ResourceNotFoundException("Backup '" + name + "' was not found");
        return p;
    }

    private BackupInfo info(Path p) {
        try {
            BasicFileAttributes a = Files.readAttributes(p, BasicFileAttributes.class);
            return new BackupInfo(p.getFileName().toString(), a.size(),
                    LocalDateTime.ofInstant(a.lastModifiedTime().toInstant(), ZoneId.systemDefault()));
        } catch (IOException e) {
            throw new UncheckedIOException(e);
        }
    }
}
