package br.com.minissai.stitcher.manifest;

import com.github.benmanes.caffeine.cache.Ticker;
import io.micrometer.core.instrument.simple.SimpleMeterRegistry;
import org.junit.jupiter.api.Test;

import java.util.*;

import static org.assertj.core.api.Assertions.assertThat;

public class DiscontinuityTrackerTest {

    DiscontinuityTracker tracker = new DiscontinuityTracker(Ticker.systemTicker(), new SimpleMeterRegistry());
    UUID viewerId = UUID.randomUUID();
    @Test
    void espectadorNovoComecaEmZero() {
        var result = tracker.getDiscontinuitySequenceFor(viewerId, "teste", 102, new HashSet<>());
        assertThat(result.passed()).isEqualTo(0);
        assertThat(result.onWindow()).isEmpty();
    }

    @Test
    void emendaNaJanelaNaoEhContada() {
        Set<Integer> emendas = Set.of(102,103,104 );

        DiscontinuityState state = tracker.getDiscontinuitySequenceFor(
                viewerId, "teste",102, emendas);

        assertThat(state.onWindow()).containsExactly(102,103,104) ;
        assertThat(state.passed()).isEqualTo(0) ;
    }

    @Test
    void emendaNoPrimeiroSegmentoDaJanelaNaoEhContada() {
        Set<Integer> emendas = Set.of(102);

        DiscontinuityState state = tracker.getDiscontinuitySequenceFor(
                viewerId, "teste",102, emendas);

        assertThat(state.onWindow()).containsExactly(102) ;
        assertThat(state.passed()).isEqualTo(0) ;

        DiscontinuityState state2 = tracker.getDiscontinuitySequenceFor(
                viewerId, "teste",103, new HashSet<>());

        assertThat(state2.onWindow()).isEmpty();
        assertThat(state2.passed()).isEqualTo(1) ;

    }

    @Test
    void variasEmendasSaindoDeUmaVezSaoTodasContadas() {
        Set<Integer> emendas = Set.of(102,103,104);

        DiscontinuityState state = tracker.getDiscontinuitySequenceFor(
                viewerId, "teste",102, emendas);

        assertThat(state.onWindow()).containsExactly(102,103,104) ;
        assertThat(state.passed()).isEqualTo(0) ;

        DiscontinuityState state2 = tracker.getDiscontinuitySequenceFor(
                viewerId, "teste",105, new HashSet<>());

        assertThat(state2.onWindow()).isEmpty();
        assertThat(state2.passed()).isEqualTo(3) ;
    }

    @Test
    void emendaNovaEhGuardadaQuandoJaExisteOutraNaJanela() {
        Set<Integer> emendas = Set.of(102,103);

        DiscontinuityState state = tracker.getDiscontinuitySequenceFor(
                viewerId, "teste",102, Set.of(102));

        assertThat(state.onWindow()).containsExactly(102);
        assertThat(state.passed()).isEqualTo(0) ;

        DiscontinuityState state2 = tracker.getDiscontinuitySequenceFor(
                viewerId, "teste",102, emendas);

        assertThat(state2.onWindow()).containsExactly(102,103);
        assertThat(state2.passed()).isEqualTo(0);
    }

    @Test
    void recarregarAMesmaJanelaNaoSomaDeNovo() {

        DiscontinuityState state = tracker.getDiscontinuitySequenceFor(
                viewerId, "teste",102, Set.of(102));

        assertThat(state.onWindow()).containsExactly(102);
        assertThat(state.passed()).isEqualTo(0) ;

        DiscontinuityState _reused = tracker.getDiscontinuitySequenceFor(
                viewerId, "teste",103, new HashSet<>());

        DiscontinuityState state2 = tracker.getDiscontinuitySequenceFor(
                viewerId, "teste",103, new HashSet<>());

        assertThat(state2.onWindow()).isEmpty();
        assertThat(state2.passed()).isEqualTo(1);
    }

    @Test
    void espectadoresIguaisECanaisDiferentesGeramResultadosDiferentes() {

        DiscontinuityState state = tracker.getDiscontinuitySequenceFor(
                viewerId, "teste",102, Set.of(102));

        assertThat(state.onWindow()).containsExactly(102);
        assertThat(state.passed()).isEqualTo(0) ;

        DiscontinuityState state2 = tracker.getDiscontinuitySequenceFor(
                viewerId, "teste2",103, new HashSet<>());

        assertThat(state2.onWindow()).isEmpty();
        assertThat(state2.passed()).isEqualTo(0);
    }
}
