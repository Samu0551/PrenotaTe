package it.unisa.prenotate.persistence;

import it.unisa.prenotate.common.PersistenzaException;
import java.io.IOException;
import java.nio.channels.OverlappingFileLockException;
import java.nio.file.Files;
import java.nio.file.Path;
import java.nio.file.Paths;
import java.util.concurrent.TimeUnit;
import org.junit.jupiter.api.Assumptions;
import org.junit.jupiter.api.Test;
import org.junit.jupiter.api.io.TempDir;

import static org.junit.jupiter.api.Assertions.*;

class GestoreIstanzaTest {

    @TempDir
    Path directory;

    @Test
    void acquisisceAllaCostruzioneERifiutaTentativiNellaStessaJVM() throws IOException {
        Path percorso = directory.resolve("prenotate.lock");
        try (GestoreIstanza istanza = new GestoreIstanza(percorso)) {
            assertTrue(Files.isRegularFile(percorso));
            assertEquals(0, Files.size(percorso));
            for (int tentativo = 0; tentativo < 2; tentativo++) {
                PersistenzaException errore = assertThrows(PersistenzaException.class,
                        () -> acquisisciERilascia(percorso));
                assertTrue(errore.getCause() instanceof OverlappingFileLockException);
            }
        }
    }

    @Test
    void chiudeInModoIdempotenteConservaIlFileEConsenteUnaNuovaAcquisizione() {
        Path percorso = directory.resolve("prenotate.lock");
        try (GestoreIstanza istanza = new GestoreIstanza(percorso)) {
            istanza.close();
            istanza.close();

            assertTrue(Files.isRegularFile(percorso));
            assertDoesNotThrow(() -> acquisisciERilascia(percorso));
        }
    }

    @Test
    void traduceErroreDiAccessoMantenendoLaCausa() throws IOException {
        Path percorso = Files.createDirectory(directory.resolve("prenotate.lock"));

        PersistenzaException errore = assertThrows(PersistenzaException.class, () -> acquisisciERilascia(percorso));

        assertTrue(errore.getCause() instanceof IOException);
        assertTrue(Files.isDirectory(percorso));
    }

    @Test
    void mantieneEsclusioneTraProcessiAncheDopoUnaSovrapposizioneNellaJVM() throws Exception {
        Path percorso = directory.resolve("prenotate.lock");
        try (GestoreIstanza istanza = new GestoreIstanza(percorso)) {
            assertEquals(2, codiceAcquisizioneInAltroProcesso(percorso));
            assertThrows(PersistenzaException.class, () -> acquisisciERilascia(percorso));

            assertEquals(2, codiceAcquisizioneInAltroProcesso(percorso));
        }

        assertEquals(0, codiceAcquisizioneInAltroProcesso(percorso));
    }

    @Test
    void riconosceUnPercorsoEquivalenteEConsenteLockSuFileDistinti() throws Exception {
        Path percorso = directory.resolve("prenotate.lock");
        Path equivalente = Files.createDirectory(directory.resolve("sottocartella"))
                .resolve("..").resolve("prenotate.lock");
        Path altro = directory.resolve("secondo.lock");

        try (GestoreIstanza istanza = new GestoreIstanza(percorso);
                GestoreIstanza indipendente = new GestoreIstanza(altro)) {
            PersistenzaException errore = assertThrows(PersistenzaException.class,
                    () -> acquisisciERilascia(equivalente));

            assertTrue(errore.getCause() instanceof OverlappingFileLockException);
            assertEquals(2, codiceAcquisizioneInAltroProcesso(percorso));
        }
        assertDoesNotThrow(() -> acquisisciERilascia(equivalente));
    }

    @Test
    void riconosceAncheUnHardLinkQuandoIlFilesystemLoSupporta() throws Exception {
        Path percorso = Files.createFile(directory.resolve("prenotate.lock"));
        Path alias = directory.resolve("alias.lock");
        try {
            Files.createLink(alias, percorso);
        } catch (IOException | UnsupportedOperationException causa) {
            Assumptions.assumeTrue(false, "Hard link non disponibile nel filesystem di test: " + causa);
        }

        try (GestoreIstanza istanza = new GestoreIstanza(percorso)) {
            PersistenzaException errore = assertThrows(PersistenzaException.class,
                    () -> acquisisciERilascia(alias));

            assertTrue(errore.getCause() instanceof OverlappingFileLockException);
            assertEquals(2, codiceAcquisizioneInAltroProcesso(alias));
        }
        assertDoesNotThrow(() -> acquisisciERilascia(alias));
    }

    private static void acquisisciERilascia(Path percorso) {
        try (GestoreIstanza istanza = new GestoreIstanza(percorso)) {
            // La chiusura è garantita anche se un tentativo inatteso riesce.
        }
    }

    private static int codiceAcquisizioneInAltroProcesso(Path percorso) throws Exception {
        Path bin = Paths.get(System.getProperty("java.home"), "bin");
        Path javaWindows = bin.resolve("java.exe");
        Path eseguibileJava = Files.exists(javaWindows) ? javaWindows : bin.resolve("java");
        String classpath = Paths.get(GestoreIstanzaTest.class.getProtectionDomain().getCodeSource()
                .getLocation().toURI()) + java.io.File.pathSeparator
                + Paths.get(GestoreIstanza.class.getProtectionDomain().getCodeSource().getLocation().toURI());
        Process processo = new ProcessBuilder(eseguibileJava.toString(), "-cp", classpath,
                TentativoInAltroProcesso.class.getName(), percorso.toString()).inheritIO().start();
        try {
            assertTrue(processo.waitFor(15, TimeUnit.SECONDS), "Il processo di test non è terminato");
            return processo.exitValue();
        } finally {
            if (processo.isAlive()) {
                processo.destroyForcibly();
                processo.waitFor(5, TimeUnit.SECONDS);
            }
        }
    }

    public static class TentativoInAltroProcesso {

        public static void main(String[] args) {
            try {
                acquisisciERilascia(Paths.get(args[0]));
            } catch (PersistenzaException errore) {
                if (errore.getCause() != null) {
                    throw errore;
                }
                System.exit(2);
            }
        }
    }
}
