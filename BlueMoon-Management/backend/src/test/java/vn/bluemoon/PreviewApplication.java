package vn.bluemoon;

import org.springframework.boot.SpringApplication;
import org.springframework.core.io.ByteArrayResource;
import org.springframework.jdbc.datasource.init.ResourceDatabasePopulator;
import org.springframework.jdbc.core.JdbcTemplate;
import org.springframework.security.crypto.password.PasswordEncoder;
import javax.sql.DataSource;
import java.nio.file.Files;
import java.nio.file.Path;
import java.nio.charset.StandardCharsets;

/** Isolated, disposable H2 preview for manual/UI verification; never uses the MySQL database. */
public class PreviewApplication {
    public static void main(String[] args) throws Exception {
        System.setProperty("spring.datasource.url","jdbc:h2:mem:bluemoon_preview;MODE=MySQL;DATABASE_TO_UPPER=FALSE;DB_CLOSE_DELAY=-1");
        System.setProperty("spring.datasource.driver-class-name","org.h2.Driver");
        System.setProperty("spring.datasource.username","sa");
        System.setProperty("spring.datasource.password","");
        System.setProperty("spring.jpa.hibernate.ddl-auto","none");
        System.setProperty("spring.sql.init.mode","never");
        System.setProperty("server.port","18081");
        System.setProperty("app.cors.allowed-origins","http://localhost:15174,http://127.0.0.1:15174");
        var context=SpringApplication.run(BackendApplication.class,args);
        String schema=Files.readString(Path.of("../database/schema.sql"),StandardCharsets.UTF_8)
                .replaceAll("(?s)CREATE DATABASE.*?;", "")
                .replaceAll("(?im)^USE .*?;", "")
                .replaceAll("ENGINE=InnoDB DEFAULT CHARSET=utf8mb4 COLLATE=utf8mb4_unicode_ci", "");
        String data=Files.readString(Path.of("../database/seed_data.sql"),StandardCharsets.UTF_8)
                .replaceAll("(?im)^(SET NAMES|USE) .*?;", "");
        var populate=new ResourceDatabasePopulator();
        populate.setSqlScriptEncoding("UTF-8");
        populate.addScript(new ByteArrayResource(schema.getBytes(StandardCharsets.UTF_8)));
        populate.addScript(new ByteArrayResource(data.getBytes(StandardCharsets.UTF_8)));
        populate.execute(context.getBean(DataSource.class));
        var jdbc=context.getBean(JdbcTemplate.class);
        // H2 does not advance identity sequences after explicit seed IDs as MySQL does.
        for (String table : new String[]{"payments", "users"}) {
            Long next=jdbc.queryForObject("SELECT COALESCE(MAX(id),0)+1 FROM "+table,Long.class);
            jdbc.execute("ALTER TABLE "+table+" ALTER COLUMN id RESTART WITH "+next);
        }
        context.getBean(JdbcTemplate.class).update("UPDATE users SET password_hash=? WHERE username='admin'",
                context.getBean(PasswordEncoder.class).encode("Admin@123"));
        System.out.println("PREVIEW_READY: http://localhost:18081 (admin / Admin@123), disposable H2 only");
    }
}
