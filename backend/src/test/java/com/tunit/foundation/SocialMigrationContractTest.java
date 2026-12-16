package com.tunit.foundation;
import java.nio.file.*;
import java.util.*;
import javax.sql.DataSource;
import com.tunit.social.SocialDtos;
import org.flywaydb.core.Flyway;
import org.junit.jupiter.api.Test;
import org.springframework.beans.factory.annotation.Autowired;
import static org.assertj.core.api.Assertions.*;
class SocialMigrationContractTest extends FoundationIntegrationTest {
 @Autowired DataSource source;
 @Test void v5UpgradePreservesExistingUuidsPasswordAndPreferencesAndReapplicationIsNoop(){
  String schema="social_upgrade_"+UUID.randomUUID().toString().replace("-","");
  try{
   Flyway.configure().dataSource(source).schemas(schema).defaultSchema(schema).target("4").load().migrate();UUID user=UUID.randomUUID(),artist=UUID.randomUUID();
   jdbc.update("insert into "+schema+".users(id,email,password_hash,nickname) values (?,'upgrade@example.test','existing-hash','기존')",user);
   jdbc.update("insert into "+schema+".artists(id,name,source) values (?,'existing','TEST')",artist);jdbc.update("insert into "+schema+".user_artists(user_id,artist_id) values (?,?)",user,artist);
   var migration=Flyway.configure().dataSource(source).schemas(schema).defaultSchema(schema).target("5").load();assertThat(migration.migrate().migrationsExecuted).isEqualTo(1);
   assertThat(jdbc.queryForObject("select password_hash from "+schema+".users where id=?",String.class,user)).isEqualTo("existing-hash");
   assertThat(jdbc.queryForObject("select artist_id from "+schema+".user_artists where user_id=?",UUID.class,user)).isEqualTo(artist);assertThat(migration.migrate().migrationsExecuted).isZero();
   assertThat(jdbc.queryForObject("select count(*) from information_schema.tables where table_schema=? and table_name<>'flyway_schema_history'",Integer.class,schema)).isEqualTo(22);
  }finally{jdbc.execute("drop schema if exists "+schema+" cascade");}
 }
 @Test void everySocialPublicRecordMatchesItsOpenApiProperties()throws Exception{
  var doc=mapper.readTree(Files.readString(Path.of("../contracts/backend-foundation.openapi.json")));
  for(var type:SocialDtos.class.getDeclaredClasses()) {
   var actual=Arrays.stream(type.getRecordComponents()).map(java.lang.reflect.RecordComponent::getName).toList();
   assertThat(actual).as(type.getSimpleName()).containsExactlyInAnyOrderElementsOf(doc.get("components").get("schemas").get(type.getSimpleName()).get("properties").propertyNames());
  }
 }
}
