package it.unisa.prenotate.model;

import it.unisa.prenotate.common.OperazioneNonConsentitaException;
import java.time.LocalDateTime;
import org.junit.jupiter.api.Test;
import org.junit.jupiter.params.ParameterizedTest;
import org.junit.jupiter.params.provider.NullAndEmptySource;
import org.junit.jupiter.params.provider.ValueSource;

import static org.junit.jupiter.api.Assertions.assertEquals;
import static org.junit.jupiter.api.Assertions.assertNull;
import static org.junit.jupiter.api.Assertions.assertThrows;

class PrenotazioneTest {

    private static final String ID = "abcdef01-0000-4000-8000-000000000001";
    private static final String ID_SERIE = "abcdef02-0000-4000-8000-000000000002";
    private static final LocalDateTime INIZIO = LocalDateTime.of(2001, 1, 12, 9, 0);
    private static final LocalDateTime FINE = INIZIO.plusHours(1);

    @Test
    void creaUnaPrenotazioneStoricaSingolaConRiferimentiNormalizzati() {
        Prenotazione prenotazione = new Prenotazione(ID, " a1 ", " I.VERDI@ATENEO.IT ",
                "Lezione", "Ingegneria del Software", INIZIO, FINE, null);

        assertEquals(ID, prenotazione.getId());
        assertEquals("A1", prenotazione.getCodiceAula());
        assertEquals("i.verdi@ateneo.it", prenotazione.getEmailDocente());
        assertEquals("Lezione", prenotazione.getTipoAttivita());
        assertEquals("Ingegneria del Software", prenotazione.getDenominazione());
        assertEquals(INIZIO, prenotazione.getInizio());
        assertEquals(FINE, prenotazione.getFine());
        assertNull(prenotazione.getIdSerie());
    }

    @Test
    void conservaInFormaCanonicaGliUuidDiUnaOccorrenza() {
        Prenotazione prenotazione = new Prenotazione("ABCDEF01-0000-4000-8000-000000000001",
                "A1", "i@ateneo.it", "Lezione", "Ingegneria del Software", INIZIO, FINE,
                "ABCDEF02-0000-4000-8000-000000000002");

        assertEquals(ID, prenotazione.getId());
        assertEquals(ID_SERIE, prenotazione.getIdSerie());
    }

    @Test
    void ammetteUnIntervalloPositivoDiUnNanosecondo() {
        LocalDateTime fine = INIZIO.plusNanos(1);

        Prenotazione prenotazione = prenotazione(ID, null, INIZIO, fine);

        assertEquals(fine, prenotazione.getFine());
    }

    @ParameterizedTest
    @NullAndEmptySource
    @ValueSource(strings = {"1-2-3-4-5", "abcdef01-0000-4000-8000-00000000000z",
        "0abcdef01-000-4000-8000-000000000001"})
    void rifiutaUnIdPrenotazioneInvalido(String id) {
        assertThrows(OperazioneNonConsentitaException.class, () -> prenotazione(id, null, INIZIO, FINE));
    }

    @ParameterizedTest
    @ValueSource(strings = {"", "1-2-3-4-5", "abcdef02-0000-4000-8000-00000000000z"})
    void rifiutaUnIdSerieNonNulloMaInvalido(String idSerie) {
        assertThrows(OperazioneNonConsentitaException.class, () -> prenotazione(ID, idSerie, INIZIO, FINE));
    }

    @ParameterizedTest
    @NullAndEmptySource
    @ValueSource(strings = {" \t", "\u2003"})
    void rifiutaRiferimentiOTestiObbligatoriNulliOBianchi(String campo) {
        assertThrows(OperazioneNonConsentitaException.class,
                () -> new Prenotazione(ID, campo, "i@ateneo.it", "Lezione", "Corso", INIZIO, FINE, null));
        assertThrows(OperazioneNonConsentitaException.class,
                () -> new Prenotazione(ID, "A1", campo, "Lezione", "Corso", INIZIO, FINE, null));
        assertThrows(OperazioneNonConsentitaException.class,
                () -> new Prenotazione(ID, "A1", "i@ateneo.it", campo, "Corso", INIZIO, FINE, null));
        assertThrows(OperazioneNonConsentitaException.class,
                () -> new Prenotazione(ID, "A1", "i@ateneo.it", "Lezione", campo, INIZIO, FINE, null));
    }

    @Test
    void rifiutaEstremiNulli() {
        assertThrows(OperazioneNonConsentitaException.class, () -> prenotazione(ID, null, null, FINE));
        assertThrows(OperazioneNonConsentitaException.class, () -> prenotazione(ID, null, INIZIO, null));
    }

    @Test
    void rifiutaFineUgualeOPrecedenteAllInizio() {
        assertThrows(OperazioneNonConsentitaException.class, () -> prenotazione(ID, null, INIZIO, INIZIO));
        assertThrows(OperazioneNonConsentitaException.class,
                () -> prenotazione(ID, null, INIZIO, INIZIO.minusMinutes(1)));
    }

    @Test
    void rifiutaIlPassaggioAllaGiornataSuccessivaAncheDiUnNanosecondo() {
        LocalDateTime mezzanotte = INIZIO.toLocalDate().plusDays(1).atStartOfDay();

        assertThrows(OperazioneNonConsentitaException.class,
                () -> prenotazione(ID, null, mezzanotte.minusNanos(1), mezzanotte));
    }

    private static Prenotazione prenotazione(String id, String idSerie, LocalDateTime inizio, LocalDateTime fine) {
        return new Prenotazione(id, "A1", "i@ateneo.it", "Lezione", "Corso", inizio, fine, idSerie);
    }
}

//ciaooo