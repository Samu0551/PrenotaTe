package it.unisa.prenotate.persistence;

import it.unisa.prenotate.common.OperazioneNonConsentitaException;
import it.unisa.prenotate.model.Aula;
import it.unisa.prenotate.model.Docente;
import it.unisa.prenotate.model.Prenotazione;
import it.unisa.prenotate.model.SeriePrenotazioni;
import java.time.LocalDate;
import java.time.LocalDateTime;
import org.junit.jupiter.api.Test;

import static org.junit.jupiter.api.Assertions.*;

class StatoPrenotaTeTest {

    private static final String EMAIL = "mario.rossi@unisa.it";
    private static final String ALTRA_EMAIL = "anna.verdi@unisa.it";
    private static final String ID_PRENOTAZIONE = "abcdef01-0000-4000-8000-000000000001";
    private static final String ID_SERIE = "abcdef01-0000-4000-8000-000000000002";
    private static final LocalDate DATA = LocalDate.of(2025, 1, 10);

    @Test
    void inizializzaQuattroCollezioniVuote() {
        StatoPrenotaTe stato = new StatoPrenotaTe();

        assertTrue(stato.getDocenti().isEmpty());
        assertTrue(stato.getAule().isEmpty());
        assertTrue(stato.getPrenotazioni().isEmpty());
        assertTrue(stato.getSerie().isEmpty());
    }

    @Test
    void cercaTutteLeEntitaConChiaviNormalizzate() {
        StatoPrenotaTe stato = statoPopolato();

        assertEquals(EMAIL, stato.trovaDocente(" Mario.Rossi@UNISA.IT ").get().getEmail());
        assertEquals("A1", stato.trovaAula(" a1 ").get().getCodice());
        assertEquals(ID_PRENOTAZIONE,
                stato.trovaPrenotazione(" ABCDEF01-0000-4000-8000-000000000001 ").get().getId());
        assertEquals(ID_SERIE, stato.trovaSerie(" ABCDEF01-0000-4000-8000-000000000002 ").get().getId());
    }

    @Test
    void restituisceOptionalVuotiPerChiaviAssenti() {
        StatoPrenotaTe stato = new StatoPrenotaTe();

        assertFalse(stato.trovaDocente(EMAIL).isPresent());
        assertFalse(stato.trovaAula("A1").isPresent());
        assertFalse(stato.trovaPrenotazione(ID_PRENOTAZIONE).isPresent());
        assertFalse(stato.trovaSerie(ID_SERIE).isPresent());
    }

    @Test
    void rifiutaNullEBianchiSenzaInserireEntita() {
        StatoPrenotaTe stato = new StatoPrenotaTe();

        assertThrows(OperazioneNonConsentitaException.class, () -> new StatoPrenotaTe(null));
        assertThrows(OperazioneNonConsentitaException.class, () -> stato.aggiungiDocente(null));
        assertThrows(OperazioneNonConsentitaException.class, () -> stato.aggiungiAula(null));
        assertThrows(OperazioneNonConsentitaException.class, () -> stato.aggiungiPrenotazione(null));
        assertThrows(OperazioneNonConsentitaException.class, () -> stato.aggiungiSerie(null));
        assertThrows(OperazioneNonConsentitaException.class, () -> stato.trovaDocente(null));
        assertThrows(OperazioneNonConsentitaException.class, () -> stato.trovaAula(" \t"));
        assertThrows(OperazioneNonConsentitaException.class, () -> stato.trovaPrenotazione(null));
        assertThrows(OperazioneNonConsentitaException.class, () -> stato.trovaSerie(" \t"));
        assertTrue(stato.getDocenti().isEmpty());
        assertTrue(stato.getAule().isEmpty());
        assertTrue(stato.getPrenotazioni().isEmpty());
        assertTrue(stato.getSerie().isEmpty());
    }

    @Test
    void rifiutaDuplicatiAncheQuandoLeAnagraficheSonoInattive() {
        StatoPrenotaTe stato = statoPopolato();
        stato.sostituisciDocente(EMAIL, new Docente("Mario", "Rossi", EMAIL, false));
        stato.sostituisciAula("A1", new Aula("A1", "Laboratorio", "F", "0", 1, false));
        Prenotazione prenotazione = stato.getPrenotazioni().get(0);
        SeriePrenotazioni serie = stato.getSerie().get(0);

        assertThrows(OperazioneNonConsentitaException.class,
                () -> stato.aggiungiDocente(new Docente("Anna", "Verdi", " MARIO.ROSSI@UNISA.IT ")));
        assertThrows(OperazioneNonConsentitaException.class, () -> stato.aggiungiAula(aula(" a1 ")));
        assertThrows(OperazioneNonConsentitaException.class, () -> stato.aggiungiPrenotazione(prenotazione));
        assertThrows(OperazioneNonConsentitaException.class, () -> stato.aggiungiSerie(serie));

        assertFalse(stato.getDocenti().get(0).isAttivo());
        assertFalse(stato.getAule().get(0).isAttiva());
        assertEquals(1, stato.getPrenotazioni().size());
        assertEquals(1, stato.getSerie().size());
    }

    @Test
    void sostituisceConLaStessaChiaveEAggiornaLeChiaviCambiate() {
        StatoPrenotaTe stato = statoPopolato();

        stato.sostituisciDocente(EMAIL, new Docente("Anna", "Rossi", EMAIL));
        stato.sostituisciAula("A1", new Aula("A1", "Laboratorio", "F", "0", 2));
        assertEquals("Anna", stato.trovaDocente(EMAIL).get().getNome());
        assertEquals(2, stato.trovaAula("A1").get().getCapienza());

        stato.sostituisciDocente(" Mario.Rossi@UNISA.IT ", new Docente("Anna", "Verdi", ALTRA_EMAIL));
        stato.sostituisciAula(" a1 ", aula("a2"));

        assertFalse(stato.trovaDocente(EMAIL).isPresent());
        assertFalse(stato.trovaAula("A1").isPresent());
        assertTrue(stato.trovaDocente(ALTRA_EMAIL).isPresent());
        assertTrue(stato.trovaAula("A2").isPresent());
    }

    @Test
    void conservaLeAnagraficheSeLaSostituzioneNonEValida() {
        StatoPrenotaTe stato = statoPopolato();
        Docente anna = new Docente("Anna", "Verdi", ALTRA_EMAIL);
        Aula altraAula = aula("A2");
        stato.aggiungiDocente(anna);
        stato.aggiungiAula(altraAula);

        assertThrows(OperazioneNonConsentitaException.class, () -> stato.sostituisciDocente(EMAIL, anna));
        assertThrows(OperazioneNonConsentitaException.class, () -> stato.sostituisciAula("A1", altraAula));
        assertThrows(OperazioneNonConsentitaException.class, () -> stato.sostituisciDocente(EMAIL, null));
        assertThrows(OperazioneNonConsentitaException.class, () -> stato.sostituisciAula("A3", aula("A4")));

        assertEquals("Mario", stato.trovaDocente(EMAIL).get().getNome());
        assertEquals("Anna", stato.trovaDocente(ALTRA_EMAIL).get().getNome());
        assertTrue(stato.trovaAula("A1").isPresent());
        assertTrue(stato.trovaAula("A2").isPresent());
        assertFalse(stato.trovaAula("A4").isPresent());
    }

    @Test
    void rimuoveSoloLaPrenotazioneERifiutaUnaSecondaRimozione() {
        StatoPrenotaTe stato = statoPopolato();

        stato.rimuoviPrenotazione(ID_PRENOTAZIONE);

        assertFalse(stato.trovaPrenotazione(ID_PRENOTAZIONE).isPresent());
        assertThrows(OperazioneNonConsentitaException.class, () -> stato.rimuoviPrenotazione(ID_PRENOTAZIONE));
        assertEquals(1, stato.getSerie().size());
        assertEquals(1, stato.getDocenti().size());
        assertEquals(1, stato.getAule().size());
    }

    @Test
    void copiaAnagraficheInInserimentoSostituzioneERicerca() {
        StatoPrenotaTe stato = new StatoPrenotaTe();
        Docente docente = new Docente("Mario", "Rossi", EMAIL);
        Aula aula = aula("A1");
        stato.aggiungiDocente(docente);
        stato.aggiungiAula(aula);

        docente.disattiva();
        aula.disattiva();
        assertTrue(stato.trovaDocente(EMAIL).get().isAttivo());
        assertTrue(stato.trovaAula("A1").get().isAttiva());

        stato.sostituisciDocente(EMAIL, docente);
        stato.sostituisciAula("A1", aula);
        docente.riattiva();
        aula.riattiva();
        stato.trovaDocente(EMAIL).get().riattiva();
        stato.trovaAula("A1").get().riattiva();
        stato.getDocenti().get(0).riattiva();
        stato.getAule().get(0).riattiva();

        assertFalse(stato.trovaDocente(EMAIL).get().isAttivo());
        assertFalse(stato.trovaAula("A1").get().isAttiva());
    }

    @Test
    void restituisceListeIndipendenti() {
        StatoPrenotaTe stato = statoPopolato();

        stato.getDocenti().clear();
        stato.getAule().clear();
        stato.getPrenotazioni().clear();
        stato.getSerie().clear();

        assertEquals(1, stato.getDocenti().size());
        assertEquals(1, stato.getAule().size());
        assertEquals(1, stato.getPrenotazioni().size());
        assertEquals(1, stato.getSerie().size());
    }

    @Test
    void leModificheDellaCopiaNonAlteranoLoStatoSorgente() {
        StatoPrenotaTe originale = statoPopolato();
        StatoPrenotaTe copia = new StatoPrenotaTe(originale);

        copia.sostituisciDocente(EMAIL, new Docente("Anna", "Verdi", ALTRA_EMAIL));
        copia.sostituisciAula("A1", aula("A2"));
        copia.rimuoviPrenotazione(ID_PRENOTAZIONE);
        copia.aggiungiSerie(new SeriePrenotazioni(ID_PRENOTAZIONE, DATA, DATA.plusDays(7)));

        assertTrue(originale.trovaDocente(EMAIL).isPresent());
        assertTrue(originale.trovaAula("A1").isPresent());
        assertTrue(originale.trovaPrenotazione(ID_PRENOTAZIONE).isPresent());
        assertEquals(1, originale.getSerie().size());
        assertFalse(copia.trovaDocente(EMAIL).isPresent());
    }

    private static StatoPrenotaTe statoPopolato() {
        StatoPrenotaTe stato = new StatoPrenotaTe();
        stato.aggiungiDocente(new Docente("Mario", "Rossi", EMAIL));
        stato.aggiungiAula(aula("A1"));
        stato.aggiungiSerie(new SeriePrenotazioni(ID_SERIE, DATA, DATA.plusDays(7)));
        LocalDateTime inizio = DATA.atTime(9, 0);
        stato.aggiungiPrenotazione(new Prenotazione(ID_PRENOTAZIONE, "A1", EMAIL,
                "Lezione", "Ingegneria del Software", inizio, inizio.plusHours(1), ID_SERIE));
        return stato;
    }

    private static Aula aula(String codice) {
        return new Aula(codice, "Laboratorio", "F", "0", 1);
    }
}
