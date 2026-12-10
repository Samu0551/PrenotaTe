package it.unisa.prenotate.model;

import it.unisa.prenotate.common.OperazioneNonConsentitaException;
import java.time.LocalDate;
import org.junit.jupiter.api.Test;
import org.junit.jupiter.params.ParameterizedTest;
import org.junit.jupiter.params.provider.NullAndEmptySource;
import org.junit.jupiter.params.provider.ValueSource;

import static org.junit.jupiter.api.Assertions.assertEquals;
import static org.junit.jupiter.api.Assertions.assertThrows;

class SeriePrenotazioniTest {

    private static final String ID = "abcdef01-0000-4000-8000-000000000001";
    private static final LocalDate INIZIO = LocalDate.of(2024, 2, 27);

    @Test
    void accettaIlTermineMinimoInclusivoEConservaLIdentificativo() {
        LocalDate fine = INIZIO.plusDays(7);

        SeriePrenotazioni serie = new SeriePrenotazioni(ID, INIZIO, fine);

        assertEquals(ID, serie.getId());
        assertEquals(INIZIO, serie.getDataInizio());
        assertEquals(fine, serie.getDataFineInclusiva());
    }

    @Test
    void conservaIlTermineAncheQuandoNonCoincideConUnaRicorrenza() {
        LocalDate fine = INIZIO.plusDays(10);

        SeriePrenotazioni serie = new SeriePrenotazioni(
                "ABCDEF01-0000-4000-8000-000000000001", INIZIO, fine);

        assertEquals(ID, serie.getId());
        assertEquals(fine, serie.getDataFineInclusiva());
    }

    @Test
    void gestisceDateVicinoAlMassimoSenzaSuperareIlLimite() {
        LocalDate fine = LocalDate.MAX;
        LocalDate inizio = fine.minusDays(7);

        SeriePrenotazioni serie = new SeriePrenotazioni(ID, inizio, fine);

        assertEquals(fine, serie.getDataFineInclusiva());
        assertThrows(OperazioneNonConsentitaException.class,
                () -> new SeriePrenotazioni(ID, inizio.plusDays(1), fine));
    }

    @Test
    void rifiutaDateMancanti() {
        assertThrows(OperazioneNonConsentitaException.class,
                () -> new SeriePrenotazioni(ID, null, INIZIO.plusDays(7)));
        assertThrows(OperazioneNonConsentitaException.class,
                () -> new SeriePrenotazioni(ID, INIZIO, null));
    }

    @ParameterizedTest
    @ValueSource(ints = {-7, 0, 6})
    void rifiutaIntervalliCheNonPermettonoDueOccorrenze(int giorni) {
        LocalDate fine = INIZIO.plusDays(giorni);

        assertThrows(OperazioneNonConsentitaException.class,
                () -> new SeriePrenotazioni(ID, INIZIO, fine));
    }

    @ParameterizedTest
    @NullAndEmptySource
    @ValueSource(strings = {"1-2-3-4-5", "abcdef01-0000-4000-8000-00000000000z",
        "0abcdef01-000-4000-8000-000000000001"})
    void rifiutaIdentificativiInvalidi(String id) {
        LocalDate fine = INIZIO.plusDays(7);

        assertThrows(OperazioneNonConsentitaException.class,
                () -> new SeriePrenotazioni(id, INIZIO, fine));
    }
}


//ciaooo