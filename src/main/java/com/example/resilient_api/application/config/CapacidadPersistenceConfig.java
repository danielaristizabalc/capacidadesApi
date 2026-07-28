package com.example.resilient_api.application.config;

import com.example.resilient_api.domain.spi.CapacidadReaderPort;
import com.example.resilient_api.domain.spi.CapacidadWriterPort;
import com.example.resilient_api.infrastructure.adapters.persistenceadapter.CapacidadReaderAdapter;
import com.example.resilient_api.infrastructure.adapters.persistenceadapter.CapacidadWriterAdapter;
import lombok.RequiredArgsConstructor;
import org.springframework.context.annotation.Bean;
import org.springframework.context.annotation.Configuration;
import org.springframework.r2dbc.core.DatabaseClient;
import org.springframework.transaction.ReactiveTransactionManager;
import org.springframework.r2dbc.connection.R2dbcTransactionManager;
import org.springframework.transaction.reactive.TransactionalOperator;
import io.r2dbc.spi.ConnectionFactory;

/**
 * Configuración de beans de persistencia para Capacidades.
 * Separa los adaptadores de lectura y escritura siguiendo el principio CQRS.
 */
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
    public CapacidadWriterPort capacidadWriterPort(TransactionalOperator transactionalOperator) {
        return new CapacidadWriterAdapter(databaseClient, transactionalOperator);
    }

    @Bean
    public CapacidadReaderPort capacidadReaderPort() {
        return new CapacidadReaderAdapter(databaseClient);
    }
}
