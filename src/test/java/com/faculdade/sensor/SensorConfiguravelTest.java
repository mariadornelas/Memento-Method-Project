package com.faculdade.sensor;

import static org.junit.jupiter.api.Assertions.*;

import java.util.List;
import org.junit.jupiter.api.Test;

class SensorConfiguravelTest {

    private SensorConfiguravel novo() {
        return new SensorConfiguravel("T-01", 70, 90);
    }

    @Test
    void estadoInicialDeveSerOPadrao() {
        SensorConfiguravel s = novo();
        assertEquals("T-01", s.id());
        assertEquals(1.0, s.ganho());
        assertEquals(0.0, s.offset());
        assertEquals(70, s.limiteAlerta());
        assertEquals(90, s.limiteCritico());
        assertTrue(s.ativo());
        assertTrue(s.canais().isEmpty());
    }

    @Test
    void leituraDeveAplicarGanhoEOffset() {
        SensorConfiguravel s = novo();
        s.calibrar(2.0, 1.0);
        assertEquals(21.0, s.ler(10.0), 1e-9);
    }

    @Test
    void sensorDesativadoNaoDeveMedir() {
        SensorConfiguravel s = novo();
        s.desativar();
        assertThrows(IllegalStateException.class, () -> s.ler(10));
        s.ativar();
        assertEquals(10.0, s.ler(10), 1e-9);
    }

    @Test
    void leituraNaoFinitaDeveSerRecusada() {
        assertThrows(IllegalArgumentException.class, () -> novo().ler(Double.NaN));
    }

    @Test
    void niveisDevemTerLimitesInclusivos() {
        SensorConfiguravel s = novo();
        assertEquals(Nivel.NORMAL, s.nivel(69.9));
        assertEquals(Nivel.ALERTA, s.nivel(70));
        assertEquals(Nivel.ALERTA, s.nivel(89.9));
        assertEquals(Nivel.CRITICO, s.nivel(90));
    }

    @Test
    void calibracaoInvalidaNaoDeveAlterarONada() {
        SensorConfiguravel s = novo();
        s.calibrar(1.5, 2.0);
        assertThrows(IllegalArgumentException.class, () -> s.calibrar(0, 5));
        assertThrows(IllegalArgumentException.class, () -> s.calibrar(-1, 5));
        assertThrows(IllegalArgumentException.class, () -> s.calibrar(Double.NaN, 5));
        assertThrows(IllegalArgumentException.class, () -> s.calibrar(1, Double.POSITIVE_INFINITY));
        assertEquals(1.5, s.ganho());
        assertEquals(2.0, s.offset());
    }

    @Test
    void limitesInvalidosNaoDevemAlterarONada() {
        SensorConfiguravel s = novo();
        assertThrows(IllegalArgumentException.class, () -> s.definirLimites(50, 50));
        assertThrows(IllegalArgumentException.class, () -> s.definirLimites(60, 40));
        assertThrows(IllegalArgumentException.class, () -> s.definirLimites(Double.NaN, 40));
        assertEquals(70, s.limiteAlerta());
        assertEquals(90, s.limiteCritico());
    }

    @Test
    void construtorDeveValidarOsDados() {
        assertThrows(NullPointerException.class, () -> new SensorConfiguravel(null, 1, 2));
        assertThrows(IllegalArgumentException.class, () -> new SensorConfiguravel("  ", 1, 2));
        assertThrows(IllegalArgumentException.class, () -> new SensorConfiguravel("T", 2, 2));
        assertThrows(IllegalArgumentException.class, () -> new SensorConfiguravel("T", Double.NaN, 2));
    }

    @Test
    void canaisDevemSerAdicionadosERemovidos() {
        SensorConfiguravel s = novo();
        s.adicionarCanal("temperatura");
        s.adicionarCanal("vibração");
        assertEquals(List.of("temperatura", "vibração"), s.canais());
        s.removerCanal("temperatura");
        assertEquals(List.of("vibração"), s.canais());
    }

    @Test
    void canaisInvalidosDevemSerRecusados() {
        SensorConfiguravel s = novo();
        s.adicionarCanal("a");
        assertThrows(NullPointerException.class, () -> s.adicionarCanal(null));
        assertThrows(IllegalArgumentException.class, () -> s.adicionarCanal(" "));
        assertThrows(IllegalArgumentException.class, () -> s.adicionarCanal("a"));
        assertThrows(IllegalArgumentException.class, () -> s.removerCanal("inexistente"));
        assertEquals(List.of("a"), s.canais());
    }

    @Test
    void visaoDeCanaisNaoDevePermitirAlteracaoPorFora() {
        SensorConfiguravel s = novo();
        s.adicionarCanal("a");
        assertThrows(UnsupportedOperationException.class, () -> s.canais().add("b"));
        assertThrows(UnsupportedOperationException.class, () -> s.canais().clear());
    }
}
