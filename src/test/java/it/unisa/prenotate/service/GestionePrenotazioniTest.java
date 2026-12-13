package it.unisa.prenotate.service;

import it.unisa.prenotate.common.EsitoCancellazioneSerie;
import it.unisa.prenotate.common.OperazioneNonConsentitaException;
import it.unisa.prenotate.common.PersistenzaException;
import it.unisa.prenotate.model.Aula;
import it.unisa.prenotate.model.Docente;
import it.unisa.prenotate.model.Prenotazione;
import it.unisa.prenotate.model.SeriePrenotazioni;
import it.unisa.prenotate.persistence.ArchivioPrenotaTe;
import it.unisa.prenotate.persistence.GestoreStato;
import it.unisa.prenotate.persistence.StatoPrenotaTe;
import java.io.IOException;
import java.nio.file.Files;
import java.nio.file.Path;
import java.time.Clock;
import java.time.LocalDate;
import java.time.LocalDateTime;
import java.time.ZoneOffset;
import java.util.Arrays;
import java.util.Collections;
import java.util.Comparator;
import java.util.HashSet;
import java.util.List;
import java.util.UUID;
import java.util.stream.Collectors;
import org.junit.jupiter.api.BeforeEach;
import org.junit.jupiter.api.Test;
import org.junit.jupiter.api.io.TempDir;
import org.junit.jupiter.params.ParameterizedTest;
import org.junit.jupiter.params.provider.CsvSource;
import org.junit.jupiter.params.provider.ValueSource;

import static org.junit.jupiter.api.Assertions.assertArrayEquals;
import static org.junit.jupiter.api.Assertions.assertEquals;
import static org.junit.jupiter.api.Assertions.assertFalse;
import static org.junit.jupiter.api.Assertions.assertNull;
import static org.junit.jupiter.api.Assertions.assertThrows;
import static org.junit.jupiter.api.Assertions.assertTrue;

class GestionePrenotazioniTest {

    private static final String MARIO = "mario@unisa.it";
    private static final String ANNA = "anna@unisa.it";
    private static final LocalDateTime ADESSO = LocalDateTime.of(2025, 1, 13, 9, 0);
    private static final LocalDateTime INIZIO = ADESSO.plusHours(1);

    @TempDir
    Path directory;

    private Path percorso;
    private ArchivioPrenotaTe archivio;
    private GestoreStato stato;
    private GestionePrenotazioni servizio;

    @BeforeEach
    void inizializzaAnagrafiche() {
        percorso = directory.resolve("archivio.json");
        archivio = new ArchivioPrenotaTe(percorso);
        stato = new GestoreStato(archivio);
        servizio = servizioAlle(ADESSO);
        stato.eseguiModifica(candidato -> {
            candidato.aggiungiAula(new Aula("A1", "Laboratorio", "F", "0", 20));
            candidato.aggiungiAula(new Aula("A2", "Aula piccola", "F", "0", 10));
            candidato.aggiungiAula(new Aula("A3", "Aula chiusa", "F", "0", 30, false));
            candidato.aggiungiDocente(new Docente("Mario", "Rossi", MARIO));
            candidato.aggiungiDocente(new Docente("Anna", "Verdi", ANNA));
            candidato.aggiungiDocente(new Docente("Luca", "Bianchi", "luca@unisa.it", false));
            return null;
        });
    }

    @ParameterizedTest
    @CsvSource({"29,false", "30,true", "31,true"})
    void registrazioneRispettaIlLimiteInclusivoEConservaLaSingola(int minuti, boolean ammessa) throws IOException {
        LocalDateTime inizio = ADESSO.plusMinutes(minuti);
        byte[] precedente = Files.readAllBytes(percorso);

        if (ammessa) {
            String id = singola(servizio, " a1 ", " MARIO@UNISA.IT ", inizio);
            Prenotazione riletta = archivio.carica().trovaPrenotazione(id).get();
            assertEquals(UUID.fromString(id).toString(), id);
            assertEquals("A1", riletta.getCodiceAula());
            assertEquals(MARIO, riletta.getEmailDocente());
            assertEquals(inizio, riletta.getInizio());
            assertNull(riletta.getIdSerie());
        } else {
            assertThrows(OperazioneNonConsentitaException.class, () -> singola(servizio, "A1", MARIO, inizio));
            assertTrue(stato.snapshot().getPrenotazioni().isEmpty());
            assertArrayEquals(precedente, Files.readAllBytes(percorso));
        }
    }

    @ParameterizedTest
    @CsvSource({"A0,mario@unisa.it", "A3,mario@unisa.it", "A1,inesistente@unisa.it", "A1,luca@unisa.it"})
    void richiedeAulaEDocenteEsistentiEAttivi(String codice, String email) {
        assertThrows(OperazioneNonConsentitaException.class, () -> singola(servizio, codice, email, INIZIO));
        assertTrue(stato.snapshot().getPrenotazioni().isEmpty());
    }

    @Test
    void rifiutaTestiInvalidiEIntervalliNulliNonPositiviOltreMezzanotte() throws IOException {
        byte[] precedente = Files.readAllBytes(percorso);

        assertThrows(OperazioneNonConsentitaException.class, () -> servizio.registraSingola(
                "A1", MARIO, " ", "Corso", INIZIO, INIZIO.plusHours(1)));
        assertThrows(OperazioneNonConsentitaException.class, () -> servizio.registraSingola(
                "A1", MARIO, "Lezione", null, INIZIO, INIZIO.plusHours(1)));
        for (LocalDateTime fine : Arrays.asList(null, INIZIO, INIZIO.minusMinutes(1), INIZIO.plusDays(1))) {
            assertThrows(OperazioneNonConsentitaException.class,
                    () -> servizio.registraSingola("A1", MARIO, "Lezione", "Corso", INIZIO, fine));
        }
        assertThrows(OperazioneNonConsentitaException.class,
                () -> servizio.cercaAuleDisponibili(null, INIZIO, 0));
        assertThrows(OperazioneNonConsentitaException.class,
                () -> servizio.cercaAuleDisponibili(INIZIO, INIZIO.plusHours(1), -1));
        assertArrayEquals(precedente, Files.readAllBytes(percorso));
    }

    @ParameterizedTest
    @CsvSource({
        "A1,anna@unisa.it,30,90,true",
        "A2,mario@unisa.it,10,20,true",
        "A1,mario@unisa.it,0,60,true",
        "A1,anna@unisa.it,-15,75,true",
        "A2,anna@unisa.it,0,60,false",
        "A1,mario@unisa.it,60,90,false",
        "A1,mario@unisa.it,-30,0,false"
    })
    void sovrapposizioneBloccaQuandoAulaODocenteCoincidono(
            String aula, String email, int offsetInizio, int offsetFine, boolean conflitto) throws IOException {
        singola(servizio, "A1", MARIO, INIZIO);
        byte[] precedente = Files.readAllBytes(percorso);
        LocalDateTime inizio = INIZIO.plusMinutes(offsetInizio);
        LocalDateTime fine = INIZIO.plusMinutes(offsetFine);

        if (conflitto) {
            assertThrows(OperazioneNonConsentitaException.class,
                    () -> servizio.registraSingola(aula, email, "Lezione", "Altro", inizio, fine));
            assertEquals(1, stato.snapshot().getPrenotazioni().size());
            assertArrayEquals(precedente, Files.readAllBytes(percorso));
        } else {
            servizio.registraSingola(aula, email, "Lezione", "Altro", inizio, fine);
            assertEquals(2, archivio.carica().getPrenotazioni().size());
        }
    }

    @ParameterizedTest
    @CsvSource({"6,0", "7,2", "10,2", "14,3"})
    void registraTutteLeOccorrenzeConIdDistintiETermineInclusivo(int giorni, int numero) throws IOException {
        LocalDate termine = INIZIO.toLocalDate().plusDays(giorni);
        byte[] precedente = Files.readAllBytes(percorso);
        if (numero == 0) {
            assertThrows(OperazioneNonConsentitaException.class, () -> serie(servizio, INIZIO, termine));
            assertTrue(stato.snapshot().getSerie().isEmpty());
            assertTrue(stato.snapshot().getPrenotazioni().isEmpty());
            assertArrayEquals(precedente, Files.readAllBytes(percorso));
            return;
        }

        String idSerie = serie(servizio, INIZIO, termine);

        assertEquals(UUID.fromString(idSerie).toString(), idSerie);
        StatoPrenotaTe riletto = archivio.carica();
        SeriePrenotazioni salvata = riletto.trovaSerie(idSerie).get();
        assertEquals(termine, salvata.getDataFineInclusiva());
        List<Prenotazione> occorrenze = occorrenze(idSerie);
        assertEquals(numero, occorrenze.size());
        HashSet<String> id = new HashSet<>();
        id.add(idSerie);
        for (int indice = 0; indice < numero; indice++) {
            Prenotazione occorrenza = occorrenze.get(indice);
            assertTrue(id.add(occorrenza.getId()));
            assertTrue(riletto.trovaPrenotazione(occorrenza.getId()).isPresent());
            assertEquals(INIZIO.plusWeeks(indice), occorrenza.getInizio());
            assertEquals(INIZIO.plusWeeks(indice).plusHours(1), occorrenza.getFine());
            assertEquals(MARIO, occorrenza.getEmailDocente());
            assertEquals("A1", occorrenza.getCodiceAula());
        }
    }

    @ParameterizedTest
    @ValueSource(ints = {0, 2})
    void conflittoNellaPrimaOUltimaOccorrenzaAnnullaTuttaLaSerie(int settimana) throws IOException {
        String esistente = singola(servizio, "A2", MARIO, INIZIO.plusWeeks(settimana));
        byte[] precedente = Files.readAllBytes(percorso);

        assertThrows(OperazioneNonConsentitaException.class,
                () -> serie(servizio, INIZIO, INIZIO.toLocalDate().plusWeeks(2)));

        assertTrue(stato.snapshot().getSerie().isEmpty());
        assertEquals(1, stato.snapshot().getPrenotazioni().size());
        assertTrue(stato.snapshot().trovaPrenotazione(esistente).isPresent());
        assertArrayEquals(precedente, Files.readAllBytes(percorso));
    }

    @Test
    void ricorrenzaTerminaAncheConDataMassima() {
        LocalDateTime inizio = LocalDate.MAX.minusDays(7).atTime(10, 0);

        String id = serie(servizio, inizio, LocalDate.MAX);

        assertEquals(Arrays.asList(inizio, LocalDate.MAX.atTime(10, 0)), inizi(occorrenze(id)));
        assertEquals(LocalDate.MAX, archivio.carica().trovaSerie(id).get().getDataFineInclusiva());
    }

    @ParameterizedTest
    @CsvSource({"29,false", "30,true", "31,true"})
    void cancellazioneSingolaRispettaIlLimiteInclusivo(int minuti, boolean ammessa) throws IOException {
        LocalDateTime inizio = ADESSO.plusMinutes(minuti);
        String id = singola(servizioAlle(ADESSO.minusHours(1)), "A1", MARIO, inizio);
        byte[] precedente = Files.readAllBytes(percorso);

        if (ammessa) {
            servizio.cancellaSingola(id);
            assertFalse(archivio.carica().trovaPrenotazione(id).isPresent());
            assertFalse(stato.snapshot().trovaPrenotazione(id).isPresent());
        } else {
            assertThrows(OperazioneNonConsentitaException.class, () -> servizio.cancellaSingola(id));
            assertTrue(stato.snapshot().trovaPrenotazione(id).isPresent());
            assertArrayEquals(precedente, Files.readAllBytes(percorso));
        }
    }

    @Test
    void cancellaUnaSolaOccorrenzaEConservaAncheUnaSerieVuota() {
        String idSerie = serie(servizio, INIZIO, INIZIO.toLocalDate().plusWeeks(1));
        List<Prenotazione> occorrenze = occorrenze(idSerie);

        servizio.cancellaSingola(occorrenze.get(0).getId());
        assertEquals(Collections.singletonList(INIZIO.plusWeeks(1)), inizi(occorrenze(idSerie)));
        servizio.cancellaSingola(occorrenze.get(1).getId());

        assertTrue(archivio.carica().trovaSerie(idSerie).isPresent());
        assertTrue(archivio.carica().getPrenotazioni().isEmpty());
    }

    @Test
    void cancellazioneCompletaDallaSelezionataPreservaLePrecedenti() {
        String idSerie = serie(servizio, INIZIO, INIZIO.toLocalDate().plusWeeks(2));
        List<Prenotazione> occorrenze = occorrenze(idSerie);
        String altra = singola(servizio, "A2", ANNA, INIZIO.plusWeeks(2));

        EsitoCancellazioneSerie esito = servizio.cancellaDaOccorrenza(occorrenze.get(1).getId());

        assertEquals(2, esito.getCancellate().size());
        assertTrue(esito.getCancellate().containsAll(Arrays.asList(INIZIO.plusWeeks(1), INIZIO.plusWeeks(2))));
        assertTrue(esito.getMantenute().isEmpty());
        assertEquals(Collections.singletonList(INIZIO), inizi(occorrenze(idSerie)));
        assertTrue(archivio.carica().trovaPrenotazione(altra).isPresent());
    }

    @Test
    void cancellazioneParzialeMantieneLaSelezionataELoStoricoPrecedente() {
        LocalDateTime selezionata = ADESSO.plusMinutes(15);
        LocalDateTime inizioSerie = selezionata.minusWeeks(1);
        String idSerie = serie(servizioAlle(inizioSerie.minusHours(1)), inizioSerie, selezionata.toLocalDate().plusWeeks(1));
        String idSelezionata = occorrenze(idSerie).get(1).getId();

        EsitoCancellazioneSerie esito = servizio.cancellaDaOccorrenza(idSelezionata);

        assertEquals(Collections.singletonList(selezionata), esito.getMantenute());
        assertEquals(Collections.singletonList(selezionata.plusWeeks(1)), esito.getCancellate());
        assertEquals(Arrays.asList(inizioSerie, selezionata), inizi(occorrenze(idSerie)));
        assertEquals(2, archivio.carica().getPrenotazioni().size());
    }

    @Test
    void nessunaCancellabileProduceEsitoSenzaTentareDiSalvare() throws IOException {
        LocalDateTime ultima = ADESSO.plusMinutes(29);
        LocalDateTime prima = ultima.minusWeeks(1);
        String idSerie = serie(servizioAlle(prima.minusHours(1)), prima, ultima.toLocalDate());
        String idUltima = occorrenze(idSerie).get(1).getId();
        byte[] precedente = Files.readAllBytes(percorso);
        GestionePrenotazioni servizioConGuasto = new GestionePrenotazioni(statoConGuastoAlSalvataggio(), clock(ADESSO));

        EsitoCancellazioneSerie esito = servizioConGuasto.cancellaDaOccorrenza(idUltima);

        assertTrue(esito.getCancellate().isEmpty());
        assertEquals(Collections.singletonList(ultima), esito.getMantenute());
        assertArrayEquals(precedente, Files.readAllBytes(percorso));
    }

    @Test
    void rifiutaLaCancellazioneDaUnaPrenotazioneSingolaOInesistente() {
        String id = singola(servizio, "A1", MARIO, INIZIO);
        String inesistente = "abcdef01-0000-4000-8000-000000000001";

        assertThrows(OperazioneNonConsentitaException.class, () -> servizio.cancellaDaOccorrenza(id));
        assertThrows(OperazioneNonConsentitaException.class, () -> servizio.cancellaDaOccorrenza(inesistente));
        assertThrows(OperazioneNonConsentitaException.class, () -> servizio.cancellaSingola(inesistente));
        assertTrue(stato.snapshot().trovaPrenotazione(id).isPresent());
    }

    @Test
    void disponibilitaOrdinaPerCapienzaIgnoraIlDocenteEAmmetteMenoDiTrentaMinuti() throws IOException {
        LocalDateTime aVentiMinuti = ADESSO.plusMinutes(20);
        singola(servizioAlle(ADESSO.minusHours(1)), "A1", MARIO, aVentiMinuti);
        byte[] precedente = Files.readAllBytes(percorso);

        List<Aula> libere = servizio.cercaAuleDisponibili(aVentiMinuti, aVentiMinuti.plusMinutes(10), 10);

        assertEquals(Collections.singletonList("A2"), codici(libere));
        assertEquals(Arrays.asList("A2", "A1"), codici(
                servizio.cercaAuleDisponibili(aVentiMinuti.plusHours(1), aVentiMinuti.plusHours(2), null)));
        assertThrows(OperazioneNonConsentitaException.class,
                () -> singola(servizio, "A2", ANNA, aVentiMinuti));
        libere.get(0).disattiva();
        assertTrue(stato.snapshot().trovaAula("A2").get().isAttiva());
        assertArrayEquals(precedente, Files.readAllBytes(percorso));
    }

    @Test
    void disponibilitaRicorrenteControllaTutteLeSettimaneEIlTermineInclusivo() {
        singola(servizio, "A2", MARIO, INIZIO.plusWeeks(2));
        LocalDate giorno = INIZIO.toLocalDate();

        assertEquals(Arrays.asList("A2", "A1"), codici(
                servizio.cercaAuleDisponibiliSerie(INIZIO, INIZIO.plusHours(1), giorno.plusDays(13), 0)));
        assertEquals(Collections.singletonList("A1"), codici(
                servizio.cercaAuleDisponibiliSerie(INIZIO, INIZIO.plusHours(1), giorno.plusWeeks(2), 10)));
        assertThrows(OperazioneNonConsentitaException.class,
                () -> servizio.cercaAuleDisponibiliSerie(INIZIO, INIZIO.plusHours(1), giorno.plusDays(6), null));
        assertThrows(OperazioneNonConsentitaException.class,
                () -> servizio.cercaAuleDisponibiliSerie(INIZIO, INIZIO.plusHours(1), giorno.plusWeeks(2), -1));
    }

    @Test
    void ricercaInOrdineCronologicoConFiltriInAndEdEscludeFineUgualeAdAdesso() {
        String futuro = singola(servizio, "A1", MARIO, INIZIO);
        String altro = singola(servizio, "A2", ANNA, INIZIO.plusHours(1));
        GestionePrenotazioni prima = servizioAlle(ADESSO.minusHours(3));
        String terminata = singola(prima, "A2", ANNA, ADESSO.minusHours(1));
        String inCorso = singola(prima, "A1", MARIO, ADESSO.minusMinutes(10));

        assertEquals(Arrays.asList(inCorso, futuro, altro), id(servizio.cercaPrenotazioni(null, null)));
        assertEquals(Arrays.asList(inCorso, futuro), id(servizio.cercaPrenotazioni(" a1 ", " MARIO@UNISA.IT ")));
        assertTrue(servizio.cercaPrenotazioni("A1", ANNA).isEmpty());
        assertTrue(archivio.carica().trovaPrenotazione(terminata).isPresent());
    }

    @Test
    void guastiDiSalvataggioAnnullanoRegistrazioneECancellazione() throws IOException {
        String idSerie = serie(servizio, INIZIO, INIZIO.toLocalDate().plusWeeks(1));
        String selezionata = occorrenze(idSerie).get(0).getId();
        GestoreStato conGuasto = statoConGuastoAlSalvataggio();
        GestionePrenotazioni servizioConGuasto = new GestionePrenotazioni(conGuasto, clock(ADESSO));
        byte[] precedente = Files.readAllBytes(percorso);

        assertThrows(PersistenzaException.class, () -> singola(servizioConGuasto, "A2", ANNA, INIZIO));
        assertThrows(PersistenzaException.class,
                () -> serie(servizioConGuasto, INIZIO.plusHours(2), INIZIO.toLocalDate().plusWeeks(1)));
        assertThrows(PersistenzaException.class, () -> servizioConGuasto.cancellaSingola(selezionata));
        assertThrows(PersistenzaException.class, () -> servizioConGuasto.cancellaDaOccorrenza(selezionata));

        assertEquals(2, conGuasto.snapshot().getPrenotazioni().size());
        assertEquals(1, conGuasto.snapshot().getSerie().size());
        assertTrue(conGuasto.snapshot().trovaPrenotazione(selezionata).isPresent());
        assertArrayEquals(precedente, Files.readAllBytes(percorso));
    }

    private GestoreStato statoConGuastoAlSalvataggio() {
        return new GestoreStato(new ArchivioPrenotaTe(percorso) {
            @Override
            public void salva(StatoPrenotaTe candidato) {
                throw new PersistenzaException("Scrittura rifiutata", new IOException());
            }
        });
    }

    private List<Prenotazione> occorrenze(String idSerie) {
        return stato.snapshot().getPrenotazioni().stream()
                .filter(prenotazione -> idSerie.equals(prenotazione.getIdSerie()))
                .sorted(Comparator.comparing(Prenotazione::getInizio))
                .collect(Collectors.toList());
    }

    private GestionePrenotazioni servizioAlle(LocalDateTime istante) {
        return new GestionePrenotazioni(stato, clock(istante));
    }

    private static Clock clock(LocalDateTime istante) {
        return Clock.fixed(istante.toInstant(ZoneOffset.UTC), ZoneOffset.UTC);
    }

    private static String singola(GestionePrenotazioni servizio, String aula, String email, LocalDateTime inizio) {
        return servizio.registraSingola(aula, email, "Lezione", "Corso", inizio, inizio.plusHours(1));
    }

    private static String serie(GestionePrenotazioni servizio, LocalDateTime inizio, LocalDate termine) {
        return servizio.registraSerie("A1", MARIO, "Lezione", "Corso", inizio, inizio.plusHours(1), termine);
    }

    private static List<String> codici(List<Aula> aule) {
        return aule.stream().map(Aula::getCodice).collect(Collectors.toList());
    }

    private static List<String> id(List<Prenotazione> prenotazioni) {
        return prenotazioni.stream().map(Prenotazione::getId).collect(Collectors.toList());
    }

    private static List<LocalDateTime> inizi(List<Prenotazione> prenotazioni) {
        return prenotazioni.stream().map(Prenotazione::getInizio).collect(Collectors.toList());
    }
}
