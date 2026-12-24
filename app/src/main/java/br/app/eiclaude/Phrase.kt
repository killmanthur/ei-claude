package br.app.eiclaude

/**
 * Uma frase de ativação e como o modelo Vosk do idioma dela a ouve.
 *
 * [triggers] são as formas que ativam. [decoys] disputam com elas; sem essas palavras,
 * "Ei Cláudio" ou "claro" viram "Ei Claude".
 */
enum class Phrase(
    /** Código do idioma, também usado no nome da pasta do modelo. */
    val language: String,
    val text: String,
    val triggers: Set<String>,
    val decoys: Set<String>,
) {
    PT(
        "pt", "Ei Claude",
        // O modelo conhece "claude", mas ouve a pronúncia brasileira ("ei clódi") como "eclode" ou "e code".
        setOf(
            "ei claude", "e claude", "ei code", "e code", "eclode", "eclodir", "e eclode", "ei eclode",
            // "iCloud", como o ditado costuma escrever a frase; a palavra não existe no modelo.
            "ai claude", "aí claude", "ai code", "aí code",
        ),
        setOf(
            "cláudio", "cláudia", "ei cláudio", "ei cláudia", "e a cláudia", "e o cláudio", "claro",
            "o claude", "com o claude", "pode", "colhe", "cole", "hoje", "ei", "e", "sei", "lei",
            "clara", "clube", "aula", "código", "nublado", "cloro", "cadê", "cara", "de", "que",
            "o", "a", "não", "você", "para", "eu", "pra", "ele", "mais", "acorde", "corre", "core",
            "como", "com", "moço", "gente", "calma", "quanto", "cedo", "acordei", "onde", "agora",
        ),
    ),
    EN(
        "en", "Hey Claude",
        setOf("hey claude", "he claude", "hay claude", "hey clawed", "hey clod"),
        setOf(
            "hey claudia", "claudia", "hey cloud", "cloud", "hey clyde", "clyde", "hey klaus", "klaus",
            "hey class", "class", "hey chloe", "chloe", "hey close", "close", "hey cool", "cool",
            "okay", "hey god", "god", "hey carl", "carl", "hey clock", "crowd", "crown", "clothes",
            "hey", "he", "a", "the", "play", "song", "how", "are", "you", "called", "call", "could",
            "cloudy", "with", "to", "and", "it", "on", "claude", "a claude", "okay claude",
        ),
    ),
    ES(
        "es", "Oye Claude",
        // O modelo não conhece "clod" nem "clode", que são jeitos comuns de dizer o nome.
        setOf(
            "oye claude", "hoy claude", "oye cloud", "oye clavo", "oye clave", "oye clo", "oye claude e",
            "así claude", "así cloud", "así clave", "o de claude", "o de clave", "o de clavo", "o de clo",
            "o claude", "hoy clave", "hoy cloud",
        ),
        setOf(
            "claudia", "claudio", "oye claudia", "oye claudio", "así claudia", "así claudio", "claro",
            "oye claro", "carlos", "oye carlos", "cloro", "oye cloro", "código", "oye código", "oye",
            "oye lo", "hoy", "ayer", "no", "ella", "aplaude", "llueve", "qué", "hora", "es", "que",
            "de", "la", "el", "lo", "a", "o", "y", "así", "hola", "claude", "con claude",
            "hago", "ahora", "para", "clase", "clima", "nublado", "puedes", "cerrar", "teclado",
            "ciclo", "club", "todo", "luego", "tú", "oye tú", "oye clava", "esto",
            "oye clava esto",
        ),
    );

    companion object {
        /** A frase do idioma do aparelho; em outros idiomas, a inglesa. */
        fun of(language: String): Phrase = entries.find { it.language == language } ?: EN
    }
}
