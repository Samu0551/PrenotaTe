package it.unisa.prenotate.persistence;

import it.unisa.prenotate.common.PersistenzaException;
import java.nio.channels.FileChannel;
import java.nio.channels.FileLock;
import java.nio.file.Path;

/**
 * @brief Accesso esclusivo al file locale; implementa AutoCloseable.
 *
 * @invariant File prenotate.lock vuoto persistente nella directory di archivio.json; nessun PID o
 * timestamp; OS rilascia lock alla terminazione. File distinto dal JSON sostituito atomicamente.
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
     * @param percorsoLock Percorso del file di lock separato dal JSON.
     * @throws PersistenzaException In caso di errore di accesso, I/O o persistenza.
     *
     */
    public GestoreIstanza(Path percorsoLock) {
        throw new UnsupportedOperationException("Da implementare: GestoreIstanza.GestoreIstanza");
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
        throw new UnsupportedOperationException("Da implementare: GestoreIstanza.close");
    }

}
