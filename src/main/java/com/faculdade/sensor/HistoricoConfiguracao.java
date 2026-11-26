package com.faculdade.sensor;

import java.util.ArrayDeque;
import java.util.Deque;
import java.util.List;
import java.util.Objects;

public final class HistoricoConfiguracao {

    private final SensorConfiguravel sensor;
    private final int limite;
    private final Deque<Estado> pontos = new ArrayDeque<>();

    public HistoricoConfiguracao(SensorConfiguravel sensor, int limite) {
        this.sensor = Objects.requireNonNull(sensor, "sensor não pode ser nulo");
        if (limite < 1) {
            throw new IllegalArgumentException("o limite deve ser pelo menos 1");
        }
        this.limite = limite;
    }

    public void salvar(String rotulo) {
        guardar(sensor.salvar(rotulo));
    }

    public boolean restaurarUltimo() {
        Estado ultimo = pontos.peekLast();
        if (ultimo == null) {
            return false;
        }
        sensor.restaurar(ultimo);
        return true;
    }

    public void restaurar(String rotulo) {
        Objects.requireNonNull(rotulo, "rótulo não pode ser nulo");
        var it = pontos.descendingIterator();
        while (it.hasNext()) {
            Estado e = it.next();
            if (e.rotulo().equals(rotulo)) {
                sensor.restaurar(e);
                return;
            }
        }
        throw new IllegalArgumentException("nenhum ponto de restauração com o rótulo: " + rotulo);
    }

    public void comPontoDeRestauracao(String rotulo, Runnable acao) {
        Estado antes = sensor.salvar(rotulo);
        try {
            acao.run();
        } catch (RuntimeException falha) {
            sensor.restaurar(antes);
            throw falha;
        }
        guardar(antes);
    }

    private void guardar(Estado estado) {
        pontos.addLast(estado);
        if (pontos.size() > limite) {
            pontos.removeFirst();
        }
    }

    public List<String> rotulos() {
        return pontos.stream().map(Estado::rotulo).toList();
    }

    public int tamanho() {
        return pontos.size();
    }
}
