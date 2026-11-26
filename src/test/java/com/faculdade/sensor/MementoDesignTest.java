package com.faculdade.sensor;

import static org.junit.jupiter.api.Assertions.*;

import java.lang.reflect.Field;
import java.lang.reflect.Method;
import java.lang.reflect.Modifier;
import java.util.Arrays;
import java.util.Set;
import java.util.stream.Collectors;
import org.junit.jupiter.api.Test;

class MementoDesignTest {

    private static Class<?> classeDaFoto() throws Exception {
        return new SensorConfiguravel("X", 1, 2).salvar("r").getClass();
    }

    @Test
    void interfaceEstadoDeveExporSomenteRotuloESensorId() {
        Set<String> metodos = Arrays.stream(Estado.class.getDeclaredMethods())
                .map(Method::getName).collect(Collectors.toSet());
        assertEquals(Set.of("rotulo", "sensorId"), metodos);
    }

    @Test
    void fotoConcretaDeveSerPrivadaEAninhadaNoSensor() throws Exception {
        Class<?> foto = classeDaFoto();
        assertTrue(Modifier.isPrivate(foto.getModifiers()), "a foto deve ser privada");
        assertEquals(SensorConfiguravel.class, foto.getEnclosingClass());
    }

    @Test
    void todosOsCamposDaFotoDevemSerFinais() throws Exception {
        for (Field f : classeDaFoto().getDeclaredFields()) {
            assertTrue(Modifier.isFinal(f.getModifiers()), "campo não final: " + f.getName());
            assertTrue(Modifier.isPrivate(f.getModifiers()), "campo não privado: " + f.getName());
        }
    }

    @Test
    void fotoNaoDeveTerMetodosPublicosAlemDaInterface() throws Exception {
        Set<String> esperados = Set.of("rotulo", "sensorId");
        Set<String> publicos = Arrays.stream(classeDaFoto().getDeclaredMethods())
                .filter(m -> Modifier.isPublic(m.getModifiers()) && !m.isSynthetic())
                .map(Method::getName).collect(Collectors.toSet());
        assertEquals(esperados, publicos);
    }

    @Test
    void somenteOSensorDeveImplementarEstado() {
        // O Caretaker e o App não podem fabricar fotos: só classes aninhadas do sensor implementam Estado.
        for (Class<?> c : new Class<?>[] {HistoricoConfiguracao.class, App.class, Nivel.class}) {
            assertFalse(Estado.class.isAssignableFrom(c), c.getSimpleName() + " não deve ser um Estado");
        }
    }

    @Test
    void caretakerSoDeveConhecerAInterfaceEstado() throws Exception {
        Class<?> foto = classeDaFoto();
        for (Field f : HistoricoConfiguracao.class.getDeclaredFields()) {
            assertNotEquals(foto, f.getType());
            assertFalse(f.getGenericType().getTypeName().contains(foto.getName()),
                    "o histórico não pode depender da foto concreta: " + f.getName());
        }
        for (Method m : HistoricoConfiguracao.class.getDeclaredMethods()) {
            assertNotEquals(foto, m.getReturnType());
            assertFalse(Arrays.asList(m.getParameterTypes()).contains(foto));
        }
    }

    @Test
    void caretakerNaoDeveAcessarOEstadoInternoDoSensor() {
        // Os campos do sensor são privados: o Caretaker só pode agir via salvar/restaurar.
        for (Field f : SensorConfiguravel.class.getDeclaredFields()) {
            assertTrue(Modifier.isPrivate(f.getModifiers()), "campo não privado: " + f.getName());
        }
    }

    @Test
    void sensorNaoDeveConhecerOHistorico() {
        for (Field f : SensorConfiguravel.class.getDeclaredFields()) {
            assertNotEquals(HistoricoConfiguracao.class, f.getType());
        }
        for (Method m : SensorConfiguravel.class.getDeclaredMethods()) {
            assertFalse(Arrays.asList(m.getParameterTypes()).contains(HistoricoConfiguracao.class));
        }
    }

    @Test
    void doisHistoricosPodemConviverComOMesmoSensor() {
        SensorConfiguravel s = new SensorConfiguravel("T-01", 70, 90);
        HistoricoConfiguracao h1 = new HistoricoConfiguracao(s, 2);
        HistoricoConfiguracao h2 = new HistoricoConfiguracao(s, 2);
        h1.salvar("h1");
        s.calibrar(3.0, 0.0);
        h2.salvar("h2");
        s.calibrar(9.0, 0.0);

        h1.restaurar("h1");
        assertEquals(1.0, s.ganho());
        h2.restaurar("h2");
        assertEquals(3.0, s.ganho());
    }
}
