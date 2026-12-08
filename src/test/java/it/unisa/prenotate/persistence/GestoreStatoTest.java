package it.unisa.prenotate.persistence;

import it.unisa.prenotate.common.OperazioneNonConsentitaException;
import it.unisa.prenotate.common.PersistenzaException;
import it.unisa.prenotate.model.Aula;
import java.io.IOException;
import java.nio.charset.StandardCharsets;
import java.nio.file.Files;
import java.nio.file.Path;
import org.junit.jupiter.api.Test;
import org.junit.jupiter.api.io.TempDir;

import static org.junit.jupiter.api.Assertions.*;

class GestoreStatoTest {

    @TempDir
    Path directory;

    @Test
    void caricaDuranteLaCostruzioneEPropagaGliErrori() throws IOException {
        Path percorso = directory.resolve("archivio.json");
        Files.write(percorso, "{".getBytes(StandardCharsets.UTF_8));
        ArchivioPrenotaTe archivio = new ArchivioPrenotaTe(percorso);

        PersistenzaException errore = assertThrows(PersistenzaException.class, () -> new GestoreStato(archivio));

        assertNotNull(errore.getCause());
        assertArrayEquals("{".getBytes(StandardCharsets.UTF_8), Files.readAllBytes(percorso));
    }

    @Test
    void restituisceIlRisultatoDopoAverSalvato() {
        Path percorso = directory.resolve("archivio.json");
        GestoreStato gestore = new GestoreStato(new ArchivioPrenotaTe(percorso));

        int risultato = gestore.eseguiModifica(stato -> stato.getAule().size());

        assertEquals(0, risultato);
        assertTrue(Files.isRegularFile(percorso));
        assertTrue(new GestoreStato(new ArchivioPrenotaTe(percorso)).snapshot().getAule().isEmpty());
    }

    @Test
    void richiedeArchivioEOperazioneNonNulli() {
        Path percorso = directory.resolve("archivio.json");
        GestoreStato gestore = new GestoreStato(new ArchivioPrenotaTe(percorso));

        assertThrows(NullPointerException.class, () -> new GestoreStato(null));
        assertThrows(NullPointerException.class, () -> gestore.eseguiModifica(null));
        assertFalse(Files.exists(percorso));
    }

    @Test
    void nonSalvaSeLaFunzioneFallisceEPropagaLaStessaEccezione() {
        Path percorso = directory.resolve("archivio.json");
        GestoreStato gestore = new GestoreStato(new ArchivioPrenotaTe(percorso));
        OperazioneNonConsentitaException attesa = new OperazioneNonConsentitaException("Operazione rifiutata");

        OperazioneNonConsentitaException errore = assertThrows(OperazioneNonConsentitaException.class,
                () -> gestore.eseguiModifica(stato -> {
                    throw attesa;
                }));

        assertSame(attesa, errore);
        assertFalse(Files.exists(percorso));
        assertTrue(gestore.snapshot().getAule().isEmpty());
    }

    @Test
    void propagaUnErroreRealeDiSalvataggio() throws IOException {
        Path percorso = directory.resolve("archivio.json");
        GestoreStato gestore = new GestoreStato(new ArchivioPrenotaTe(percorso));
        Files.createDirectory(percorso);
        Path contenuto = Files.createFile(percorso.resolve("contenuto"));

        PersistenzaException errore = assertThrows(PersistenzaException.class,
                () -> gestore.eseguiModifica(stato -> 1));

        assertTrue(errore.getCause() instanceof IOException);
        assertTrue(gestore.snapshot().getAule().isEmpty());
        assertTrue(Files.exists(contenuto));
    }

    @Test
    void commitConLockRiapreLoStessoStatoESnapshotRestanoIndipendenti() {
        Path percorso = directory.resolve("archivio.json");
        Path percorsoLock = directory.resolve("prenotate.lock");
        try (GestoreIstanza istanza = new GestoreIstanza(percorsoLock)) {
            GestoreStato gestore = new GestoreStato(new ArchivioPrenotaTe(percorso));
            StatoPrenotaTe prima = gestore.snapshot();

            String codice = gestore.eseguiModifica(stato -> {
                stato.aggiungiAula(aula("A1"));
                return stato.trovaAula("A1").get().getCodice();
            });

            assertEquals("A1", codice);
            assertTrue(prima.getAule().isEmpty());
            StatoPrenotaTe copia = gestore.snapshot();
            copia.sostituisciAula("A1", aula("A2"));
            assertTrue(gestore.snapshot().trovaAula("A1").isPresent());
            assertFalse(gestore.snapshot().trovaAula("A2").isPresent());
        }
        try (GestoreIstanza istanza = new GestoreIstanza(percorsoLock)) {
            GestoreStato riaperto = new GestoreStato(new ArchivioPrenotaTe(percorso));

            assertEquals("A1", riaperto.snapshot().getAule().get(0).getCodice());
        }
    }

    @Test
    void funzioneFallitaDopoUnaModificaConservaStatoEArchivio() throws IOException {
        Path percorso = directory.resolve("archivio.json");
        GestoreStato gestore = new GestoreStato(new ArchivioPrenotaTe(percorso));
        registraAula(gestore);
        byte[] archivioPrecedente = Files.readAllBytes(percorso);

        assertThrows(OperazioneNonConsentitaException.class, () -> gestore.eseguiModifica(stato -> {
            stato.sostituisciAula("A1", aula("A2"));
            throw new OperazioneNonConsentitaException("Operazione rifiutata");
        }));

        assertEquals("A1", gestore.snapshot().getAule().get(0).getCodice());
        assertArrayEquals(archivioPrecedente, Files.readAllBytes(percorso));
    }

    @Test
    void salvataggioFallitoDopoUnaModificaConservaStatoEArchivio() throws IOException {
        Path percorso = directory.resolve("archivio.json");
        registraAula(new GestoreStato(new ArchivioPrenotaTe(percorso)));
        byte[] archivioPrecedente = Files.readAllBytes(percorso);
        PersistenzaException attesa = new PersistenzaException("Scrittura rifiutata", new IOException());
        ArchivioPrenotaTe archivio = new ArchivioPrenotaTe(percorso) {
            @Override
            public void salva(StatoPrenotaTe stato) {
                throw attesa;
            }
        };
        GestoreStato gestore = new GestoreStato(archivio);

        PersistenzaException errore = assertThrows(PersistenzaException.class, () -> gestore.eseguiModifica(stato -> {
            stato.sostituisciAula("A1", aula("A2"));
            return "A2";
        }));

        assertSame(attesa, errore);
        assertEquals("A1", gestore.snapshot().getAule().get(0).getCodice());
        assertArrayEquals(archivioPrecedente, Files.readAllBytes(percorso));
    }

    private static void registraAula(GestoreStato gestore) {
        gestore.eseguiModifica(stato -> {
            stato.aggiungiAula(aula("A1"));
            return null;
        });
    }

    private static Aula aula(String codice) {
        return new Aula(codice, "Laboratorio", "F", "0", 1);
    }
}
