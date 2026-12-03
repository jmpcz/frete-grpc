package br.ufg.sd.pedidos;

import jakarta.persistence.CascadeType;
import jakarta.persistence.Column;
import jakarta.persistence.Entity;
import jakarta.persistence.GeneratedValue;
import jakarta.persistence.GenerationType;
import jakarta.persistence.Id;
import jakarta.persistence.OneToMany;
import jakarta.persistence.OrderBy;
import jakarta.persistence.Table;

import java.time.Instant;
import java.time.LocalDate;
import java.time.ZoneOffset;
import java.util.ArrayList;
import java.util.List;
import java.util.UUID;

@Entity
@Table(name = "pedidos")
public class Pedido {

    @Id
    @GeneratedValue(strategy = GenerationType.UUID)
    private UUID id;

    @Column(name = "codigo_rastreio", nullable = false)
    private String codigoRastreio;

    @Column(nullable = false)
    private String item;

    @Column(nullable = false)
    private int quantidade;

    @Column(nullable = false)
    private String destinatario;

    @Column(name = "cep_origem", nullable = false)
    private String cepOrigem;

    @Column(name = "cep_destino", nullable = false)
    private String cepDestino;

    @Column(nullable = false)
    private String modalidade;

    @Column(name = "valor_frete_centavos", nullable = false)
    private long valorFreteCentavos;

    @Column(name = "prazo_dias_uteis", nullable = false)
    private int prazoDiasUteis;

    @Column(name = "previsao_entrega", nullable = false)
    private LocalDate previsaoEntrega;

    @Column(nullable = false)
    private String status;

    @Column(name = "criado_em", nullable = false)
    private Instant criadoEm;

    @OneToMany(mappedBy = "pedido", cascade = CascadeType.ALL, orphanRemoval = true)
    @OrderBy("em ASC")
    private List<PedidoEvento> eventos = new ArrayList<>();

    protected Pedido() {
    }

    public Pedido(String item, int quantidade, String destinatario, String cepOrigem, String cepDestino,
                  String modalidade, long valorFreteCentavos, int prazoDiasUteis) {
        this.item = item;
        this.quantidade = quantidade;
        this.destinatario = destinatario == null ? "" : destinatario;
        this.cepOrigem = cepOrigem;
        this.cepDestino = cepDestino;
        this.modalidade = modalidade;
        this.valorFreteCentavos = valorFreteCentavos;
        this.prazoDiasUteis = prazoDiasUteis;
        this.status = "CRIADO";
        this.criadoEm = Instant.now();
        this.codigoRastreio = gerarCodigo();
        this.previsaoEntrega = somaDiasUteis(LocalDate.ofInstant(this.criadoEm, ZoneOffset.UTC), prazoDiasUteis);
        this.eventos.add(new PedidoEvento(this, "CRIADO"));
    }

    public void mudarStatus(String novoStatus) {
        this.status = novoStatus;
        this.eventos.add(new PedidoEvento(this, novoStatus));
    }

    private static String gerarCodigo() {
        return "FJ" + UUID.randomUUID().toString().substring(0, 8).toUpperCase().replace("-", "");
    }

    private static LocalDate somaDiasUteis(LocalDate inicio, int diasUteis) {
        LocalDate d = inicio;
        int somados = 0;
        while (somados < diasUteis) {
            d = d.plusDays(1);
            if (d.getDayOfWeek().getValue() < 6) {
                somados++;
            }
        }
        return d;
    }

    public UUID getId() {
        return id;
    }

    public String getCodigoRastreio() {
        return codigoRastreio;
    }

    public String getItem() {
        return item;
    }

    public int getQuantidade() {
        return quantidade;
    }

    public String getDestinatario() {
        return destinatario;
    }

    public String getCepOrigem() {
        return cepOrigem;
    }

    public String getCepDestino() {
        return cepDestino;
    }

    public String getModalidade() {
        return modalidade;
    }

    public long getValorFreteCentavos() {
        return valorFreteCentavos;
    }

    public int getPrazoDiasUteis() {
        return prazoDiasUteis;
    }

    public LocalDate getPrevisaoEntrega() {
        return previsaoEntrega;
    }

    public String getStatus() {
        return status;
    }

    public Instant getCriadoEm() {
        return criadoEm;
    }

    public List<PedidoEvento> getEventos() {
        return eventos;
    }
}
