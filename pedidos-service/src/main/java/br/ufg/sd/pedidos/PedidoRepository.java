package br.ufg.sd.pedidos;

import org.springframework.data.domain.Page;
import org.springframework.data.domain.Pageable;
import org.springframework.data.jpa.repository.JpaRepository;
import org.springframework.data.jpa.repository.Query;
import org.springframework.data.repository.query.Param;

import java.util.List;
import java.util.UUID;

public interface PedidoRepository extends JpaRepository<Pedido, UUID> {

    // Filtro por status e/ou busca por item/codigo de rastreio; ambos opcionais (string vazia = sem filtro).
    @Query("""
            select p from Pedido p
            where (:status = '' or p.status = :status)
              and (:q = '' or lower(p.item) like lower(concat('%', :q, '%'))
                           or lower(p.codigoRastreio) like lower(concat('%', :q, '%')))
            """)
    Page<Pedido> buscar(@Param("status") String status, @Param("q") String q, Pageable pageable);

    @Query("select coalesce(sum(p.valorFreteCentavos), 0) from Pedido p")
    long somaFrete();

    @Query("select p.status, count(p) from Pedido p group by p.status")
    List<Object[]> contarPorStatus();
}
