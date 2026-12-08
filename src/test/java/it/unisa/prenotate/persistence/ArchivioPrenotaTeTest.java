package it.unisa.prenotate.persistence;

import com.google.gson.JsonArray;
import com.google.gson.JsonElement;
import com.google.gson.JsonObject;
import com.google.gson.JsonParseException;
import com.google.gson.JsonParser;
import it.unisa.prenotate.common.OperazioneNonConsentitaException;
import it.unisa.prenotate.common.PersistenzaException;
import it.unisa.prenotate.model.Aula;
import it.unisa.prenotate.model.Docente;
import it.unisa.prenotate.model.Prenotazione;
import it.unisa.prenotate.model.SeriePrenotazioni;
import java.io.IOException;
import java.nio.charset.StandardCharsets;
import java.nio.file.Files;
import java.nio.file.Path;
import java.time.LocalDate;
import java.time.LocalDateTime;
import java.time.format.DateTimeParseException;
import java.util.stream.Stream;
import org.junit.jupiter.api.Test;
import org.junit.jupiter.api.io.TempDir;
import org.junit.jupiter.params.ParameterizedTest;
import org.junit.jupiter.params.provider.ValueSource;

import static org.junit.jupiter.api.Assertions.*;

class ArchivioPrenotaTeTest {

    private static final String VUOTO = "{\"docenti\":[],\"aule\":[],\"prenotazioni\":[],\"serie\":[]}";
    private static final String EMAIL = "mario.rossi@unisa.it";
    //iniettiamo degli uuid casuali scelti da noi, durante la vera esecuzione verranno generati
    private static final String ID_SERIE = "00000000-0000-4000-8000-000000000001";
    private static final String ID_ASSOCIATA = "00000000-0000-4000-8000-000000000002";
    private static final String ID_SINGOLA = "00000000-0000-4000-8000-000000000003";
    private static final LocalDate DATA = LocalDate.of(2024, 2, 29);

    @TempDir
    Path directory;

    @Test
    void archivioAssenteRestituisceStatoVuotoSenzaCreareFile() {
        StatoPrenotaTe stato = archivio().carica();

        assertVuoto(stato);
        assertFalse(Files.exists(percorso()));
    }

    @Test
    void salvaERileggeQuattroArrayVuoti() throws IOException {
        ArchivioPrenotaTe archivio = archivio();

        archivio.salva(new StatoPrenotaTe());

        assertEquals(JsonParser.parseString(VUOTO), JsonParser.parseString(leggi()));
        assertVuoto(archivio.carica());
    }

    @Test
    void conservaDatiAssociazioniOrariEStatoDiAttivazione() throws IOException {
        ArchivioPrenotaTe archivio = archivio();
        StatoPrenotaTe originale = new StatoPrenotaTe();
        originale.aggiungiDocente(new Docente("Mario", "Rossi", EMAIL, false));
        originale.aggiungiAula(new Aula("A1", "Università", "F", "0", 1, false));
        originale.aggiungiDocente(new Docente("Anna", "Verdi", "anna.verdi@unisa.it"));
        originale.aggiungiAula(new Aula("A2", "Aula", "F", "1", Integer.MAX_VALUE));
        originale.aggiungiSerie(new SeriePrenotazioni(ID_SERIE, DATA, DATA.plusDays(7)));
        originale.aggiungiPrenotazione(prenotazione(ID_ASSOCIATA, ID_SERIE));
        originale.aggiungiPrenotazione(prenotazione(ID_SINGOLA, null));

        archivio.salva(originale);
        StatoPrenotaTe riletto = archivio.carica();

        Docente docente = riletto.trovaDocente(EMAIL).get();
        Aula aula = riletto.trovaAula("A1").get();
        SeriePrenotazioni serie = riletto.trovaSerie(ID_SERIE).get();
        Prenotazione associata = riletto.trovaPrenotazione(ID_ASSOCIATA).get();
        Prenotazione singola = riletto.trovaPrenotazione(ID_SINGOLA).get();
        assertEquals("Mario", docente.getNome());
        assertEquals("Rossi", docente.getCognome());
        assertFalse(docente.isAttivo());
        assertEquals("Università", aula.getNome());
        assertEquals("F", aula.getEdificio());
        assertEquals("0", aula.getPiano());
        assertEquals(1, aula.getCapienza());
        assertFalse(aula.isAttiva());
        assertTrue(riletto.trovaDocente("anna.verdi@unisa.it").get().isAttivo());
        assertTrue(riletto.trovaAula("A2").get().isAttiva());
        assertEquals(Integer.MAX_VALUE, riletto.trovaAula("A2").get().getCapienza());
        assertEquals(DATA, serie.getDataInizio());
        assertEquals(DATA.plusDays(7), serie.getDataFineInclusiva());
        assertEquals(serie.getId(), associata.getIdSerie());
        assertEquals(aula.getCodice(), associata.getCodiceAula());
        assertEquals(docente.getEmail(), associata.getEmailDocente());
        assertEquals("Lezione", associata.getTipoAttivita());
        assertEquals("Progettazione", associata.getDenominazione());
        assertEquals(DATA.atTime(9, 15, 30), associata.getInizio());
        assertEquals(DATA.atTime(10, 15, 30), associata.getFine());
        assertNull(singola.getIdSerie());
        JsonArray prenotazioni = JsonParser.parseString(leggi()).getAsJsonObject().getAsJsonArray("prenotazioni");
        boolean nullEsplicito = false;
        for (JsonElement elemento : prenotazioni) {
            JsonObject oggetto = elemento.getAsJsonObject();
            if (ID_SINGOLA.equals(oggetto.get("id").getAsString())) {
                nullEsplicito = oggetto.has("idSerie") && oggetto.get("idSerie").isJsonNull();
            }
        }
        assertTrue(nullEsplicito);
    }

    @ParameterizedTest
    @ValueSource(strings = {"", "{", "null", "[]", "{}", "{'docenti':[]}",
        "{\"docenti\":[],\"aule\":[],\"prenotazioni\":[],\"serie\":[]} {}",
        "{\"docenti\":[],\"aule\":[],\"prenotazioni\":[],\"serie\":{}}"})
    void rifiutaJsonMalformatoOStrutturaIncompleta(String json) throws IOException {
        scrivi(json);

        PersistenzaException errore = assertThrows(PersistenzaException.class, () -> archivio().carica());

        assertNotNull(errore.getCause());
        assertEquals(json, leggi());
    }

    @ParameterizedTest
    @ValueSource(strings = {"\"1\"", "1.5", "2147483648", "true", "null"})
    void rifiutaCapienzaConTipoOIntervalloNumericoErrato(String capienza) throws IOException {
        scrivi(VUOTO.replace("\"aule\":[]", "\"aule\":[{\"codice\":\"A1\",\"nome\":\"Aula\","
                + "\"edificio\":\"F\",\"piano\":\"0\",\"attiva\":true,\"capienza\":" + capienza + "}]"));

        assertNotNull(assertThrows(PersistenzaException.class, () -> archivio().carica()).getCause());
    }

    @Test
    void rifiutaDateNonValide() throws IOException {
        scrivi(VUOTO.replace("\"serie\":[]", "\"serie\":[{\"id\":\"" + ID_SERIE
                + "\",\"dataInizio\":\"2024-02-30\",\"dataFineInclusiva\":\"2024-03-08\"}]"));

        PersistenzaException errore = assertThrows(PersistenzaException.class, () -> archivio().carica());

        assertTrue(errore.getCause() instanceof DateTimeParseException);
    }

    @Test
    void rifiutaCapienzaZeroValidandoAttraversoIlCostruttore() throws IOException {
        scrivi(VUOTO.replace("\"aule\":[]", "\"aule\":[{\"codice\":\"A1\",\"nome\":\"Aula\","
                + "\"edificio\":\"F\",\"piano\":\"0\",\"capienza\":0,\"attiva\":true}]"));

        PersistenzaException errore = assertThrows(PersistenzaException.class, () -> archivio().carica());

        assertTrue(errore.getCause() instanceof OperazioneNonConsentitaException);
    }

    @Test
    void rifiutaIdentificativiDuplicati() throws IOException {
        String docente = "{\"nome\":\"Mario\",\"cognome\":\"Rossi\",\"email\":\"" + EMAIL
                + "\",\"attivo\":true}";
        scrivi(VUOTO.replace("\"docenti\":[]", "\"docenti\":[" + docente + "," + docente + "]"));

        PersistenzaException errore = assertThrows(PersistenzaException.class, () -> archivio().carica());

        assertTrue(errore.getCause() instanceof OperazioneNonConsentitaException);
    }

    @ParameterizedTest
    @ValueSource(strings = {"docenti", "aule", "serie"})
    void rifiutaCiascunRiferimentoInesistente(String collezione) throws IOException {
        StatoPrenotaTe stato = new StatoPrenotaTe();
        stato.aggiungiDocente(new Docente("Mario", "Rossi", EMAIL));
        stato.aggiungiAula(new Aula("A1", "Aula", "F", "0", 1));
        stato.aggiungiSerie(new SeriePrenotazioni(ID_SERIE, DATA, DATA.plusDays(7)));
        stato.aggiungiPrenotazione(prenotazione(ID_ASSOCIATA, ID_SERIE));
        archivio().salva(stato);
        JsonObject json = JsonParser.parseString(leggi()).getAsJsonObject();
        json.add(collezione, new JsonArray());
        scrivi(json.toString());

        PersistenzaException errore = assertThrows(PersistenzaException.class, () -> archivio().carica());

        assertTrue(errore.getCause() instanceof JsonParseException);
    }

    @Test
    void traduceErroreDiLetturaDiUnaDirectory() throws IOException {
        Files.createDirectory(percorso());

        PersistenzaException errore = assertThrows(PersistenzaException.class, () -> archivio().carica());

        assertNotNull(errore.getCause());
    }

    @Test
    void suErroreDiSostituzioneConservaLaDestinazioneERimuoveIlTemporaneo() throws IOException {
        Files.createDirectory(percorso());
        Path contenuto = Files.createFile(percorso().resolve("contenuto"));
        ArchivioPrenotaTe archivio = archivio();

        PersistenzaException errore = assertThrows(PersistenzaException.class,
                () -> archivio.salva(new StatoPrenotaTe()));

        assertTrue(errore.getCause() instanceof IOException);
        assertTrue(Files.exists(contenuto));
        try (Stream<Path> elementi = Files.list(directory)) {
            assertEquals(1, elementi.count());
        }
    }

    @Test
    void conservaIlJsonPrecedenteSeLaRichiestaDiSalvataggioFallisce() throws IOException {
        scrivi(VUOTO);

        assertThrows(PersistenzaException.class, () -> archivio().salva(null));

        assertEquals(VUOTO, leggi());
    }

    @Test
    void conservaIlJsonPrecedenteSeLaScritturaUtf8Fallisce() throws IOException {
        scrivi(VUOTO);
        StatoPrenotaTe candidato = new StatoPrenotaTe();
        String nomeNonCodificabile = "Aula " + Character.MIN_HIGH_SURROGATE;
        candidato.aggiungiAula(new Aula("A1", nomeNonCodificabile, "F", "0", 1));

        PersistenzaException errore = assertThrows(PersistenzaException.class,
                () -> archivio().salva(candidato));

        Throwable causa = errore.getCause();
        while (causa != null && !(causa instanceof IOException)) {
            causa = causa.getCause();
        }
        assertNotNull(causa);
        assertEquals(VUOTO, leggi());
        try (Stream<Path> elementi = Files.list(directory)) {
            assertEquals(1, elementi.count());
        }
    }

    private Path percorso() {
        return directory.resolve("archivio.json");
    }

    private ArchivioPrenotaTe archivio() {
        return new ArchivioPrenotaTe(percorso());
    }

    private void scrivi(String json) throws IOException {
        Files.write(percorso(), json.getBytes(StandardCharsets.UTF_8));
    }

    private String leggi() throws IOException {
        return new String(Files.readAllBytes(percorso()), StandardCharsets.UTF_8);
    }

    private static void assertVuoto(StatoPrenotaTe stato) {
        assertTrue(stato.getDocenti().isEmpty());
        assertTrue(stato.getAule().isEmpty());
        assertTrue(stato.getPrenotazioni().isEmpty());
        assertTrue(stato.getSerie().isEmpty());
    }

    private static Prenotazione prenotazione(String id, String idSerie) {
        LocalDateTime inizio = DATA.atTime(9, 15, 30);
        return new Prenotazione(id, "A1", EMAIL, "Lezione", "Progettazione", inizio,
                inizio.plusHours(1), idSerie);
    }
}
