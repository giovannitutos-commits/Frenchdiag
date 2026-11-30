package br.com.frenchdiag.data

import org.junit.Assert.*
import org.junit.Test

class ConnectionHintsTest {
    @Test fun knownTechnicalMessagesGetGuidance() {
        assertNotNull(friendlyConnectionHint("O adaptador não respondeu a 010C. Verifique a conexão e tente novamente."))
        assertNotNull(friendlyConnectionHint("ELM conectado, mas a ECU não respondeu ao OBD-II. Ligue a ignição."))
        assertNotNull(friendlyConnectionHint("Não foi possível conectar por Bluetooth SPP. Confira o pareamento"))
        assertNotNull(friendlyConnectionHint("Ative o Bluetooth nas configurações do Android."))
    }
    @Test fun normalStatesHaveNoHint() {
        assertNull(friendlyConnectionHint("Pronto para conectar"))
        assertNull(friendlyConnectionHint("Conectando ao ELM327…"))
        assertNull(friendlyConnectionHint(null))
    }
}
