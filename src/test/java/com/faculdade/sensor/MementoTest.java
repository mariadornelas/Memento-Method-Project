package com.faculdade.sensor;

import static org.junit.jupiter.api.Assertions.*;

import java.util.List;
import org.junit.jupiter.api.Test;

class MementoTest {

    private SensorConfiguravel configurado() {
        SensorConfiguravel s = new SensorConfiguravel("T-01", 70, 90);
        s.calibrar(1.02, -0.5);
        s.definirLimites(75, 88);
        s.adicionarCanal("temperatura");
        s.adicionarCanal("vibração");
        return s;
    }

    private void assertConfiguracaoOriginal(SensorConfiguravel s) {
        assertEquals(1.02, s.ganho());
        assertEquals(-0.5, s.offset());
        assertEquals(75, s.limiteAlerta());
        assertEquals(88, s.limiteCritico());
        assertTrue(s.ativo());
        assertEquals(List.of("temperatura", "vibração"), s.canais());
    }

    @Test
    void salvarNaoDeveAlterarOSensor() {
        SensorConfiguravel s = configurado();
        s.salvar("ponto");
        assertConfiguracaoOriginal(s);
    }

    @Test
    void estadoDeveExporApenasRotuloESensorId() {
        Estado e = configurado().salvar("antes da manutenção");
        assertEquals("antes da manutenção", e.rotulo());
        assertEquals("T-01", e.sensorId());
    }

    @Test
    void restaurarDeveVoltarTodosOsCampos() {
        SensorConfiguravel s = configurado();
        Estado e = s.salvar("ponto");
        s.calibrar(3.0, 9.0);
        s.definirLimites(10, 20);
        s.desativar();
        s.removerCanal("temperatura");
        s.adicionarCanal("pressão");

        s.restaurar(e);

        assertConfiguracaoOriginal(s);
    }

    @Test
    void restaurarDeveVoltarSensorDesativado() {
        SensorConfiguravel s = configurado();
        s.desativar();
        Estado e = s.salvar("desativado");
        s.ativar();
        s.restaurar(e);
        assertFalse(s.ativo());
    }

    @Test
    void mudancaNoSensorDepoisDeSalvarNaoDeveAlterarAFoto() {
        SensorConfiguravel s = configurado();
        Estado e = s.salvar("ponto");
        s.adicionarCanal("novo");       // se a foto compartilhasse a lista, ela mudaria junto
        s.removerCanal("vibração");
        s.restaurar(e);
        assertEquals(List.of("temperatura", "vibração"), s.canais());
    }

    @Test
    void restaurarNaoDeveCompartilharAListaComAFoto() {
        SensorConfiguravel s = configurado();
        Estado e = s.salvar("ponto");
        s.restaurar(e);
        s.adicionarCanal("extra");      // alterar depois de restaurar não pode estragar a foto
        s.restaurar(e);
        assertEquals(List.of("temperatura", "vibração"), s.canais());
    }

    @Test
    void mesmaFotoDeveServirVariasVezes() {
        SensorConfiguravel s = configurado();
        Estado e = s.salvar("ponto");
        for (int i = 0; i < 3; i++) {
            s.calibrar(5.0 + i, i);
            s.restaurar(e);
            assertConfiguracaoOriginal(s);
        }
    }

    @Test
    void fotosDiferentesDevemRestaurarConfiguracoesDiferentes() {
        SensorConfiguravel s = configurado();
        Estado a = s.salvar("a");
        s.calibrar(2.0, 0.0);
        Estado b = s.salvar("b");
        s.restaurar(a);
        assertEquals(1.02, s.ganho());
        s.restaurar(b);
        assertEquals(2.0, s.ganho());
    }

    @Test
    void restaurarNaoDeveMudarOId() {
        SensorConfiguravel s = configurado();
        Estado e = s.salvar("ponto");
        s.restaurar(e);
        assertEquals("T-01", s.id());
    }

    @Test
    void fotoDeOutroSensorDeveSerRecusadaSemAlterarONada() {
        SensorConfiguravel a = configurado();
        SensorConfiguravel b = new SensorConfiguravel("P-07", 10, 20);
        Estado deB = b.salvar("de B");

        IllegalArgumentException e = assertThrows(IllegalArgumentException.class, () -> a.restaurar(deB));
        assertTrue(e.getMessage().contains("P-07"));
        assertConfiguracaoOriginal(a);
    }

    @Test
    void fotoDeOutroSensorComMesmoIdTambemDeveSerRecusada() {
        SensorConfiguravel a = configurado();
        SensorConfiguravel gemeo = new SensorConfiguravel("T-01", 70, 90);
        Estado doGemeo = gemeo.salvar("gêmeo");
        assertThrows(IllegalArgumentException.class, () -> a.restaurar(doGemeo));
        assertConfiguracaoOriginal(a);
    }

    @Test
    void estadoDesconhecidoDeveSerRecusado() {
        SensorConfiguravel s = configurado();
        Estado falso = new Estado() {
            public String rotulo() { return "falso"; }
            public String sensorId() { return "T-01"; }
        };
        assertThrows(IllegalArgumentException.class, () -> s.restaurar(falso));
        assertConfiguracaoOriginal(s);
    }

    @Test
    void estadoNuloDeveSerRecusado() {
        SensorConfiguravel s = configurado();
        assertThrows(NullPointerException.class, () -> s.restaurar(null));
        assertConfiguracaoOriginal(s);
    }

    @Test
    void rotuloInvalidoDeveSerRecusado() {
        SensorConfiguravel s = configurado();
        assertThrows(NullPointerException.class, () -> s.salvar(null));
        assertThrows(IllegalArgumentException.class, () -> s.salvar("  "));
    }

    @Test
    void restaurarDevePermitirVoltarAConfiguracaoComCanaisVazios() {
        SensorConfiguravel s = new SensorConfiguravel("T-01", 70, 90);
        Estado vazio = s.salvar("vazio");
        s.adicionarCanal("a");
        s.restaurar(vazio);
        assertTrue(s.canais().isEmpty());
    }
}
