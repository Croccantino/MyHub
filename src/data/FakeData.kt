package com.myhub.app.data

/**
 * Nodo fittizio dell'albero delle partizioni disco (solo dati di esempio,
 * come nel riferimento HTML). I dati reali delle partizioni arrivano dal server.
 */
data class NodoAlbero(
    val nome: String,
    val cartella: Boolean,
    val dimensioniGb: Double? = null,
    val figli: List<NodoAlbero> = emptyList()
)

object FakeData {
    val alberiDisco: Map<String, NodoAlbero> = mapOf(
        "C:" to NodoAlbero(
            nome = "C:",
            cartella = false,
            figli = listOf(
                NodoAlbero(
                    nome = "System32",
                    cartella = true,
                    figli = listOf(
                        NodoAlbero(nome = "config.sys", cartella = false, dimensioniGb = 0.000004),
                        NodoAlbero(nome = "notepad.exe", cartella = false, dimensioniGb = 0.000201)
                    )
                ),
                NodoAlbero(
                    nome = "Utenti",
                    cartella = true,
                    figli = listOf(
                        NodoAlbero(
                            nome = "Documenti",
                            cartella = true,
                            figli = listOf(
                                NodoAlbero(
                                    nome = "Catalogo",
                                    cartella = true,
                                    figli = listOf(
                                        NodoAlbero(nome = "ricambi.docx", cartella = false, dimensioniGb = 0.000084),
                                        NodoAlbero(nome = "compatibilità.xlsx", cartella = false, dimensioniGb = 0.0012)
                                    )
                                ),
                                NodoAlbero(nome = "fattura.pdf", cartella = false, dimensioniGb = 0.000310)
                            )
                        ),
                        NodoAlbero(nome = "Download", cartella = true)
                    )
                ),
                NodoAlbero(
                    nome = "Programmi",
                    cartella = true,
                    figli = listOf(
                        NodoAlbero(nome = "PostgreSQL", cartella = true),
                        NodoAlbero(nome = "Tailscale", cartella = true)
                    )
                )
            )
        ),
        "D:" to NodoAlbero(
            nome = "D:",
            cartella = false,
            figli = listOf(
                NodoAlbero(
                    nome = "Backup",
                    cartella = true,
                    figli = listOf(NodoAlbero(nome = "db-2026-11.sql", cartella = false, dimensioniGb = 1.4))
                ),
                NodoAlbero(
                    nome = "Schemi tecnici",
                    cartella = true,
                    figli = listOf(NodoAlbero(nome = "manuale.pdf", cartella = false, dimensioniGb = 0.018))
                )
            )
        )
    )
}
