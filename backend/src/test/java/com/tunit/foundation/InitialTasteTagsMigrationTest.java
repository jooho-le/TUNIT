package com.tunit.foundation;

import java.util.*;
import javax.sql.DataSource;
import org.flywaydb.core.Flyway;
import org.junit.jupiter.api.Test;
import org.springframework.beans.factory.annotation.Autowired;
import org.springframework.core.io.ClassPathResource;
import org.springframework.jdbc.datasource.init.ScriptUtils;
import static org.assertj.core.api.Assertions.*;

class InitialTasteTagsMigrationTest extends FoundationIntegrationTest {
    @Autowired DataSource dataSource;
    private Flyway migration(String schema, String target) {
        return Flyway.configure().dataSource(dataSource).schemas(schema).defaultSchema(schema).target(target).load();
    }
    @Test void upgradePreservesExistingTagUuidInactiveStateAndUserPreferenceAndCanRepeat() throws Exception {
        String schema="tag_upgrade_"+UUID.randomUUID().toString().replace("-","");
        try {
            migration(schema,"3").migrate();
            UUID tag=UUID.randomUUID(), user=UUID.randomUUID();
            jdbc.update("insert into "+schema+".taste_tags(id,name,type,is_active) values (?,'Rock','GENRE',false)",tag);
            jdbc.update("insert into "+schema+".users(id,email,password_hash,nickname) values (?,'seed-upgrade@example.test','test-only-hash','검증')",user);
            jdbc.update("insert into "+schema+".user_taste_tags(user_id,tag_id,weight) values (?,?,2)",user,tag);
            var flyway=migration(schema,"4"); assertThat(flyway.migrate().migrationsExecuted).isEqualTo(1);
            assertThat(jdbc.queryForObject("select id from "+schema+".taste_tags where name='Rock' and type='GENRE'",UUID.class)).isEqualTo(tag);
            assertThat(jdbc.queryForObject("select is_active from "+schema+".taste_tags where id=?",Boolean.class,tag)).isFalse();
            assertThat(jdbc.queryForObject("select weight from "+schema+".user_taste_tags where user_id=? and tag_id=?",Integer.class,user,tag)).isEqualTo(2);
            try(var connection=dataSource.getConnection()) {
                connection.setSchema(schema);
                ScriptUtils.executeSqlScript(connection,new ClassPathResource("db/migration/V4__approved_initial_taste_tags.sql"));
                connection.setSchema("public");
            }
            assertThat(jdbc.queryForObject("select count(*) from "+schema+".taste_tags",Integer.class)).isEqualTo(16);
            assertThat(jdbc.queryForObject("select count(*) from "+schema+".artist_genres",Integer.class)).isZero();
            assertThat(jdbc.queryForObject("select count(*) from "+schema+".track_genres",Integer.class)).isZero();
            assertThat(flyway.migrate().migrationsExecuted).isZero();
        } finally { jdbc.execute("drop schema if exists "+schema+" cascade"); }
    }
    @Test void freshEnvironmentsHaveIdenticalApprovedTagIdsAndEightTagsOfEachType() {
        String first="tag_fresh_"+UUID.randomUUID().toString().replace("-","");
        String second=first+"_b";
        try {
            migration(first,"4").migrate(); migration(second,"4").migrate();
            var a=jdbc.queryForList("select id,name,type,is_active from "+first+".taste_tags order by type,name");
            var b=jdbc.queryForList("select id,name,type,is_active from "+second+".taste_tags order by type,name");
            assertThat(a).hasSize(16).isEqualTo(b);
            assertThat(jdbc.queryForObject("select count(*) from "+first+".taste_tags where type='GENRE' and is_active",Integer.class)).isEqualTo(8);
            assertThat(jdbc.queryForObject("select count(*) from "+first+".taste_tags where type='MOOD' and is_active",Integer.class)).isEqualTo(8);
        } finally { jdbc.execute("drop schema if exists "+first+" cascade");jdbc.execute("drop schema if exists "+second+" cascade"); }
    }
}
