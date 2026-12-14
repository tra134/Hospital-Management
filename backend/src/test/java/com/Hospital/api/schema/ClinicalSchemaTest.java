package com.Hospital.api.schema;

import jakarta.persistence.Entity;
import org.hibernate.boot.Metadata;
import org.hibernate.boot.MetadataSources;
import org.hibernate.boot.registry.StandardServiceRegistry;
import org.hibernate.boot.registry.StandardServiceRegistryBuilder;
import org.junit.jupiter.api.DisplayName;
import org.junit.jupiter.api.Test;
import org.springframework.beans.factory.config.BeanDefinition;
import org.hibernate.boot.model.naming.CamelCaseToUnderscoresNamingStrategy;
import org.springframework.boot.hibernate.SpringImplicitNamingStrategy;
import org.springframework.context.annotation.ClassPathScanningCandidateComponentProvider;
import org.springframework.core.type.filter.AnnotationTypeFilter;

import java.io.File;
import java.nio.file.Files;
import java.util.Locale;

import static org.assertj.core.api.Assertions.assertThat;

/**
 * Builds the Hibernate mapping of every entity without a database and prints the DDL it would create.
 * It catches mapping mistakes (a bad column name in a unique constraint or index fails here, not at
 * start-up) and pins the real column names of the new constraints.
 */
class ClinicalSchemaTest {

    private String ddl() throws Exception {
        File script = File.createTempFile("schema", ".sql");
        script.deleteOnExit();
        StandardServiceRegistry registry = new StandardServiceRegistryBuilder()
                .applySetting("hibernate.dialect", "org.hibernate.dialect.PostgreSQLDialect")
                .applySetting("hibernate.boot.allow_jdbc_metadata_access", "false")
                .applySetting("hibernate.temp.use_jdbc_metadata_defaults", "false")
                .applySetting("hibernate.physical_naming_strategy", CamelCaseToUnderscoresNamingStrategy.class.getName())
                .applySetting("hibernate.implicit_naming_strategy", SpringImplicitNamingStrategy.class.getName())
                .applySetting("jakarta.persistence.schema-generation.scripts.action", "create")
                .applySetting("jakarta.persistence.schema-generation.scripts.create-target", script.getAbsolutePath())
                .build();
        MetadataSources sources = new MetadataSources(registry);
        ClassPathScanningCandidateComponentProvider scanner = new ClassPathScanningCandidateComponentProvider(false);
        scanner.addIncludeFilter(new AnnotationTypeFilter(Entity.class));
        for (BeanDefinition definition : scanner.findCandidateComponents("com.Hospital.api")) {
            sources.addAnnotatedClassName(definition.getBeanClassName());
        }
        Metadata metadata = sources.buildMetadata();

        metadata.buildSessionFactory().close();
        return Files.readString(script.toPath()).toLowerCase(Locale.ROOT);
    }

    @Test
    @DisplayName("hospitalization_detail gets a unique key on the admission column it really has and the date")
    void hospitalizationDetailUnique() throws Exception {
        String ddl = ddl();

        // The join column is named after the property and the key it points to; a guessed name such as
        // hospital_admission_id would not exist and the constraint would silently never be created.
        assertThat(ddl).contains("hospital_admission_hospital_admission_id uuid");
        assertThat(ddl).contains("constraint uk_hospitalization_detail_admission_date unique "
                + "(hospital_admission_hospital_admission_id, hospitalization_date)");
    }

    @Test
    @DisplayName("The new tables map, and their unique keys and index use real column names")
    void newTables() throws Exception {
        String ddl = ddl();

        assertThat(ddl).contains("create table department_transfer (");
        assertThat(ddl).contains("create table staff_notification (");
        assertThat(ddl).contains("create table follow_up_reminder (");
        assertThat(ddl).contains("constraint uk_follow_up_reminder_source unique (source_type, source_id)");
        assertThat(ddl).contains("create index idx_staff_notification_recipient on staff_notification "
                + "(recipient_staff_id, is_read, created_at)");
    }

    @Test
    @DisplayName("Free text that doctors type is not squeezed into 255 characters")
    void longTextColumns() throws Exception {
        String ddl = ddl();

        assertThat(ddl).containsPattern("create table department_transfer \\([^;]*reason varchar\\(1000\\)");
        assertThat(ddl).containsPattern("create table department_transfer \\([^;]*reject_reason varchar\\(1000\\)");
        assertThat(ddl).containsPattern("create table staff_notification \\([^;]*content varchar\\(1000\\)");
    }
}
