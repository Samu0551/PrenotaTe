package it.unisa.prenotate.service;

import it.unisa.prenotate.common.OperazioneNonConsentitaException;
import it.unisa.prenotate.common.PersistenzaException;
import it.unisa.prenotate.model.Aula;
import it.unisa.prenotate.model.Docente;
import it.unisa.prenotate.model.Prenotazione;
import it.unisa.prenotate.persistence.ArchivioPrenotaTe;
import it.unisa.prenotate.persistence.GestoreStato;
import it.unisa.prenotate.persistence.StatoPrenotaTe;
import java.io.IOException;
import java.nio.file.Files;
import java.nio.file.Path;
import java.time.Clock;
import java.time.LocalDateTime;
import java.time.ZoneOffset;
import java.util.List;
import org.junit.jupiter.api.BeforeEach;
import org.junit.jupiter.api.Test;
import org.junit.jupiter.api.io.TempDir;
import org.junit.jupiter.params.ParameterizedTest;
import org.junit.jupiter.params.provider.ValueSource;

import static org.junit.jupiter.api.Assertions.assertArrayEquals;
import static org.junit.jupiter.api.Assertions.assertEquals;
import static org.junit.jupiter.api.Assertions.assertFalse;
import static org.junit.jupiter.api.Assertions.assertSame;
import static org.junit.jupiter.api.Assertions.assertThrows;
import static org.junit.jupiter.api.Assertions.assertTrue;

class GestioneAuleTest {

    private static final String ID = "abcdef01-0000-4000-8000-000000000001";
    private static final LocalDateTime ADESSO = LocalDateTime.of(2025, 1, 13, 9, 0);
    private static final Clock CLOCK = Clock.fixed(ADESSO.toInstant(ZoneOffset.UTC), ZoneOffset.UTC);

    @TempDir
    Path directory;

    private Path percorso;
    private ArchivioPrenotaTe archivio;
    private GestoreStato stato;
    private GestioneAule servizio;

    @BeforeEach
    void inizializza() {
        percorso = directory.resolve("archivio.json");
        archivio = new ArchivioPrenotaTe(percorso);
        stato = new GestoreStato(archivio);
        servizio = new GestioneAule(stato, CLOCK);
    }

    @ParameterizedTest
    @ValueSource(booleans = {true, false})
    void registraERiservaIlCodiceAncheDopoLaDisattivazione(boolean attiva) throws IOException {
        servizio.registraAula(" a1 ", "Laboratorio", "F", "0", 1);
        if (!attiva) {
            servizio.eliminaAula("a1");
        }
        byte[] precedente = Files.readAllBytes(percorso);

        assertThrows(OperazioneNonConsentitaException.class,
                () -> servizio.registraAula(" A1 ", "Altra", "G", "1", 10));

        Aula riletta = archivio.carica().trovaAula("A1").get();
        assertEquals("A1", riletta.getCodice());
        assertEquals("Laboratorio", riletta.getNome());
        assertEquals(attiva, riletta.isAttiva());
        assertArrayEquals(precedente, Files.readAllBytes(percorso));
    }

    @ParameterizedTest
    @ValueSource(ints = {0, -1})
    void rifiutaCapienzaNonPositivaSenzaSalvare(int capienza) {
        assertThrows(OperazioneNonConsentitaException.class,
                () -> servizio.registraAula("A1", "Laboratorio", "F", "0", capienza));

        assertFalse(Files.exists(percorso));
        assertTrue(servizio.cercaAule(null, null, null).isEmpty());
    }

    @Test
    void senzaPrenotazioniCambiaTuttiICampiELaChiave() {
        registraAula();

        servizio.modificaAula(" a1 ", " b2 ", "Aula Magna", "H", "2", 40);

        StatoPrenotaTe riletto = archivio.carica();
        assertFalse(riletto.trovaAula("A1").isPresent());
        Aula aggiornata = riletto.trovaAula("B2").get();
        assertEquals("Aula Magna", aggiornata.getNome());
        assertEquals("H", aggiornata.getEdificio());
        assertEquals("2", aggiornata.getPiano());
        assertEquals(40, aggiornata.getCapienza());
        assertTrue(aggiornata.isAttiva());
    }

    @Test
    void modificaRifiutataSeIlCodiceNuovoEInUsoAncheDaUnaInattiva() throws IOException {
        registraAula();
        servizio.registraAula("B2", "Altra", "H", "1", 40);
        servizio.eliminaAula("B2");
        byte[] precedente = Files.readAllBytes(percorso);

        assertThrows(OperazioneNonConsentitaException.class,
                () -> servizio.modificaAula("A1", " b2 ", "Nuova", "G", "2", 30));

        assertEquals("Laboratorio", stato.snapshot().trovaAula("A1").get().getNome());
        assertFalse(stato.snapshot().trovaAula("B2").get().isAttiva());
        assertArrayEquals(precedente, Files.readAllBytes(percorso));
    }

    @Test
    void conStoricoAggiornaSoloIDatiDescrittivi() throws IOException {
        registraAula();
        registraPrenotazione(ADESSO.minusHours(1), ADESSO);
        servizio.modificaAula("A1", " a1 ", "Aula Magna", "H", "1", 10);
        byte[] precedente = Files.readAllBytes(percorso);

        assertThrows(OperazioneNonConsentitaException.class,
                () -> servizio.modificaAula("A1", "B2", "Altra", "G", "2", 10));
        assertThrows(OperazioneNonConsentitaException.class,
                () -> servizio.modificaAula("A1", "A1", "Altra", "G", "2", 11));

        StatoPrenotaTe riletto = archivio.carica();
        Aula aula = riletto.trovaAula("A1").get();
        assertEquals("Aula Magna", aula.getNome());
        assertEquals("H", aula.getEdificio());
        assertEquals("1", aula.getPiano());
        assertEquals(10, aula.getCapienza());
        assertEquals("A1", riletto.trovaPrenotazione(ID).get().getCodiceAula());
        assertArrayEquals(precedente, Files.readAllBytes(percorso));
    }

    @ParameterizedTest
    @ValueSource(ints = {-15, 15})
    void conPrenotazioniNonTerminateRifiutaModificaEDisattivazione(int minuti) throws IOException {
        registraAula();
        LocalDateTime inizio = ADESSO.plusMinutes(minuti);
        registraPrenotazione(inizio, inizio.plusHours(1));
        byte[] precedente = Files.readAllBytes(percorso);

        assertThrows(OperazioneNonConsentitaException.class,
                () -> servizio.modificaAula("A1", "A1", "Nuova", "H", "2", 10));
        assertThrows(OperazioneNonConsentitaException.class, () -> servizio.eliminaAula("A1"));

        Aula aula = stato.snapshot().trovaAula("A1").get();
        assertEquals("Laboratorio", aula.getNome());
        assertTrue(aula.isAttiva());
        assertArrayEquals(precedente, Files.readAllBytes(percorso));
    }

    @Test
    void disattivaAllaFineEsattaERiattivaPreservandoAulaEStorico() throws IOException {
        registraAula();
        registraPrenotazione(ADESSO.minusHours(1), ADESSO);
        servizio.eliminaAula(" a1 ");
        byte[] disattivata = Files.readAllBytes(percorso);

        Aula copia = servizio.trovaAulaDaRiattivare(" a1 ");
        assertFalse(copia.isAttiva());
        copia.riattiva();
        assertFalse(servizio.trovaAulaDaRiattivare("A1").isAttiva());
        assertTrue(servizio.cercaAule(null, null, null).isEmpty());
        assertArrayEquals(disattivata, Files.readAllBytes(percorso));

        servizio.riattivaAula("A1");

        StatoPrenotaTe riletto = archivio.carica();
        assertEquals(1, riletto.getAule().size());
        assertTrue(riletto.trovaAula("A1").get().isAttiva());
        assertEquals("A1", riletto.trovaPrenotazione(ID).get().getCodiceAula());
        assertThrows(OperazioneNonConsentitaException.class, () -> servizio.trovaAulaDaRiattivare("A1"));
        assertThrows(OperazioneNonConsentitaException.class, () -> servizio.riattivaAula("A1"));
    }

    @Test
    void cercaSoloAttiveConFiltriInAndELimiteInclusivo() {
        registraAula();
        servizio.registraAula("A10", "Laboratorio Grande", "F", "1", 20);
        servizio.registraAula("B1", "Laboratorio Chiuso", "F", "0", 50);
        servizio.eliminaAula("B1");

        assertEquals(2, servizio.cercaAule(null, null, null).size());
        assertEquals(2, servizio.cercaAule(null, null, 0).size());
        assertEquals("A1", servizio.cercaAule("BORA", " a1 ", 10).get(0).getCodice());
        assertTrue(servizio.cercaAule("BORA", "A1", 11).isEmpty());
        assertTrue(servizio.cercaAule("Magna", "A1", 0).isEmpty());
        assertTrue(servizio.cercaAule(null, "B1", null).isEmpty());
        assertThrows(OperazioneNonConsentitaException.class, () -> servizio.cercaAule(null, null, -1));

        List<Aula> risultati = servizio.cercaAule(null, "A1", null);
        risultati.get(0).disattiva();
        risultati.clear();
        assertTrue(servizio.cercaAule(null, "A1", null).get(0).isAttiva());
    }

    @Test
    void propagaIlGuastoDiSalvataggioEConservaMemoriaEDisco() throws IOException {
        registraAula();
        byte[] precedente = Files.readAllBytes(percorso);
        PersistenzaException guasto = new PersistenzaException("Scrittura rifiutata", new IOException());
        GestoreStato statoConGuasto = new GestoreStato(new ArchivioPrenotaTe(percorso) {
            @Override
            public void salva(StatoPrenotaTe candidato) {
                throw guasto;
            }
        });
        GestioneAule servizioConGuasto = new GestioneAule(statoConGuasto, CLOCK);

        assertSame(guasto, assertThrows(PersistenzaException.class, () -> servizioConGuasto.eliminaAula("A1")));

        assertTrue(statoConGuasto.snapshot().trovaAula("A1").get().isAttiva());
        assertArrayEquals(precedente, Files.readAllBytes(percorso));
    }

    private void registraAula() {
        servizio.registraAula("A1", "Laboratorio", "F", "0", 10);
    }

    private void registraPrenotazione(LocalDateTime inizio, LocalDateTime fine) {
        stato.eseguiModifica(candidato -> {
            candidato.aggiungiDocente(new Docente("Mario", "Rossi", "mario@unisa.it"));
            candidato.aggiungiPrenotazione(new Prenotazione(
                    ID, "A1", "mario@unisa.it", "Lezione", "Corso", inizio, fine, null));
            return null;
        });
    }
}
