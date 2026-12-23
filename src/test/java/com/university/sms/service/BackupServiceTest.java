package com.university.sms.service;

import org.junit.jupiter.api.Test;

import static org.assertj.core.api.Assertions.assertThat;

class BackupServiceTest {

    @Test
    void splitsOnSemicolonsOutsideQuotes() {
        String script = "INSERT INTO t VALUES ('a;b', 1);\nINSERT INTO t VALUES ('it''s', 2);\n";
        assertThat(BackupService.splitStatements(script, false))
                .containsExactly("INSERT INTO t VALUES ('a;b', 1)", "INSERT INTO t VALUES ('it''s', 2)");
    }

    @Test
    void mysqlBackslashEscapesAreRespected() {
        String script = "INSERT INTO t VALUES ('c:\\\\x\\';y');";
        assertThat(BackupService.splitStatements(script, true)).hasSize(1);
    }

    @Test
    void quoteEscapesForEachDatabase() {
        assertThat(BackupService.quote("O'Neil\\", false)).isEqualTo("'O''Neil\\'");
        assertThat(BackupService.quote("O'Neil\\", true)).isEqualTo("'O''Neil\\\\'");
    }
}
