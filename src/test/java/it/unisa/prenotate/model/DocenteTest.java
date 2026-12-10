package it.unisa.prenotate.model;

import it.unisa.prenotate.common.OperazioneNonConsentitaException;
import java.util.Locale;
import org.junit.jupiter.api.Test;
import org.junit.jupiter.params.ParameterizedTest;
import org.junit.jupiter.params.provider.NullAndEmptySource;
import org.junit.jupiter.params.provider.ValueSource;

import static org.junit.jupiter.api.Assertions.assertEquals;
import static org.junit.jupiter.api.Assertions.assertFalse;
import static org.junit.jupiter.api.Assertions.assertThrows;
import static org.junit.jupiter.api.Assertions.assertTrue;

class DocenteTest {

    @Test
    void creaDocenteAttivoConEmailNormalizzata() {
        Docente docente = new Docente("Ilaria", "Verdi", "  I.Verdi@ATENEO.IT  ");

        assertEquals("Ilaria", docente.getNome());
        assertEquals("Verdi", docente.getCognome());
        assertEquals("i.verdi@ateneo.it", docente.getEmail());
        assertTrue(docente.isAttivo());
    }

    @Test
    void ricostruisceUnDocenteInattivo() {
        Docente docente = new Docente("Ilaria", "Verdi", "I.Verdi@ATENEO.IT", false);

        assertFalse(docente.isAttivo());
        assertEquals("i.verdi@ateneo.it", docente.getEmail());
    }

    @Test
    void normalizzaEmailIndipendentementeDalLocaleDiSistema() {
        Locale precedente = Locale.getDefault();
        try {
            Locale.setDefault(new Locale("tr", "TR"));

            assertEquals("i@ateneo.it", Docente.normalizzaEmail(" I@ATENEO.IT "));
            assertEquals("assente", Docente.normalizzaEmail(" ASSENTE "));
        } finally {
            Locale.setDefault(precedente);
        }
    }

    @ParameterizedTest
    @NullAndEmptySource
    @ValueSource(strings = {" ", "\t", "\u2003"})
    void rifiutaCampiObbligatoriNulliOBianchi(String campo) {
        assertThrows(OperazioneNonConsentitaException.class,
                () -> new Docente(campo, "Verdi", "i@ateneo.it"));
        assertThrows(OperazioneNonConsentitaException.class,
                () -> new Docente("Ilaria", campo, "i@ateneo.it"));
        assertThrows(OperazioneNonConsentitaException.class,
                () -> new Docente("Ilaria", "Verdi", campo));
        assertThrows(OperazioneNonConsentitaException.class, () -> Docente.normalizzaEmail(campo));
    }

    @ParameterizedTest
    @ValueSource(strings = {"ilaria", "@ateneo.it", "ilaria@", "i@@ateneo.it", "i verdi@ateneo.it"})
    void rifiutaEmailConSintassiInvalida(String email) {
        assertThrows(OperazioneNonConsentitaException.class,
                () -> new Docente("Ilaria", "Verdi", email));
    }

    @Test
    void aggiornaIRecapitiMantenendoLoStatoDiAttivazione() {
        Docente docente = new Docente("Ilaria", "Verdi", "i@ateneo.it", false);

        docente.aggiornaDati("Anna", "Rossi", " A.ROSSI@ATENEO.IT ");

        assertEquals("Anna", docente.getNome());
        assertEquals("Rossi", docente.getCognome());
        assertEquals("a.rossi@ateneo.it", docente.getEmail());
        assertFalse(docente.isAttivo());
    }

    @Test
    void unAggiornamentoInvalidoConservaTuttiGliAttributi() {
        Docente docente = new Docente("Ilaria", "Verdi", "i@ateneo.it");

        assertThrows(OperazioneNonConsentitaException.class,
                () -> docente.aggiornaDati("Anna", "Rossi", "email-invalida"));

        assertEquals("Ilaria", docente.getNome());
        assertEquals("Verdi", docente.getCognome());
        assertEquals("i@ateneo.it", docente.getEmail());
        assertTrue(docente.isAttivo());
    }

    @Test
    void laCopiaMantieneGliAttributiDopoLeModificheDellOriginale() {
        Docente originale = new Docente("Ilaria", "Verdi", "i@ateneo.it", false);
        Docente copia = new Docente(originale);

        originale.aggiornaDati("Anna", "Rossi", "a@ateneo.it");
        originale.riattiva();

        assertEquals("Ilaria", copia.getNome());
        assertEquals("Verdi", copia.getCognome());
        assertEquals("i@ateneo.it", copia.getEmail());
        assertFalse(copia.isAttivo());
    }

    @Test
    void rifiutaUnaSorgenteDiCopiaNulla() {
        assertThrows(OperazioneNonConsentitaException.class, () -> new Docente(null));
    }

    @Test
    void disattivaERiattivaRifiutandoLeTransizioniRipetute() {
        Docente docente = new Docente("Ilaria", "Verdi", "i@ateneo.it");

        assertThrows(OperazioneNonConsentitaException.class, docente::riattiva);
        assertTrue(docente.isAttivo());
        docente.disattiva();
        assertFalse(docente.isAttivo());
        assertThrows(OperazioneNonConsentitaException.class, docente::disattiva);
        assertFalse(docente.isAttivo());
        docente.riattiva();
        assertTrue(docente.isAttivo());
    }
}


//ciaooo