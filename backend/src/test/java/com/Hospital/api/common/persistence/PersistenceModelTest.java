package com.Hospital.api.common.persistence;

import jakarta.persistence.Entity;
import org.hibernate.SessionFactory;
import org.hibernate.boot.MetadataSources;
import org.hibernate.boot.registry.StandardServiceRegistry;
import org.hibernate.boot.registry.StandardServiceRegistryBuilder;
import org.hibernate.boot.model.naming.CamelCaseToUnderscoresNamingStrategy;
import org.hibernate.boot.model.naming.ImplicitNamingStrategy;
import org.hibernate.boot.spi.MetadataImplementor;
import org.junit.jupiter.api.AfterAll;
import org.junit.jupiter.api.BeforeAll;
import org.junit.jupiter.api.Test;
import org.springframework.boot.hibernate.SpringImplicitNamingStrategy;
import org.springframework.context.annotation.ClassPathScanningCandidateComponentProvider;
import org.springframework.core.type.filter.AnnotationTypeFilter;

import org.springframework.data.jpa.repository.Query;

import java.io.File;
import java.nio.file.Files;
import java.util.regex.Matcher;
import java.util.regex.Pattern;

import static org.junit.jupiter.api.Assertions.assertTrue;

/** Builds the real DDL from the entities (no database) and checks the declared indexes exist. */
class PersistenceModelTest {

    private static String ddl;
    private static SessionFactory sessionFactory;

    @BeforeAll
    static void generateDdl() throws Exception {
        File file = File.createTempFile("schema", ".sql");
        file.deleteOnExit();
        StandardServiceRegistry registry = new StandardServiceRegistryBuilder()
                .applySetting("jakarta.persistence.schema-generation.scripts.action", "create")
                .applySetting("jakarta.persistence.schema-generation.scripts.create-target", file.getAbsolutePath())
                .applySetting("jakarta.persistence.schema-generation.database.action", "none")
                .applySetting("hibernate.dialect", "org.hibernate.dialect.PostgreSQLDialect")
                .applySetting("hibernate.boot.allow_jdbc_metadata_access", "false")
                .build();
        MetadataSources sources = new MetadataSources(registry);
        ClassPathScanningCandidateComponentProvider scanner =
                new ClassPathScanningCandidateComponentProvider(false);
        scanner.addIncludeFilter(new AnnotationTypeFilter(Entity.class));
        scanner.findCandidateComponents("com.Hospital.api")
                .forEach(bd -> {
                    try {
                        sources.addAnnotatedClass(Class.forName(bd.getBeanClassName()));
                    } catch (ClassNotFoundException e) {
                        throw new IllegalStateException(e);
                    }
                });
        MetadataImplementor metadata = (MetadataImplementor) sources.getMetadataBuilder()
                .applyPhysicalNamingStrategy(new CamelCaseToUnderscoresNamingStrategy())
                .applyImplicitNamingStrategy(new SpringImplicitNamingStrategy())
                .build();

        sessionFactory = metadata.buildSessionFactory();
        ddl = Files.readString(file.toPath());
    }

    private static final Pattern INDEX = Pattern.compile("create index (\\w+) on (\\w+) \\(([^)]*)\\)");

    private static boolean hasIndex(String table, String columns) {
        Matcher m = INDEX.matcher(ddl);
        while (m.find()) {
            if (m.group(2).equals(table) && m.group(3).replace(" ", "").equals(columns.replace(" ", ""))) {
                return true;
            }
        }
        return false;
    }

    /** Hibernate does not check columnList against the table, so a wrong column name would only fail on Supabase. */
    @Test
    void everyIndexUsesAnExistingColumn() {
        Matcher m = INDEX.matcher(ddl);
        int count = 0;
        while (m.find()) {
            count++;
            Matcher table = Pattern.compile("create table " + m.group(2) + " \\((.*?)\\);").matcher(ddl);
            assertTrue(table.find(), "no table " + m.group(2));
            for (String column : m.group(3).split(",")) {
                assertTrue(Pattern.compile("[(, ]" + column.trim() + " ").matcher(table.group(1)).find()
                                || table.group(1).startsWith(column.trim() + " "),
                        "index " + m.group(1) + " uses unknown column " + column.trim());
            }
        }
        assertTrue(count >= 30, "expected the declared indexes, found " + count);
    }

    @Test
    void searchColumnsAreIndexed() {
        assertTrue(hasIndex("patient", "full_name_search"));
        assertTrue(hasIndex("patient_profile", "full_name_search"));
        assertTrue(hasIndex("staff", "full_name_search"));
    }

    @Test
    void foreignKeysOfHotTablesAreIndexed() {
        assertTrue(hasIndex("booking", "patient_profile_patient_profile_id"));
        assertTrue(hasIndex("booking", "time_slot_time_slot_id"));
        assertTrue(hasIndex("time_slot", "doctor_schedule_doctor_schedule_id"));
        assertTrue(hasIndex("patient_profile", "account_user_id"));
        assertTrue(hasIndex("medical_examination_record", "patient_profile_patient_profile_id"));
        assertTrue(hasIndex("transactions", "account_user_id"));
        assertTrue(hasIndex("medical_test", "medical_examination_record_medical_examination_record_id"));
        assertTrue(hasIndex("hospital_admission", "patient_profile_patient_profile_id"));
    }

    @AfterAll
    static void closeFactory() {
        sessionFactory.close();
    }

    /** Every non-native @Query must parse and resolve against the entity model (no database needed). */
    @Test
    void allRepositoryQueriesAreValidHql() throws Exception {
        ClassPathScanningCandidateComponentProvider scanner = new ClassPathScanningCandidateComponentProvider(false) {
            @Override
            protected boolean isCandidateComponent(
                    org.springframework.beans.factory.annotation.AnnotatedBeanDefinition beanDefinition) {
                return beanDefinition.getMetadata().isInterface();
            }
        };
        scanner.addIncludeFilter((reader, factory) -> reader.getClassMetadata().isInterface()
                && reader.getClassMetadata().getInterfaceNames().length > 0
                && reader.getClassMetadata().getClassName().endsWith("Repository"));
        int checked = 0;
        try (var session = sessionFactory.openSession()) {
            for (var bd : scanner.findCandidateComponents("com.Hospital.api")) {
                for (var method : Class.forName(bd.getBeanClassName()).getDeclaredMethods()) {
                    Query query = method.getAnnotation(Query.class);
                    if (query == null || query.nativeQuery()) {
                        continue;
                    }
                    String hql = query.value().replaceAll("%:(\\w+)%", ":$1");
                    try {
                        if (method.isAnnotationPresent(org.springframework.data.jpa.repository.Modifying.class)) {
                            session.createMutationQuery(hql);
                        } else {
                            session.createQuery(hql, Object.class);
                        }
                    } catch (RuntimeException e) {
                        throw new AssertionError(method.getDeclaringClass().getSimpleName() + "."
                                + method.getName() + ": " + e.getMessage(), e);
                    }
                    checked++;
                }
            }
        }
        assertTrue(checked > 20, "expected to check the repository queries, checked " + checked);
    }

    /** Every @EntityGraph path must walk real attributes, or the repository fails on first call. */
    @Test
    void entityGraphPathsExist() throws Exception {
        ClassPathScanningCandidateComponentProvider scanner = new ClassPathScanningCandidateComponentProvider(false) {
            @Override
            protected boolean isCandidateComponent(
                    org.springframework.beans.factory.annotation.AnnotatedBeanDefinition beanDefinition) {
                return beanDefinition.getMetadata().isInterface();
            }
        };
        scanner.addIncludeFilter((reader, factory) -> reader.getClassMetadata().getClassName().endsWith("Repository"));
        int checked = 0;
        for (var bd : scanner.findCandidateComponents("com.Hospital.api")) {
            Class<?> repository = Class.forName(bd.getBeanClassName());
            Class<?> domain = org.springframework.core.ResolvableType.forClass(repository)
                    .as(org.springframework.data.jpa.repository.JpaRepository.class).getGeneric(0).resolve();
            for (var method : repository.getDeclaredMethods()) {
                var graph = method.getAnnotation(org.springframework.data.jpa.repository.EntityGraph.class);
                if (graph == null) {
                    continue;
                }
                for (String path : graph.attributePaths()) {
                    Class<?> current = domain;
                    for (String segment : path.split("\\.")) {
                        var attribute = sessionFactory.getMetamodel().entity(current).getAttribute(segment);
                        current = attribute.getJavaType();
                    }
                    checked++;
                }
            }
        }
        assertTrue(checked >= 10, "expected to check entity graph paths, checked " + checked);
    }

    /** Sessions are stored as text; the repository must order them by enum position, not alphabetically. */
    @Test
    void scheduleSessionOrderFollowsEnumOrder() {
        String order = com.Hospital.api.modules.schedule.repository.DoctorScheduleRepository.SESSION_ORDER;
        var sessions = com.Hospital.api.modules.schedule.constant.ScheduleSession.values();
        for (int i = 0; i < sessions.length - 1; i++) {
            assertTrue(order.indexOf("." + sessions[i].name() + " THEN " + i) >= 0,
                    sessions[i] + " must map to " + i);
        }
        assertTrue(order.contains("ELSE " + (sessions.length - 1)));
    }
}
