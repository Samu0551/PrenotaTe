package it.unisa.prenotate.persistence;

import it.unisa.prenotate.common.PersistenzaException;
import java.io.IOException;
import java.nio.channels.FileChannel;
import java.nio.channels.FileLock;
import java.nio.channels.OverlappingFileLockException;
import java.nio.file.Files;
import java.nio.file.NoSuchFileException;
import java.nio.file.Path;
import java.nio.file.StandardOpenOption;
import java.util.HashSet;
import java.util.Objects;
import java.util.Set;

/**
 * @brief Accesso esclusivo al file locale; implementa AutoCloseable.
 *
 * @invariant File prenotate.lock vuoto persistente nella directory di archivio.json; nessun PID o
 * timestamp; OS rilascia lock alla terminazione. File distinto dal JSON sostituito atomicamente.
 *
 * @invariant Il registro statico coordina le acquisizioni effettuate tramite GestoreIstanza
 * nella stessa JVM. Il controllo dei percorsi equivalenti, l’apertura e la chiusura sono
 * protetti dallo stesso monitor. FileLock coordina i processi distinti.
 *
 * @note Responsabile assegnato: Giovanni Senatore.
 */
public class GestoreIstanza implements AutoCloseable {

    private static final Set<Path> PERCORSI_BLOCCATI = new HashSet<>();

    private final Path percorsoLock;
    private FileChannel canale;
    private FileLock lock;

    /**
     * @brief Rifiuta un file già bloccato da un GestoreIstanza nella JVM prima di aprire un canale.
     * Altrimenti apre con CREATE e WRITE e usa tryLock senza attendere il rilascio del FileLock.
     * Registra il percorso solo dopo l’acquisizione. In caso di errore chiude l’eventuale canale
     * aperto e conserva la causa. Una sovrapposizione nella JVM ha come causa
     * OverlappingFileLockException.
     *
     * @param percorsoLock Percorso non nullo del file di lock separato dal JSON.
     * @throws NullPointerException Se il percorso è nullo.
     * @throws PersistenzaException In caso di errore di accesso, I/O o persistenza.
     *
     */
    public GestoreIstanza(Path percorsoLock) {
        Objects.requireNonNull(percorsoLock, "Percorso lock obbligatorio");
        try {
            this.percorsoLock = percorsoLock.toAbsolutePath();
        } catch (SecurityException causa) {
            throw new PersistenzaException("Impossibile risolvere il percorso del lock", causa);
        }
        synchronized (PERCORSI_BLOCCATI) {
            try {
                for (Path bloccato : PERCORSI_BLOCCATI) {
                    if (stessoFile(this.percorsoLock, bloccato)) {
                        throw new OverlappingFileLockException();
                    }
                }
                canale = FileChannel.open(this.percorsoLock, StandardOpenOption.CREATE, StandardOpenOption.WRITE);
                lock = canale.tryLock();
                if (lock != null) {
                    PERCORSI_BLOCCATI.add(this.percorsoLock);
                    return;
                }
            } catch (IOException | OverlappingFileLockException | SecurityException causa) {
                throw erroreAcquisizione(causa);
            }
            throw erroreAcquisizione(null);
        }
    }

    /**
     * @brief Idempotente. Rilascia il lock, chiude il canale e rimuove il percorso dal
     * registro sotto lo stesso monitor. Conserva il file di lock.
     *
     * @throws PersistenzaException In caso di errore di accesso, I/O o persistenza.
     *
     */
    @Override
    public void close() {
        synchronized (PERCORSI_BLOCCATI) {
            if (canale == null) {
                return;
            }
            try {
                chiudiRisorse();
            } finally {
                PERCORSI_BLOCCATI.remove(percorsoLock);
            }
        }
    }

    private static boolean stessoFile(Path percorso, Path bloccato) throws IOException {
        if (percorso.equals(bloccato)) {
            return true;
        }
        try {
            return Files.isSameFile(percorso, bloccato);
        } catch (NoSuchFileException assente) {
            // Un percorso ancora inesistente non identifica un file già bloccato.
            return false;
        }
    }

    private void chiudiRisorse() {
        try (FileChannel canaleDaChiudere = canale; FileLock lockDaRilasciare = lock) {
            // Le risorse vengono chiuse in ordine inverso: prima il lock, poi il canale.
        } catch (IOException | SecurityException causa) {
            throw new PersistenzaException("Impossibile rilasciare il file di lock", causa);
        } finally {
            lock = null;
            canale = null;
        }
    }

    private PersistenzaException erroreAcquisizione(Throwable causa) {
        PersistenzaException errore = new PersistenzaException(
                "Impossibile acquisire il lock: " + percorsoLock, causa);
        try {
            chiudiRisorse();
        } catch (PersistenzaException erroreChiusura) {
            errore.addSuppressed(erroreChiusura);
        }
        return errore;
    }
}
