package com.example.resilient_api.application.config;

import com.example.resilient_api.domain.spi.CapacidadPersistencePort;
import com.example.resilient_api.infrastructure.adapters.persistenceadapter.CapacidadPersistenceAdapter;
import lombok.RequiredArgsConstructor;
import org.springframework.context.annotation.Bean;
import org.springframework.context.annotation.Configuration;
import org.springframework.r2dbc.core.DatabaseClient;
import org.springframework.transaction.ReactiveTransactionManager;
import org.springframework.r2dbc.connection.R2dbcTransactionManager;
import org.springframework.transaction.reactive.TransactionalOperator;
import io.r2dbc.spi.ConnectionFactory;

@Configuration
@RequiredArgsConstructor
public class CapacidadPersistenceConfig {

    private final DatabaseClient databaseClient;
    private final ConnectionFactory connectionFactory;

    @Bean
    public ReactiveTransactionManager reactiveTransactionManager() {
        return new R2dbcTransactionManager(connectionFactory);
    }

    @Bean
    public TransactionalOperator transactionalOperator() {
        return TransactionalOperator.create(reactiveTransactionManager());
    }

    @Bean
    public CapacidadPersistencePort capacidadPersistencePort(TransactionalOperator transactionalOperator) {
        return new CapacidadPersistenceAdapter(databaseClient, transactionalOperator);
    }
}