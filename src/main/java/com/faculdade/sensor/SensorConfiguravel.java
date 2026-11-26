package com.faculdade.sensor;

import java.util.ArrayList;
import java.util.Collections;
import java.util.List;
import java.util.Objects;

public final class SensorConfiguravel {

    private final String id;
    private double ganho = 1.0;
    private double offset = 0.0;
    private double limiteAlerta;
    private double limiteCritico;
    private boolean ativo = true;
    private final List<String> canais = new ArrayList<>();

    public SensorConfiguravel(String id, double limiteAlerta, double limiteCritico) {
        Objects.requireNonNull(id, "id não pode ser nulo");
        if (id.isBlank()) {
            throw new IllegalArgumentException("id não pode ser vazio");
        }
        validarLimites(limiteAlerta, limiteCritico);
        this.id = id;
        this.limiteAlerta = limiteAlerta;
        this.limiteCritico = limiteCritico;
    }

    public void calibrar(double novoGanho, double novoOffset) {
        if (!Double.isFinite(novoGanho) || !Double.isFinite(novoOffset)) {
            throw new IllegalArgumentException("ganho e offset devem ser finitos");
        }
        if (novoGanho <= 0) {
            throw new IllegalArgumentException("o ganho deve ser positivo");
        }
        this.ganho = novoGanho;
        this.offset = novoOffset;
    }

    public void definirLimites(double novoAlerta, double novoCritico) {
        validarLimites(novoAlerta, novoCritico);
        this.limiteAlerta = novoAlerta;
        this.limiteCritico = novoCritico;
    }

    public void ativar() {
        this.ativo = true;
    }

    public void desativar() {
        this.ativo = false;
    }

    public void adicionarCanal(String canal) {
        Objects.requireNonNull(canal, "canal não pode ser nulo");
        if (canal.isBlank()) {
            throw new IllegalArgumentException("canal não pode ser vazio");
        }
        if (canais.contains(canal)) {
            throw new IllegalArgumentException("canal já existe: " + canal);
        }
        canais.add(canal);
    }

    public void removerCanal(String canal) {
        if (!canais.remove(canal)) {
            throw new IllegalArgumentException("canal inexistente: " + canal);
        }
    }

    public double ler(double bruto) {
        if (!ativo) {
            throw new IllegalStateException("sensor " + id + " está desativado");
        }
        if (!Double.isFinite(bruto)) {
            throw new IllegalArgumentException("leitura bruta deve ser finita: " + bruto);
        }
        return bruto * ganho + offset;
    }

    public Nivel nivel(double valorCalibrado) {
        if (valorCalibrado >= limiteCritico) return Nivel.CRITICO;
        if (valorCalibrado >= limiteAlerta) return Nivel.ALERTA;
        return Nivel.NORMAL;
    }

    // ------------------------------------------------------------------ memento

    public Estado salvar(String rotulo) {
        Objects.requireNonNull(rotulo, "rótulo não pode ser nulo");
        if (rotulo.isBlank()) {
            throw new IllegalArgumentException("rótulo não pode ser vazio");
        }
        return new Instantaneo(this, rotulo);
    }

    public void restaurar(Estado estado) {
        Objects.requireNonNull(estado, "estado não pode ser nulo");
        if (!(estado instanceof Instantaneo foto)) {
            throw new IllegalArgumentException("estado desconhecido: não foi criado por um sensor");
        }
        if (foto.dono != this) {
            throw new IllegalArgumentException(
                    "o estado '" + foto.rotulo + "' pertence a outro sensor (" + foto.sensorId + ")");
        }
        this.ganho = foto.ganho;
        this.offset = foto.offset;
        this.limiteAlerta = foto.limiteAlerta;
        this.limiteCritico = foto.limiteCritico;
        this.ativo = foto.ativo;
        this.canais.clear();
        this.canais.addAll(foto.canais);
    }

    private static void validarLimites(double alerta, double critico) {
        if (!Double.isFinite(alerta) || !Double.isFinite(critico)) {
            throw new IllegalArgumentException("os limites devem ser finitos");
        }
        if (!(alerta < critico)) {
            throw new IllegalArgumentException("o limite de alerta deve ser menor que o crítico");
        }
    }

    public String id() { return id; }
    public double ganho() { return ganho; }
    public double offset() { return offset; }
    public double limiteAlerta() { return limiteAlerta; }
    public double limiteCritico() { return limiteCritico; }
    public boolean ativo() { return ativo; }
    public List<String> canais() { return Collections.unmodifiableList(canais); }

    private static final class Instantaneo implements Estado {
        private final SensorConfiguravel dono;
        private final String sensorId;
        private final String rotulo;
        private final double ganho;
        private final double offset;
        private final double limiteAlerta;
        private final double limiteCritico;
        private final boolean ativo;
        private final List<String> canais;

        private Instantaneo(SensorConfiguravel s, String rotulo) {
            this.dono = s;
            this.sensorId = s.id;
            this.rotulo = rotulo;
            this.ganho = s.ganho;
            this.offset = s.offset;
            this.limiteAlerta = s.limiteAlerta;
            this.limiteCritico = s.limiteCritico;
            this.ativo = s.ativo;
            this.canais = List.copyOf(s.canais);
        }

        @Override
        public String rotulo() {
            return rotulo;
        }

        @Override
        public String sensorId() {
            return sensorId;
        }
    }
}
