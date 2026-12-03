package br.ufg.sd.pedidos;

import jakarta.persistence.Column;
import jakarta.persistence.Entity;
import jakarta.persistence.GeneratedValue;
import jakarta.persistence.GenerationType;
import jakarta.persistence.Id;
import jakarta.persistence.JoinColumn;
import jakarta.persistence.ManyToOne;
import jakarta.persistence.Table;

import java.time.Instant;
import java.util.UUID;

/** Um evento do historico de rastreamento de um pedido (mudanca de status com data/hora). */
@Entity
@Table(name = "pedido_eventos")
public class PedidoEvento {

    @Id
    @GeneratedValue(strategy = GenerationType.UUID)
    private UUID id;

    @ManyToOne(optional = false)
    @JoinColumn(name = "pedido_id", nullable = false)
    private Pedido pedido;

    @Column(nullable = false)
    private String status;

    @Column(nullable = false)
    private Instant em;

    protected PedidoEvento() {
    }

    public PedidoEvento(Pedido pedido, String status) {
        this.pedido = pedido;
        this.status = status;
        this.em = Instant.now();
    }

    public String getStatus() {
        return status;
    }

    public Instant getEm() {
        return em;
    }
}
