package it.unisa.prenotate.common;

import org.junit.jupiter.api.Test;

import static org.junit.jupiter.api.Assertions.assertEquals;
import static org.junit.jupiter.api.Assertions.assertNull;
import static org.junit.jupiter.api.Assertions.assertSame;
import static org.junit.jupiter.api.Assertions.assertThrows;

class OperazioneNonConsentitaExceptionTest {

    @Test
    void conservaIlMessaggioSenzaCausa() {
        String messaggio = "Codice aula duplicato";

        RuntimeException errore = new OperazioneNonConsentitaException(messaggio);

        assertEquals(messaggio, errore.getMessage());
        assertNull(errore.getCause());
    }

    @Test
    void propagaIlTipoSpecificoEConservaLaCausaOriginale() {
        String messaggio = "Identificativo non valido";
        IllegalArgumentException causa = new IllegalArgumentException("Formato UUID non valido");

        RuntimeException errore = assertThrows(OperazioneNonConsentitaException.class, () -> {
            throw new OperazioneNonConsentitaException(messaggio, causa);
        });

        assertEquals(messaggio, errore.getMessage());
        assertSame(causa, errore.getCause());
    }
}

//ciaooo