package it.unisa.prenotate.common;

import java.io.IOException;
import org.junit.jupiter.api.Test;

import static org.junit.jupiter.api.Assertions.assertEquals;
import static org.junit.jupiter.api.Assertions.assertNull;
import static org.junit.jupiter.api.Assertions.assertSame;
import static org.junit.jupiter.api.Assertions.assertThrows;

class PersistenzaExceptionTest {

    @Test
    void conservaIlMessaggioSenzaCausa() {
        String messaggio = "File di lock occupato";

        RuntimeException errore = new PersistenzaException(messaggio);

        assertEquals(messaggio, errore.getMessage());
        assertNull(errore.getCause());
    }

    @Test
    void propagaIlTipoSpecificoEConservaLaCausaOriginale() {
        String messaggio = "Impossibile leggere l’archivio";
        IOException causa = new IOException("Lettura interrotta");

        RuntimeException errore = assertThrows(PersistenzaException.class, () -> {
            throw new PersistenzaException(messaggio, causa);
        });

        assertEquals(messaggio, errore.getMessage());
        assertSame(causa, errore.getCause());
    }
}

//ciaooo