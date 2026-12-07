package it.unisa.prenotate.persistence;

import com.google.gson.Gson;
import com.google.gson.GsonBuilder;
import com.google.gson.JsonArray;
import com.google.gson.JsonElement;
import com.google.gson.JsonObject;
import com.google.gson.JsonParseException;
import com.google.gson.JsonPrimitive;
import com.google.gson.Strictness;
import it.unisa.prenotate.common.OperazioneNonConsentitaException;
import it.unisa.prenotate.common.PersistenzaException;
import it.unisa.prenotate.model.Aula;
import it.unisa.prenotate.model.Docente;
import it.unisa.prenotate.model.Prenotazione;
import it.unisa.prenotate.model.SeriePrenotazioni;
import java.io.IOException;
import java.io.Reader;
import java.io.Writer;
import java.nio.charset.StandardCharsets;
import java.nio.file.Files;
import java.nio.file.LinkOption;
import java.nio.file.NoSuchFileException;
import java.nio.file.Path;
import java.nio.file.StandardCopyOption;
import java.time.LocalDate;
import java.time.LocalDateTime;
import java.time.format.DateTimeParseException;
import java.util.Objects;

/**
 * @brief Solo I/O e ricostruzione controllata dei dati.
 *
 * @invariant JSON UTF-8 con array docenti, aule, prenotazioni, serie; date ISO-8601, idSerie null
 * esplicito. Non rivaluta vincoli temporali correnti durante caricamento; nessun DTO o adapter.
 * Integrità referenziale inclusa; eventuali alterazioni esterne valide non sono rilevabili senza
 * autenticazione.
 *
 * @note Responsabile assegnato: Giovanni Senatore.
 */
public class ArchivioPrenotaTe {

    private final Path percorsoArchivio;
    private final Gson gson;

    /**
     * @brief Path non nullo; configura Gson; nessuna lettura nel costruttore.
     *
     * @param percorsoArchivio Percorso del file JSON, non nullo.
     * @throws NullPointerException Se il percorso è nullo.
     *
     */
    public ArchivioPrenotaTe(Path percorsoArchivio) {
        this.percorsoArchivio = Objects.requireNonNull(percorsoArchivio, "Percorso archivio obbligatorio");
        gson = new GsonBuilder().setStrictness(Strictness.STRICT).serializeNulls().create();
    }

    /**
     * @brief File assente: stato vuoto; file esistente: lettura UTF-8, JSON Tree Model, tipi/campi
     * verificati, costruttori validanti, inserimento docenti, aule, serie, prenotazioni; controlla
     * riferimenti e duplicati. Invalido/illeggibile: PersistenzaException con causa, mai stato
     * vuoto sostitutivo.
     *
     * @throws PersistenzaException In caso di errore di accesso, I/O o persistenza.
     * @return Stato ricostruito e validato; vuoto soltanto se l’archivio è assente.
     *
     */
    public StatoPrenotaTe carica() {
        try (Reader lettore = Files.newBufferedReader(percorsoArchivio, StandardCharsets.UTF_8)) {
            JsonObject radice = comeOggetto(gson.fromJson(lettore, JsonElement.class));
            StatoPrenotaTe stato = new StatoPrenotaTe();
            for (JsonElement elemento : leggiArray(radice, "docenti")) {
                stato.aggiungiDocente(deserializzaDocente(comeOggetto(elemento)));
            }
            for (JsonElement elemento : leggiArray(radice, "aule")) {
                stato.aggiungiAula(deserializzaAula(comeOggetto(elemento)));
            }
            for (JsonElement elemento : leggiArray(radice, "serie")) {
                stato.aggiungiSerie(deserializzaSerie(comeOggetto(elemento)));
            }
            for (JsonElement elemento : leggiArray(radice, "prenotazioni")) {
                Prenotazione prenotazione = deserializzaPrenotazione(comeOggetto(elemento));
                verificaRiferimenti(stato, prenotazione);
                stato.aggiungiPrenotazione(prenotazione);
            }
            return stato;
        } catch (NoSuchFileException causa) {
            try {
                if (Files.notExists(percorsoArchivio, LinkOption.NOFOLLOW_LINKS)) {
                    return new StatoPrenotaTe();
                }
            } catch (SecurityException erroreAccesso) {
                causa.addSuppressed(erroreAccesso);
            }
            throw new PersistenzaException("Impossibile leggere l’archivio: " + percorsoArchivio, causa);
        } catch (IOException | SecurityException | JsonParseException | DateTimeParseException
                | NumberFormatException | OperazioneNonConsentitaException | ArithmeticException causa) {
            throw new PersistenzaException("Impossibile leggere l’archivio: " + percorsoArchivio, causa);
        }
    }

    /**
     * @brief Non muta né trattiene stato; costruisce JSON Tree esplicito; scrive temp stessa
     * directory, chiude, Files.move con ATOMIC_MOVE e REPLACE_EXISTING; nessun fallback non
     * atomico. Errori: PersistenzaException; temp rimosso best effort.
     *
     * @param stato Stato da salvare, non nullo.
     * @post In caso di errore l’archivio precedente resta invariato.
     * @throws PersistenzaException In caso di errore di accesso, I/O o persistenza.
     *
     */
    public void salva(StatoPrenotaTe stato) {
        if (stato == null) {
            throw new PersistenzaException("Stato da salvare obbligatorio");
        }
        Path temporaneo = null;
        try {
            JsonObject radice = serializza(stato);
            Path destinazione = percorsoArchivio.toAbsolutePath();
            Path directory = destinazione.getParent();
            if (directory == null) {
                throw new IOException("Percorso privo di directory padre");
            }
            temporaneo = Files.createTempFile(directory, "prenotate-", ".tmp");
            try (Writer scrittore = Files.newBufferedWriter(temporaneo, StandardCharsets.UTF_8)) {
                gson.toJson(radice, scrittore);
            }
            Files.move(temporaneo, destinazione, StandardCopyOption.ATOMIC_MOVE,
                    StandardCopyOption.REPLACE_EXISTING);
        } catch (IOException | SecurityException | JsonParseException causa) {
            PersistenzaException errore = new PersistenzaException(
                    "Impossibile salvare l’archivio: " + percorsoArchivio, causa);
            if (temporaneo != null) {
                try {
                    Files.deleteIfExists(temporaneo);
                } catch (IOException | SecurityException errorePulizia) {
                    errore.addSuppressed(errorePulizia);
                }
            }
            throw errore;
        }
    }

    /**
     * @brief Verifica campi e tipi, converte e invoca costruttore validante.
     *
     * @param oggetto Oggetto JSON da deserializzare.
     * @return Risultato descritto nel contratto.
     *
     */
    private Docente deserializzaDocente(JsonObject oggetto) {
        return new Docente(testo(oggetto, "nome"), testo(oggetto, "cognome"),
                testo(oggetto, "email"), booleano(oggetto, "attivo"));
    }

    /**
     * @brief Verifica campi e tipi, converte e invoca costruttore validante.
     *
     * @param oggetto Oggetto JSON da deserializzare.
     * @return Risultato descritto nel contratto.
     *
     */
    private Aula deserializzaAula(JsonObject oggetto) {
        JsonPrimitive capienza = primitivo(oggetto, "capienza");
        if (!capienza.isNumber()) {
            throw new JsonParseException("Capienza numerica obbligatoria");
        }
        return new Aula(testo(oggetto, "codice"), testo(oggetto, "nome"),
                testo(oggetto, "edificio"), testo(oggetto, "piano"),
                capienza.getAsBigDecimal().intValueExact(), booleano(oggetto, "attiva"));
    }

    /**
     * @brief Verifica campi e tipi, converte e invoca costruttore validante.
     *
     * @param oggetto Oggetto JSON da deserializzare.
     * @return Risultato descritto nel contratto.
     *
     */
    private Prenotazione deserializzaPrenotazione(JsonObject oggetto) {
        JsonElement idSerie = campo(oggetto, "idSerie");
        return new Prenotazione(testo(oggetto, "id"), testo(oggetto, "codiceAula"),
                testo(oggetto, "emailDocente"), testo(oggetto, "tipoAttivita"),
                testo(oggetto, "denominazione"), LocalDateTime.parse(testo(oggetto, "inizio")),
                LocalDateTime.parse(testo(oggetto, "fine")),
                idSerie.isJsonNull() ? null : testo(oggetto, "idSerie"));
    }

    /**
     * @brief Verifica campi e tipi, converte e invoca costruttore validante.
     *
     * @param oggetto Oggetto JSON da deserializzare.
     * @return Risultato descritto nel contratto.
     *
     */
    private SeriePrenotazioni deserializzaSerie(JsonObject oggetto) {
        return new SeriePrenotazioni(testo(oggetto, "id"),
                LocalDate.parse(testo(oggetto, "dataInizio")),
                LocalDate.parse(testo(oggetto, "dataFineInclusiva")));
    }

    private static void verificaRiferimenti(StatoPrenotaTe stato, Prenotazione prenotazione) {
        String idSerie = prenotazione.getIdSerie();
        if (!stato.trovaDocente(prenotazione.getEmailDocente()).isPresent()
                || !stato.trovaAula(prenotazione.getCodiceAula()).isPresent()
                || (idSerie != null && !stato.trovaSerie(idSerie).isPresent())) {
            throw new JsonParseException("Riferimento inesistente nella prenotazione " + prenotazione.getId());
        }
    }

    private static JsonObject comeOggetto(JsonElement elemento) {
        if (elemento == null || !elemento.isJsonObject()) {
            throw new JsonParseException("Atteso un oggetto JSON");
        }
        return elemento.getAsJsonObject();
    }

    private static JsonArray leggiArray(JsonObject oggetto, String nome) {
        JsonElement valore = campo(oggetto, nome);
        if (!valore.isJsonArray()) {
            throw new JsonParseException("Atteso un array JSON per " + nome);
        }
        return valore.getAsJsonArray();
    }

    private static JsonElement campo(JsonObject oggetto, String nome) {
        JsonElement valore = oggetto.get(nome);
        if (valore == null) {
            throw new JsonParseException("Campo obbligatorio mancante: " + nome);
        }
        return valore;
    }

    private static JsonPrimitive primitivo(JsonObject oggetto, String nome) {
        JsonElement valore = campo(oggetto, nome);
        if (!valore.isJsonPrimitive()) {
            throw new JsonParseException("Atteso un valore semplice per " + nome);
        }
        return valore.getAsJsonPrimitive();
    }

    private static String testo(JsonObject oggetto, String nome) {
        JsonPrimitive valore = primitivo(oggetto, nome);
        if (!valore.isString()) {
            throw new JsonParseException("Attesa una stringa per " + nome);
        }
        return valore.getAsString();
    }

    private static boolean booleano(JsonObject oggetto, String nome) {
        JsonPrimitive valore = primitivo(oggetto, nome);
        if (!valore.isBoolean()) {
            throw new JsonParseException("Atteso un booleano per " + nome);
        }
        return valore.getAsBoolean();
    }

    private static JsonObject serializza(StatoPrenotaTe stato) {
        JsonArray docenti = new JsonArray();
        for (Docente docente : stato.getDocenti()) {
            JsonObject oggetto = new JsonObject();
            oggetto.addProperty("nome", docente.getNome());
            oggetto.addProperty("cognome", docente.getCognome());
            oggetto.addProperty("email", docente.getEmail());
            oggetto.addProperty("attivo", docente.isAttivo());
            docenti.add(oggetto);
        }

        JsonArray aule = new JsonArray();
        for (Aula aula : stato.getAule()) {
            JsonObject oggetto = new JsonObject();
            oggetto.addProperty("codice", aula.getCodice());
            oggetto.addProperty("nome", aula.getNome());
            oggetto.addProperty("edificio", aula.getEdificio());
            oggetto.addProperty("piano", aula.getPiano());
            oggetto.addProperty("capienza", aula.getCapienza());
            oggetto.addProperty("attiva", aula.isAttiva());
            aule.add(oggetto);
        }

        JsonArray prenotazioni = new JsonArray();
        for (Prenotazione prenotazione : stato.getPrenotazioni()) {
            JsonObject oggetto = new JsonObject();
            oggetto.addProperty("id", prenotazione.getId());
            oggetto.addProperty("codiceAula", prenotazione.getCodiceAula());
            oggetto.addProperty("emailDocente", prenotazione.getEmailDocente());
            oggetto.addProperty("tipoAttivita", prenotazione.getTipoAttivita());
            oggetto.addProperty("denominazione", prenotazione.getDenominazione());
            oggetto.addProperty("inizio", prenotazione.getInizio().toString());
            oggetto.addProperty("fine", prenotazione.getFine().toString());
            oggetto.addProperty("idSerie", prenotazione.getIdSerie());
            prenotazioni.add(oggetto);
        }

        JsonArray serie = new JsonArray();
        for (SeriePrenotazioni seriePrenotazioni : stato.getSerie()) {
            JsonObject oggetto = new JsonObject();
            oggetto.addProperty("id", seriePrenotazioni.getId());
            oggetto.addProperty("dataInizio", seriePrenotazioni.getDataInizio().toString());
            oggetto.addProperty("dataFineInclusiva", seriePrenotazioni.getDataFineInclusiva().toString());
            serie.add(oggetto);
        }

        JsonObject radice = new JsonObject();
        radice.add("docenti", docenti);
        radice.add("aule", aule);
        radice.add("prenotazioni", prenotazioni);
        radice.add("serie", serie);
        return radice;
    }
}
