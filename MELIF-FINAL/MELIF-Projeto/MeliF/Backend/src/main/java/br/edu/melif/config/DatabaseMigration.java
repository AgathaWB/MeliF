package br.edu.melif.config;

import jakarta.persistence.*;
import jakarta.persistence.metamodel.EntityType;
import lombok.RequiredArgsConstructor;
import lombok.extern.slf4j.Slf4j;
import org.springframework.boot.CommandLineRunner;
import org.springframework.core.Ordered;
import org.springframework.core.annotation.Order;
import org.springframework.jdbc.core.JdbcTemplate;
import org.springframework.stereotype.Component;

import java.lang.reflect.Field;
import java.lang.reflect.Modifier;
import java.util.*;

@Slf4j
@Component
@Order(Ordered.HIGHEST_PRECEDENCE)
@RequiredArgsConstructor
public class DatabaseMigration implements CommandLineRunner {

    private final JdbcTemplate jdbc;
    private final EntityManager em;

    @Override
    public void run(String... args) {
        try {
            String product = jdbc.execute((java.sql.Connection c) -> c.getMetaData().getDatabaseProductName());
            if (product == null || !(product.toLowerCase().contains("mysql") || product.toLowerCase().contains("mariadb"))) {
                return;
            }
        } catch (Exception e) {
            log.warn("[migração] não foi possível identificar o banco: {}", e.getMessage());
            return;
        }
        step("colunas obrigatórias antigas", this::relaxOrphanColumns);
        step("índice único de analyses.sample_code", this::dropUniqueOnSampleCode);
        step("amostras antigas (analyses.amostra)", this::migrateLegacyAmostra);
    }

    private void step(String name, Runnable r) {
        try {
            r.run();
        } catch (Exception e) {
            log.warn("[migração] falhou em '{}': {}", name, e.getMessage());
        }
    }

    // ── 1. colunas órfãs NOT NULL ──────────────────────────────────────────────

    private void relaxOrphanColumns() {
        Map<String, Set<String>> mapped = mappedColumns();
        List<Map<String, Object>> rows = jdbc.queryForList(
                "SELECT table_name AS tname, column_name AS cname, column_type AS ctype, extra AS cextra " +
                "FROM information_schema.columns " +
                "WHERE table_schema = DATABASE() AND is_nullable = 'NO' AND column_default IS NULL " +
                "AND column_key <> 'PRI'");
        for (Map<String, Object> r : rows) {
            String table = String.valueOf(r.get("tname"));
            String column = String.valueOf(r.get("cname"));
            String extra = String.valueOf(r.get("cextra")).toLowerCase();
            Set<String> known = mapped.get(table.toLowerCase());
            if (known == null || known.contains(column.toLowerCase())) continue; // tabela alheia ou coluna mapeada
            if (extra.contains("auto_increment") || extra.contains("generated")) continue;
            try {
                jdbc.execute("ALTER TABLE `" + table + "` MODIFY `" + column + "` " + r.get("ctype") + " NULL");
                log.info("[migração] {}.{} deixou de ser obrigatória (coluna antiga, não usada pelo sistema)", table, column);
            } catch (Exception e) {
                log.warn("[migração] não consegui ajustar {}.{}: {}", table, column, e.getMessage());
            }
        }
    }

    /** tabela -> colunas que as entidades JPA usam (calculado por reflexão, acompanha novas entidades/campos). */
    private Map<String, Set<String>> mappedColumns() {
        Map<String, Set<String>> result = new HashMap<>();
        for (EntityType<?> et : em.getMetamodel().getEntities()) {
            Class<?> cls = et.getJavaType();
            Table t = cls.getAnnotation(Table.class);
            String table = (t != null && !t.name().isBlank()) ? t.name() : snake(cls.getSimpleName());
            Set<String> cols = result.computeIfAbsent(table.toLowerCase(), k -> new HashSet<>());
            for (Field f : cls.getDeclaredFields()) {
                if (Modifier.isStatic(f.getModifiers()) || Modifier.isTransient(f.getModifiers())
                        || f.isAnnotationPresent(Transient.class)
                        || f.isAnnotationPresent(OneToMany.class) || f.isAnnotationPresent(ManyToMany.class)) continue;
                JoinColumn jc = f.getAnnotation(JoinColumn.class);
                Column c = f.getAnnotation(Column.class);
                String col;
                if (jc != null && !jc.name().isBlank()) col = jc.name();
                else if (f.isAnnotationPresent(ManyToOne.class) || f.isAnnotationPresent(OneToOne.class)) col = snake(f.getName()) + "_id";
                else if (c != null && !c.name().isBlank()) col = c.name();
                else col = snake(f.getName());
                cols.add(col.toLowerCase());
            }
        }
        return result;
    }

    private static String snake(String s) {
        return s.replaceAll("([a-z0-9])([A-Z])", "$1_$2").toLowerCase();
    }

    // ── 2. índice UNIQUE antigo em sample_code ─────────────────────────────────

    private void dropUniqueOnSampleCode() {
        List<String> indexes = jdbc.queryForList(
                "SELECT index_name FROM information_schema.statistics " +
                "WHERE table_schema = DATABASE() AND table_name = 'analyses' AND non_unique = 0 " +
                "AND index_name <> 'PRIMARY' GROUP BY index_name " +
                "HAVING COUNT(*) = 1 AND MAX(column_name) = 'sample_code'", String.class);
        for (String idx : indexes) {
            jdbc.execute("ALTER TABLE analyses DROP INDEX `" + idx + "`");
            log.info("[migração] índice único {} de analyses.sample_code removido", idx);
        }
    }

    // ── 3. analyses.amostra (texto) -> samples ─────────────────────────────────

    private void migrateLegacyAmostra() {
        Integer legacy = jdbc.queryForObject(
                "SELECT COUNT(*) FROM information_schema.columns " +
                "WHERE table_schema = DATABASE() AND table_name = 'analyses' AND column_name = 'amostra'",
                Integer.class);
        if (legacy == null || legacy == 0) return;

        jdbc.update(
                "INSERT INTO samples (code, species, origin, created_at) " +
                "SELECT a.amostra, MIN(a.species), MIN(a.origin), CURDATE() FROM analyses a " +
                "WHERE a.amostra IS NOT NULL AND a.amostra <> '' AND a.sample_id IS NULL " +
                "AND NOT EXISTS (SELECT 1 FROM samples s WHERE s.code = a.amostra) " +
                "GROUP BY a.amostra");
        int linked = jdbc.update(
                "UPDATE analyses a JOIN samples s ON s.code = a.amostra " +
                "SET a.sample_id = s.id " +
                "WHERE a.sample_id IS NULL AND a.amostra IS NOT NULL AND a.amostra <> ''");
        if (linked > 0) log.info("[migração] {} análise(s) ligadas às amostras cadastradas", linked);
    }
}
