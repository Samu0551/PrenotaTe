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
import java.util.Arrays;
import java.util.Collections;
import java.util.List;
import java.util.stream.Collectors;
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

class GestioneDocentiTest {

    private static final String EMAIL = "mario.rossi@unisa.it";
    private static final String NUOVA_EMAIL = "mario.verdi@unisa.it";
    private static final String ID_PRENOTAZIONE = "abcdef01-0000-4000-8000-000000000001";
    private static final LocalDateTime ADESSO = LocalDateTime.of(2025, 1, 13, 9, 0);
    private static final Clock CLOCK = Clock.fixed(ADESSO.toInstant(ZoneOffset.UTC), ZoneOffset.UTC);

    @TempDir
    Path directory;

    private Path percorsoArchivio;
    private ArchivioPrenotaTe archivio;
    private GestoreStato gestoreStato;
    private GestioneDocenti servizio;

    @BeforeEach
    void inizializzaServizio() {
        percorsoArchivio = directory.resolve("archivio.json");
        archivio = new ArchivioPrenotaTe(percorsoArchivio);
        gestoreStato = new GestoreStato(archivio);
        servizio = new GestioneDocenti(gestoreStato, CLOCK);
    }

    @Test
    void registraAttivoEConservaIlDocenteAlRicaricamento() {
        servizio.registraDocente("Mario", "Rossi", " MARIO.ROSSI@UNISA.IT ");

        GestioneDocenti riaperto = new GestioneDocenti(new GestoreStato(archivio), CLOCK);
        List<Docente> risultati = riaperto.cercaDocenti(null, null, EMAIL);
        assertEquals(1, risultati.size());
        Docente docente = risultati.get(0);
        assertEquals(EMAIL, docente.getEmail());
        assertEquals("Mario", docente.getNome());
        assertEquals("Rossi", docente.getCognome());
        assertTrue(docente.isAttivo());
    }

    @Test
    void rifiutaDatiInvalidiPrimaDiCreareLArchivio() {
        assertThrows(OperazioneNonConsentitaException.class,
                () -> servizio.registraDocente("Mario", "Rossi", "email-invalida"));

        assertTrue(servizio.cercaDocenti(null, null, null).isEmpty());
        assertFalse(Files.exists(percorsoArchivio));
    }

    @ParameterizedTest
    @ValueSource(booleans = {true, false})
    void rifiutaEmailDuplicateAnchePerDocentiInattivi(boolean attivo) throws IOException {
        servizio.registraDocente("Mario", "Rossi", EMAIL);
        if (!attivo) {
            servizio.eliminaDocente(EMAIL);
        }
        byte[] precedente = Files.readAllBytes(percorsoArchivio);

        assertThrows(OperazioneNonConsentitaException.class,
                () -> servizio.registraDocente("Anna", "Verdi", " MARIO.ROSSI@UNISA.IT "));

        assertEquals(1, gestoreStato.snapshot().getDocenti().size());
        assertEquals(attivo, gestoreStato.snapshot().trovaDocente(EMAIL).get().isAttivo());
        assertArrayEquals(precedente, Files.readAllBytes(percorsoArchivio));
    }

    @Test
    void aggiornaTuttiIDatiETrasferisceLaChiaveSenzaPrenotazioni() {
        servizio.registraDocente("Mario", "Rossi", EMAIL);

        servizio.modificaDocente(" MARIO.ROSSI@UNISA.IT ", "Anna", "Verdi", " MARIO.VERDI@UNISA.IT ");

        StatoPrenotaTe riletto = archivio.carica();
        assertFalse(riletto.trovaDocente(EMAIL).isPresent());
        Docente aggiornato = riletto.trovaDocente(NUOVA_EMAIL).get();
        assertEquals("Anna", aggiornato.getNome());
        assertEquals("Verdi", aggiornato.getCognome());
        assertTrue(aggiornato.isAttivo());
    }

    @ParameterizedTest
    @ValueSource(booleans = {true, false})
    void duranteLaModificaRifiutaEmailRiservataDaUnAltroDocente(boolean attivo) throws IOException {
        servizio.registraDocente("Mario", "Rossi", EMAIL);
        servizio.registraDocente("Anna", "Verdi", NUOVA_EMAIL);
        if (!attivo) {
            servizio.eliminaDocente(NUOVA_EMAIL);
        }
        byte[] precedente = Files.readAllBytes(percorsoArchivio);

        assertThrows(OperazioneNonConsentitaException.class,
                () -> servizio.modificaDocente(EMAIL, "Altro", "Nome", " MARIO.VERDI@UNISA.IT "));

        StatoPrenotaTe snapshot = gestoreStato.snapshot();
        assertEquals(2, snapshot.getDocenti().size());
        Docente originale = snapshot.trovaDocente(EMAIL).get();
        Docente titolareEmail = snapshot.trovaDocente(NUOVA_EMAIL).get();
        assertEquals("Mario", originale.getNome());
        assertEquals("Rossi", originale.getCognome());
        assertEquals("Anna", titolareEmail.getNome());
        assertEquals("Verdi", titolareEmail.getCognome());
        assertEquals(attivo, titolareEmail.isAttivo());
        assertArrayEquals(precedente, Files.readAllBytes(percorsoArchivio));
    }

    @Test
    void conSoloStoricoAggiornaNomeECognomeEConservaIdentitaEStorico() throws IOException {
        servizio.registraDocente("Mario", "Rossi", EMAIL);
        registraPrenotazione(ADESSO.minusHours(1), ADESSO);

        servizio.modificaDocente(EMAIL, "Anna", "Verdi", " MARIO.ROSSI@UNISA.IT ");
        byte[] aggiornato = Files.readAllBytes(percorsoArchivio);
        assertThrows(OperazioneNonConsentitaException.class,
                () -> servizio.modificaDocente(EMAIL, "Altro", "Nome", NUOVA_EMAIL));

        Docente docente = gestoreStato.snapshot().trovaDocente(EMAIL).get();
        assertEquals("Anna", docente.getNome());
        assertEquals("Verdi", docente.getCognome());
        assertFalse(gestoreStato.snapshot().trovaDocente(NUOVA_EMAIL).isPresent());
        assertEquals(EMAIL, archivio.carica().trovaPrenotazione(ID_PRENOTAZIONE).get().getEmailDocente());
        assertArrayEquals(aggiornato, Files.readAllBytes(percorsoArchivio));
    }

    @ParameterizedTest
    @ValueSource(ints = {-15, 15})
    void impedisceModificaEDisattivazioneConPrenotazioniInCorsoOFuture(int anticipoInizio) throws IOException {
        servizio.registraDocente("Mario", "Rossi", EMAIL);
        LocalDateTime inizio = ADESSO.plusMinutes(anticipoInizio);
        registraPrenotazione(inizio, inizio.plusHours(1));
        byte[] precedente = Files.readAllBytes(percorsoArchivio);

        assertThrows(OperazioneNonConsentitaException.class,
                () -> servizio.modificaDocente(EMAIL, "Anna", "Verdi", EMAIL));
        assertThrows(OperazioneNonConsentitaException.class,
                () -> servizio.modificaDocente(EMAIL, "Anna", "Verdi", NUOVA_EMAIL));
        assertThrows(OperazioneNonConsentitaException.class, () -> servizio.eliminaDocente(EMAIL));

        Docente docente = gestoreStato.snapshot().trovaDocente(EMAIL).get();
        assertEquals("Mario", docente.getNome());
        assertTrue(docente.isAttivo());
        assertTrue(gestoreStato.snapshot().trovaPrenotazione(ID_PRENOTAZIONE).isPresent());
        assertArrayEquals(precedente, Files.readAllBytes(percorsoArchivio));
    }

    @Test
    void disattivaAllaFineEsattaERiattivaLoStessoDocenteConLoStorico() throws IOException {
        servizio.registraDocente("Mario", "Rossi", EMAIL);
        registraPrenotazione(ADESSO.minusHours(1), ADESSO);
        servizio.eliminaDocente(" MARIO.ROSSI@UNISA.IT ");
        byte[] disattivato = Files.readAllBytes(percorsoArchivio);

        Docente copia = servizio.trovaDocenteDaRiattivare(" MARIO.ROSSI@UNISA.IT ");
        assertFalse(copia.isAttivo());
        copia.riattiva();
        assertFalse(servizio.trovaDocenteDaRiattivare(EMAIL).isAttivo());
        assertTrue(servizio.cercaDocenti(null, null, EMAIL).isEmpty());
        assertArrayEquals(disattivato, Files.readAllBytes(percorsoArchivio));

        servizio.riattivaDocente(EMAIL);

        StatoPrenotaTe riletto = archivio.carica();
        assertEquals(1, riletto.getDocenti().size());
        assertTrue(riletto.trovaDocente(EMAIL).get().isAttivo());
        assertEquals(EMAIL, riletto.trovaPrenotazione(ID_PRENOTAZIONE).get().getEmailDocente());
        assertThrows(OperazioneNonConsentitaException.class, () -> servizio.trovaDocenteDaRiattivare(EMAIL));
        assertThrows(OperazioneNonConsentitaException.class, () -> servizio.riattivaDocente(EMAIL));
    }

    @Test
    void rifiutaDocentiInesistentiEOperazioniRiservateAgliAttivi() {
        assertThrows(OperazioneNonConsentitaException.class, () -> servizio.trovaDocenteDaRiattivare(EMAIL));
        assertThrows(OperazioneNonConsentitaException.class, () -> servizio.riattivaDocente(EMAIL));
        assertThrows(OperazioneNonConsentitaException.class, () -> servizio.eliminaDocente(EMAIL));
        assertThrows(OperazioneNonConsentitaException.class,
                () -> servizio.modificaDocente(EMAIL, "Anna", "Verdi", EMAIL));
        servizio.registraDocente("Mario", "Rossi", EMAIL);
        servizio.eliminaDocente(EMAIL);

        assertThrows(OperazioneNonConsentitaException.class, () -> servizio.eliminaDocente(EMAIL));
        assertThrows(OperazioneNonConsentitaException.class,
                () -> servizio.modificaDocente(EMAIL, "Anna", "Verdi", EMAIL));
        assertFalse(archivio.carica().trovaDocente(EMAIL).get().isAttivo());
    }

    @Test
    void ricercaSoloGliAttiviInOrdinePerCognomePoiNomeConFiltriInAnd() throws IOException {
        servizio.registraDocente("mario", "Rossi", EMAIL);
        servizio.registraDocente("Maria", "rossi", "maria.rossi@unisa.it");
        servizio.registraDocente("Zoe", "Bianchi", "zoe.bianchi@unisa.it");
        servizio.registraDocente("Marco", "Rossini", "marco.rossini@unisa.it");
        servizio.eliminaDocente("marco.rossini@unisa.it");
        byte[] precedente = Files.readAllBytes(percorsoArchivio);

        assertEquals(Arrays.asList("Zoe", "Maria", "mario"), nomi(servizio.cercaDocenti(null, null, null)));
        assertEquals(Arrays.asList("Maria", "mario"), nomi(servizio.cercaDocenti("MAR", "ROSS", null)));
        assertEquals(Collections.singletonList("mario"),
                nomi(servizio.cercaDocenti("MAR", "ROSS", " MARIO.ROSSI@UNISA.IT ")));
        assertTrue(servizio.cercaDocenti("Zoe", "ROSS", EMAIL).isEmpty());
        assertTrue(servizio.cercaDocenti(null, null, "mario.rossi").isEmpty());
        assertTrue(servizio.cercaDocenti(null, null, "marco.rossini@unisa.it").isEmpty());

        List<Docente> risultati = servizio.cercaDocenti(null, null, EMAIL);
        risultati.get(0).disattiva();
        risultati.clear();
        assertTrue(servizio.cercaDocenti(null, null, EMAIL).get(0).isAttivo());
        assertArrayEquals(precedente, Files.readAllBytes(percorsoArchivio));
    }

    @Test
    void salvataggioFallitoPropagaLErroreELasciaMemoriaEDiscoInvariati() throws IOException {
        servizio.registraDocente("Mario", "Rossi", EMAIL);
        byte[] precedente = Files.readAllBytes(percorsoArchivio);
        PersistenzaException guasto = new PersistenzaException("Scrittura rifiutata", new IOException());
        ArchivioPrenotaTe archivioConGuasto = new ArchivioPrenotaTe(percorsoArchivio) {
            @Override
            public void salva(StatoPrenotaTe stato) {
                throw guasto;
            }
        };
        GestioneDocenti servizioConGuasto = new GestioneDocenti(new GestoreStato(archivioConGuasto), CLOCK);

        PersistenzaException errore = assertThrows(PersistenzaException.class,
                () -> servizioConGuasto.modificaDocente(EMAIL, "Anna", "Verdi", NUOVA_EMAIL));

        assertSame(guasto, errore);
        assertEquals(Collections.singletonList("Mario"), nomi(servizioConGuasto.cercaDocenti(null, null, EMAIL)));
        assertTrue(servizioConGuasto.cercaDocenti(null, null, NUOVA_EMAIL).isEmpty());
        assertArrayEquals(precedente, Files.readAllBytes(percorsoArchivio));
    }

    private void registraPrenotazione(LocalDateTime inizio, LocalDateTime fine) {
        gestoreStato.eseguiModifica(stato -> {
            stato.aggiungiAula(new Aula("A1", "Laboratorio", "F", "0", 10));
            stato.aggiungiPrenotazione(new Prenotazione(
                    ID_PRENOTAZIONE, "A1", EMAIL, "Lezione", "Corso", inizio, fine, null));
            return null;
        });
    }

    private static List<String> nomi(List<Docente> docenti) {
        return docenti.stream().map(Docente::getNome).collect(Collectors.toList());
    }
}
