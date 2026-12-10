package it.unisa.prenotate.common;

import java.time.LocalDateTime;
import java.util.ArrayList;
import java.util.Arrays;
import java.util.Collections;
import java.util.List;
import org.junit.jupiter.api.Test;

import static org.junit.jupiter.api.Assertions.assertEquals;
import static org.junit.jupiter.api.Assertions.assertThrows;
import static org.junit.jupiter.api.Assertions.assertTrue;

class EsitoCancellazioneSerieTest {

    private static final LocalDateTime PRIMA = LocalDateTime.of(2025, 1, 13, 9, 0);
    private static final LocalDateTime SECONDA = PRIMA.plusWeeks(1);

    @Test
    void rappresentaTutteLeOccorrenzeCancellate() {
        List<LocalDateTime> orari = Arrays.asList(PRIMA, SECONDA);

        EsitoCancellazioneSerie esito = new EsitoCancellazioneSerie(orari, Collections.emptyList());

        assertEquals(orari, esito.getCancellate());
        assertTrue(esito.getMantenute().isEmpty());
    }

    @Test
    void rappresentaUnaCancellazioneParziale() {
        List<LocalDateTime> cancellate = Collections.singletonList(SECONDA);
        List<LocalDateTime> mantenute = Collections.singletonList(PRIMA);

        EsitoCancellazioneSerie esito = new EsitoCancellazioneSerie(cancellate, mantenute);

        assertEquals(cancellate, esito.getCancellate());
        assertEquals(mantenute, esito.getMantenute());
    }

    @Test
    void rappresentaTutteLeOccorrenzeMantenute() {
        List<LocalDateTime> orari = Arrays.asList(PRIMA, SECONDA);

        EsitoCancellazioneSerie esito = new EsitoCancellazioneSerie(Collections.emptyList(), orari);

        assertTrue(esito.getCancellate().isEmpty());
        assertEquals(orari, esito.getMantenute());
    }

    @Test
    void ammetteEntrambeLeListeVuote() {
        EsitoCancellazioneSerie esito = new EsitoCancellazioneSerie(
                Collections.emptyList(), Collections.emptyList());

        assertTrue(esito.getCancellate().isEmpty());
        assertTrue(esito.getMantenute().isEmpty());
    }

    @Test
    void rifiutaListeNulle() {
        List<LocalDateTime> vuota = Collections.emptyList();

        assertThrows(IllegalArgumentException.class, () -> new EsitoCancellazioneSerie(null, vuota));
        assertThrows(IllegalArgumentException.class, () -> new EsitoCancellazioneSerie(vuota, null));
    }

    @Test
    void rifiutaElementiNulliInEntrambeLeListe() {
        List<LocalDateTime> vuota = Collections.emptyList();
        List<LocalDateTime> conElementoNullo = Arrays.asList(PRIMA, null);

        assertThrows(IllegalArgumentException.class,
                () -> new EsitoCancellazioneSerie(conElementoNullo, vuota));
        assertThrows(IllegalArgumentException.class,
                () -> new EsitoCancellazioneSerie(vuota, conElementoNullo));
    }

    @Test
    void rifiutaOrariUgualiPresentiInEntrambeLeListe() {
        List<LocalDateTime> cancellate = Arrays.asList(PRIMA, SECONDA);
        List<LocalDateTime> mantenute = Collections.singletonList(LocalDateTime.of(2025, 1, 13, 9, 0));

        assertThrows(IllegalArgumentException.class,
                () -> new EsitoCancellazioneSerie(cancellate, mantenute));
    }

    @Test
    void conservaOrdineEDuplicatiInterniEUsaCopieDifensive() {
        List<LocalDateTime> orari = Arrays.asList(SECONDA, PRIMA, SECONDA);
        List<LocalDateTime> cancellate = new ArrayList<>(orari);
        List<LocalDateTime> mantenute = new ArrayList<>(Collections.singletonList(PRIMA.plusWeeks(2)));
        EsitoCancellazioneSerie esito = new EsitoCancellazioneSerie(cancellate, mantenute);

        cancellate.clear();
        mantenute.set(0, PRIMA);

        assertEquals(orari, esito.getCancellate());
        assertEquals(Collections.singletonList(PRIMA.plusWeeks(2)), esito.getMantenute());
    }

    @Test
    void impedisceDiModificareLeListeRestituite() {
        EsitoCancellazioneSerie esito = new EsitoCancellazioneSerie(
                Collections.singletonList(SECONDA), Collections.singletonList(PRIMA));

        assertThrows(UnsupportedOperationException.class, () -> esito.getCancellate().clear());
        assertThrows(UnsupportedOperationException.class, () -> esito.getMantenute().set(0, SECONDA));
    }
}

//ciaooo