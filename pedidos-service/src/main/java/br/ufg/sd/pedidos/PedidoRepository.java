package br.ufg.sd.pedidos;

import org.springframework.data.domain.Page;
import org.springframework.data.domain.Pageable;
import org.springframework.data.jpa.repository.JpaRepository;
import org.springframework.data.jpa.repository.Query;

import java.util.List;
import java.util.UUID;

public interface PedidoRepository extends JpaRepository<Pedido, UUID> {

    Page<Pedido> findByStatus(String status, Pageable pageable);

    @Query("select coalesce(sum(p.valorFreteCentavos), 0) from Pedido p")
    long somaFrete();

    @Query("select p.status, count(p) from Pedido p group by p.status")
    List<Object[]> contarPorStatus();
}
