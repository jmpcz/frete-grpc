package br.ufg.sd.pedidos;

import org.junit.jupiter.api.Test;
import org.springframework.beans.factory.annotation.Autowired;
import org.springframework.boot.test.autoconfigure.jdbc.AutoConfigureTestDatabase;
import org.springframework.boot.test.autoconfigure.orm.jpa.DataJpaTest;
import org.springframework.boot.testcontainers.service.connection.ServiceConnection;
import org.springframework.test.context.TestPropertySource;
import org.testcontainers.containers.PostgreSQLContainer;
import org.testcontainers.junit.jupiter.Container;
import org.testcontainers.junit.jupiter.Testcontainers;

import static org.junit.jupiter.api.Assertions.assertEquals;
import static org.junit.jupiter.api.Assertions.assertFalse;

/**
 * Teste de integracao em PostgreSQL REAL (Testcontainers): valida as migrations Flyway
 * (V1__init.sql) e as consultas do repository. Pula automaticamente se o Docker nao estiver
 * disponivel; roda no CI (onde ha Docker).
 */
@DataJpaTest
@AutoConfigureTestDatabase(replace = AutoConfigureTestDatabase.Replace.NONE)
@Testcontainers(disabledWithoutDocker = true)
@TestPropertySource(properties = {
        "spring.flyway.enabled=true",
        "spring.jpa.hibernate.ddl-auto=validate"
})
class PedidoPostgresIT {

    @Container
    @ServiceConnection
    static PostgreSQLContainer<?> postgres = new PostgreSQLContainer<>("postgres:16-alpine");

    @Autowired
    private PedidoRepository repositorio;

    @Test
    void migracaoEConsultasFuncionamNoPostgresReal() {
        repositorio.save(new Pedido("notebook", 2, "Maria", "74000000", "01000000", "EXPRESSO", 1500, 4));
        repositorio.save(new Pedido("mouse", 1, "Joao", "74000000", "69000000", "ECONOMICO", 800, 12));

        assertEquals(2, repositorio.count());
        assertEquals(2300, repositorio.somaFrete());
        assertFalse(repositorio.contarPorStatus().isEmpty());
    }
}
