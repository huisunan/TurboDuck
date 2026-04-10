package io.github.hsn.turboduck.flow.persistence;

import org.junit.jupiter.api.Test;
import org.springframework.beans.factory.annotation.Autowired;
import org.springframework.boot.test.context.SpringBootTest;
import org.springframework.jdbc.core.JdbcTemplate;

import static org.assertj.core.api.Assertions.assertThat;

@SpringBootTest
class FlowSchemaSmokeTests {

    @Autowired
    private JdbcTemplate jdbcTemplate;

    @Test
    void flywayCreatesFlowRuntimeTables() {
        Integer definitions = jdbcTemplate.queryForObject(
                "select count(*) from information_schema.tables where table_name = 'FLOW_DEFINITION'",
                Integer.class
        );
        Integer drafts = jdbcTemplate.queryForObject(
                "select count(*) from information_schema.tables where table_name = 'FLOW_DRAFT'",
                Integer.class
        );
        Integer versions = jdbcTemplate.queryForObject(
                "select count(*) from information_schema.tables where table_name = 'FLOW_VERSION'",
                Integer.class
        );
        Integer runtimes = jdbcTemplate.queryForObject(
                "select count(*) from information_schema.tables where table_name = 'FLOW_RUNTIME_RECORD'",
                Integer.class
        );

        assertThat(definitions).isEqualTo(1);
        assertThat(drafts).isEqualTo(1);
        assertThat(versions).isEqualTo(1);
        assertThat(runtimes).isEqualTo(1);
    }
}
