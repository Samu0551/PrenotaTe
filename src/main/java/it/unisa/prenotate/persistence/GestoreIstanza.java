package it.unisa.prenotate.persistence;

import it.unisa.prenotate.common.PersistenzaException;
import java.io.IOException;
import java.nio.channels.FileChannel;
import java.nio.channels.FileLock;
import java.nio.channels.OverlappingFileLockException;
import java.nio.file.Path;
import java.nio.file.StandardOpenOption;
import java.util.Objects;

/**
 * @brief Accesso esclusivo al file locale; implementa AutoCloseable.
 *
 * @invariant File prenotate.lock vuoto persistente nella directory di archivio.json; nessun PID o
 * timestamp; OS rilascia lock alla terminazione. File distinto dal JSON sostituito atomicamente.
 *
 * @warning Su sistemi con lock associati al processo, chiudere un secondo canale sullo stesso
 * file dopo un tentativo sovrapposto nella JVM può liberare il lock del primo canale.
 *
 * @note Responsabile assegnato: Giovanni Senatore.
 */
public class GestoreIstanza implements AutoCloseable {

    private FileChannel canale;
    private FileLock lock;

    /**
     * @brief Apre CREATE, WRITE; tryLock immediato. Se null, OverlappingFileLockException o I/O:
     * chiude canale e solleva PersistenzaException.
     *
     * @param percorsoLock Percorso non nullo del file di lock separato dal JSON.
     * @throws NullPointerException Se il percorso è nullo.
     * @throws PersistenzaException In caso di errore di accesso, I/O o persistenza.
     *
     */
    public GestoreIstanza(Path percorsoLock) {
        Objects.requireNonNull(percorsoLock, "Percorso lock obbligatorio");
        try {
            canale = FileChannel.open(percorsoLock, StandardOpenOption.CREATE, StandardOpenOption.WRITE);
            lock = canale.tryLock();
            if (lock != null) {
                return;
            }
        } catch (IOException | OverlappingFileLockException | SecurityException causa) {
            throw erroreAcquisizione(percorsoLock, causa);
        }
        throw erroreAcquisizione(percorsoLock, null);
    }

    /**
     * @brief Idempotente; rilascia lock e chiude canale, anche in caso di avvio fallito. Non
     * cancella file lock.
     *
     * @throws PersistenzaException In caso di errore di accesso, I/O o persistenza.
     *
     */
    @Override
    public void close() {
        try (FileChannel canaleDaChiudere = canale; FileLock lockDaRilasciare = lock) {
            // Le risorse vengono chiuse in ordine inverso: prima il lock, poi il canale.
        } catch (IOException | SecurityException causa) {
            throw new PersistenzaException("Impossibile rilasciare il file di lock", causa);
        } finally {
            lock = null;
            canale = null;
        }
    }

    private PersistenzaException erroreAcquisizione(Path percorsoLock, Throwable causa) {
        PersistenzaException errore = new PersistenzaException(
                "Impossibile acquisire il lock: " + percorsoLock, causa);
        try {
            close();
        } catch (PersistenzaException erroreChiusura) {
            errore.addSuppressed(erroreChiusura);
        }
        return errore;
    }
}
