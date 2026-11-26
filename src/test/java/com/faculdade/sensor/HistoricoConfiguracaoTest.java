package com.faculdade.sensor;

import static org.junit.jupiter.api.Assertions.*;

import java.util.List;
import org.junit.jupiter.api.BeforeEach;
import org.junit.jupiter.api.Test;

class HistoricoConfiguracaoTest {

    private SensorConfiguravel sensor;
    private HistoricoConfiguracao historico;

    @BeforeEach
    void preparar() {
        sensor = new SensorConfiguravel("T-01", 70, 90);
        historico = new HistoricoConfiguracao(sensor, 3);
    }

    @Test
    void historicoNovoDeveEstarVazio() {
        assertEquals(0, historico.tamanho());
        assertTrue(historico.rotulos().isEmpty());
    }

    @Test
    void restaurarUltimoSemPontosDeveDevolverFalso() {
        sensor.calibrar(2.0, 0.0);
        assertFalse(historico.restaurarUltimo());
        assertEquals(2.0, sensor.ganho());
    }

    @Test
    void salvarDeveGuardarNaOrdem() {
        historico.salvar("a");
        historico.salvar("b");
        assertEquals(List.of("a", "b"), historico.rotulos());
        assertEquals(2, historico.tamanho());
    }

    @Test
    void restaurarUltimoDeveVoltarAoPontoMaisRecente() {
        sensor.calibrar(1.5, 0.0);
        historico.salvar("a");
        sensor.calibrar(2.5, 0.0);
        historico.salvar("b");
        sensor.calibrar(9.0, 0.0);

        assertTrue(historico.restaurarUltimo());

        assertEquals(2.5, sensor.ganho());
    }

    @Test
    void restaurarUltimoNaoDeveRemoverOPonto() {
        historico.salvar("a");
        sensor.calibrar(4.0, 0.0);
        historico.restaurarUltimo();
        sensor.calibrar(5.0, 0.0);
        assertTrue(historico.restaurarUltimo());
        assertEquals(1.0, sensor.ganho());
        assertEquals(1, historico.tamanho());
    }

    @Test
    void restaurarPorRotuloDeveVoltarAoPontoCerto() {
        sensor.calibrar(1.5, 0.0);
        historico.salvar("primeiro");
        sensor.calibrar(2.5, 0.0);
        historico.salvar("segundo");
        sensor.calibrar(9.0, 0.0);

        historico.restaurar("primeiro");

        assertEquals(1.5, sensor.ganho());
    }

    @Test
    void rotuloRepetidoDeveUsarOMaisRecente() {
        sensor.calibrar(1.5, 0.0);
        historico.salvar("ponto");
        sensor.calibrar(2.5, 0.0);
        historico.salvar("ponto");
        sensor.calibrar(9.0, 0.0);

        historico.restaurar("ponto");

        assertEquals(2.5, sensor.ganho());
    }

    @Test
    void rotuloInexistenteDeveSerRecusadoSemAlterarOSensor() {
        historico.salvar("a");
        sensor.calibrar(7.0, 0.0);
        assertThrows(IllegalArgumentException.class, () -> historico.restaurar("não existe"));
        assertThrows(NullPointerException.class, () -> historico.restaurar(null));
        assertEquals(7.0, sensor.ganho());
    }

    @Test
    void limiteDoHistoricoDeveDescartarOMaisAntigo() {
        historico.salvar("a");
        historico.salvar("b");
        historico.salvar("c");
        historico.salvar("d");
        assertEquals(List.of("b", "c", "d"), historico.rotulos());
        assertThrows(IllegalArgumentException.class, () -> historico.restaurar("a"));
    }

    @Test
    void noLimiteExatoNadaDeveSerDescartado() {
        historico.salvar("a");
        historico.salvar("b");
        historico.salvar("c");
        assertEquals(List.of("a", "b", "c"), historico.rotulos());
    }

    @Test
    void rotulosDeveSerSomenteLeitura() {
        historico.salvar("a");
        assertThrows(UnsupportedOperationException.class, () -> historico.rotulos().add("x"));
        assertThrows(UnsupportedOperationException.class, () -> historico.rotulos().clear());
        assertEquals(1, historico.tamanho());
    }

    @Test
    void construtorDeveValidarOsArgumentos() {
        assertThrows(NullPointerException.class, () -> new HistoricoConfiguracao(null, 3));
        assertThrows(IllegalArgumentException.class, () -> new HistoricoConfiguracao(sensor, 0));
        assertDoesNotThrow(() -> new HistoricoConfiguracao(sensor, 1));
    }

    @Test
    void salvarComRotuloInvalidoNaoDeveGuardarNada() {
        assertThrows(IllegalArgumentException.class, () -> historico.salvar(""));
        assertEquals(0, historico.tamanho());
    }

    // ------------------------------------------------------------ tudo ou nada

    @Test
    void acaoBemSucedidaDeveManterAMudancaEGuardarOEstadoDeAntes() {
        historico.comPontoDeRestauracao("antes do ajuste", () -> {
            sensor.calibrar(2.0, 1.0);
            sensor.adicionarCanal("vibração");
        });

        assertEquals(2.0, sensor.ganho());
        assertEquals(List.of("vibração"), sensor.canais());
        assertEquals(List.of("antes do ajuste"), historico.rotulos());

        historico.restaurar("antes do ajuste");
        assertEquals(1.0, sensor.ganho());
        assertTrue(sensor.canais().isEmpty());
    }

    @Test
    void acaoQueFalhaNoMeioDeveDesfazerTudoERelancarAExcecaoOriginal() {
        sensor.calibrar(1.5, 0.5);
        sensor.adicionarCanal("temperatura");

        IllegalArgumentException falha = assertThrows(IllegalArgumentException.class,
                () -> historico.comPontoDeRestauracao("antes do ajuste", () -> {
                    sensor.calibrar(2.0, 1.0);
                    sensor.desativar();
                    sensor.adicionarCanal("vibração");
                    sensor.definirLimites(100, 50);      // falha aqui
                }));

        assertTrue(falha.getMessage().contains("limite de alerta"));
        assertEquals(1.5, sensor.ganho());
        assertEquals(0.5, sensor.offset());
        assertTrue(sensor.ativo());
        assertEquals(List.of("temperatura"), sensor.canais());
    }

    @Test
    void acaoQueFalhaNaoDeveGuardarPonto() {
        assertThrows(IllegalStateException.class,
                () -> historico.comPontoDeRestauracao("x", () -> { throw new IllegalStateException("boom"); }));
        assertEquals(0, historico.tamanho());
    }

    @Test
    void acaoSemAlteracaoDeveGuardarPontoIgualmente() {
        historico.comPontoDeRestauracao("nada", () -> { });
        assertEquals(List.of("nada"), historico.rotulos());
    }

    @Test
    void pontoDeAcaoBemSucedidaDeveRespeitarOLimite() {
        historico.salvar("a");
        historico.salvar("b");
        historico.salvar("c");
        historico.comPontoDeRestauracao("d", () -> sensor.calibrar(2, 0));
        assertEquals(List.of("b", "c", "d"), historico.rotulos());
    }

    @Test
    void acaoNulaDeveSerRecusada() {
        assertThrows(NullPointerException.class, () -> historico.comPontoDeRestauracao("x", null));
        assertEquals(0, historico.tamanho());
    }

    @Test
    void rotuloInvalidoEmAcaoNaoDeveExecutarAAcao() {
        boolean[] rodou = {false};
        assertThrows(IllegalArgumentException.class,
                () -> historico.comPontoDeRestauracao(" ", () -> rodou[0] = true));
        assertFalse(rodou[0]);
    }
}
