package com.khanhpham.financetracker.config;

import jakarta.persistence.EntityManager;
import jakarta.persistence.EntityManagerFactory;
import lombok.RequiredArgsConstructor;
import lombok.extern.slf4j.Slf4j;
import org.springframework.beans.factory.ObjectProvider;
import org.springframework.boot.context.event.ApplicationReadyEvent;
import org.springframework.context.event.EventListener;
import org.springframework.stereotype.Component;

import javax.sql.DataSource;
import java.sql.Connection;
import java.sql.PreparedStatement;
import java.sql.ResultSet;

/**
 * Warms up HikariCP connections and JPA/Hibernate metadata right after startup
 * so the first user request does not pay full cold-start initialization cost.
 */
@Slf4j
@Component
@RequiredArgsConstructor
public class ApplicationStartupWarmup {

    private final ObjectProvider<DataSource> dataSourceProvider;
    private final ObjectProvider<EntityManagerFactory> entityManagerFactoryProvider;

    @EventListener(ApplicationReadyEvent.class)
    public void onApplicationReady() {
        long startNanos = System.nanoTime();
        try {
            DataSource dataSource = dataSourceProvider.getIfAvailable();
            if (dataSource != null) {
                try (Connection conn = dataSource.getConnection();
                     PreparedStatement ps = conn.prepareStatement("SELECT 1");
                     ResultSet rs = ps.executeQuery()) {
                    rs.next();
                }
            }

            EntityManagerFactory emf = entityManagerFactoryProvider.getIfAvailable();
            if (emf != null) {
                try (EntityManager em = emf.createEntityManager()) {
                    em.createQuery("SELECT COUNT(u) FROM Users u WHERE u.deletedAt IS NULL", Long.class)
                            .getSingleResult();
                }
            }

            long elapsedMs = (System.nanoTime() - startNanos) / 1_000_000;
            log.info("Application warm-up completed in {} ms", elapsedMs);
        } catch (Exception ex) {
            log.warn("Application warm-up skipped or failed: {}", ex.getMessage());
        }
    }
}
