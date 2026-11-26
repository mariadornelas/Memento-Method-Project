package com.faculdade.sensor;

import java.util.Locale;

public class App {

    public static void main(String[] args) {
        SensorConfiguravel t01 = new SensorConfiguravel("T-01", 70, 90);
        t01.adicionarCanal("temperatura");
        HistoricoConfiguracao historico = new HistoricoConfiguracao(t01, 5);

        System.out.println("== Configuração inicial ==");
        System.out.println(resumo(t01));

        System.out.println("\n== Ponto 'padrão de fábrica' e mudanças ==");
        historico.salvar("padrão de fábrica");
        t01.calibrar(1.02, -0.5);
        t01.definirLimites(75, 88);
        t01.adicionarCanal("vibração");
        System.out.println(resumo(t01));

        System.out.println("\n== Ponto 'após calibração' e manutenção ==");
        historico.salvar("após calibração");
        t01.desativar();
        t01.removerCanal("temperatura");
        System.out.println(resumo(t01));

        System.out.println("\n== Restaura o último ponto ('após calibração') ==");
        historico.restaurarUltimo();
        System.out.println(resumo(t01));

        System.out.println("\n== Restaura pelo rótulo 'padrão de fábrica' ==");
        historico.restaurar("padrão de fábrica");
        System.out.println(resumo(t01));

        System.out.println("\n== Alteração tudo-ou-nada que falha no meio ==");
        try {
            historico.comPontoDeRestauracao("antes do ajuste", () -> {
                t01.calibrar(2.0, 1.0);
                t01.desativar();
                t01.definirLimites(100, 50);      // inválido: lança exceção
            });
        } catch (IllegalArgumentException e) {
            System.out.println("recusado: " + e.getMessage());
        }
        System.out.println(resumo(t01));

        System.out.println("\n== Pontos guardados ==");
        historico.rotulos().forEach(r -> System.out.println(" - " + r));
    }

    private static String resumo(SensorConfiguravel s) {
        return String.format(Locale.ROOT, "%s: ganho %.2f offset %.2f limites %.0f/%.0f %s canais %s",
                s.id(), s.ganho(), s.offset(), s.limiteAlerta(), s.limiteCritico(),
                s.ativo() ? "ATIVO" : "DESATIVADO", s.canais());
    }
}
