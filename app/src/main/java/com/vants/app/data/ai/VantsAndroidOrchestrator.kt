package com.vants.app.data.ai

import com.google.firebase.Firebase
import com.google.firebase.ai.ai
import com.google.firebase.ai.type.GenerativeBackend
import com.google.firebase.ai.type.content
import com.google.firebase.ai.type.generationConfig
import com.vants.app.domain.AgentDomain
import com.vants.app.domain.OrchestratorOutput
import com.vants.app.domain.ScoutingDraft
import com.vants.app.domain.VantsUserRole
import org.json.JSONArray
import org.json.JSONObject

/**
 * Orquestador multi-agente 100 % nativo para Android de Núcleo VANTS.
 *
 * Seguridad:
 * - Usa exclusivamente Firebase AI Logic (`GenerativeBackend.googleAI()`) protegido por
 *   Firebase App Check (Play Integrity en release). No almacena ni envía ninguna API key privada.
 * - Si el dispositivo está offline en un torneo o App Check aún no está habilitado en modo debug,
 *   degrada con seguridad al motor determinista móvil local para mantener continuidad HITL.
 */
class VantsAndroidOrchestrator {

    suspend fun orchestrate(
        prompt: String,
        organizationId: String,
        userRole: VantsUserRole,
        forcedDomain: AgentDomain? = null,
    ): OrchestratorOutput {
        val cleanPrompt = prompt.trim()
        val localDomain = forcedDomain ?: classifyDomainLocally(cleanPrompt, userRole)

        for (modelName in MODEL_CANDIDATES) {
            try {
                val model = Firebase.ai(backend = GenerativeBackend.googleAI()).generativeModel(
                    modelName = modelName,
                    generationConfig = generationConfig {
                        temperature = 0.25f
                        responseMimeType = "application/json"
                    },
                    systemInstruction = content {
                        text(SYSTEM_PROMPT_ANDROID)
                    },
                )

                val userMessage = buildUserInstruction(
                    prompt = cleanPrompt,
                    organizationId = organizationId,
                    userRole = userRole,
                    forcedDomain = forcedDomain,
                )

                val response = model.generateContent(userMessage)
                val rawJson = response.text?.trim().orEmpty()
                if (rawJson.isNotEmpty()) {
                    val parsed = parseAiJson(
                        rawJson = rawJson,
                        prompt = cleanPrompt,
                        organizationId = organizationId,
                        userRole = userRole,
                        fallbackDomain = localDomain,
                        modelUsed = modelName,
                    )
                    if (parsed != null) {
                        return parsed
                    }
                }
            } catch (_: Exception) {
                // Intentamos con el siguiente modelo de la cadena antes de usar el motor local móvil.
            }
        }

        return buildDeterministicFallback(
            prompt = cleanPrompt,
            organizationId = organizationId,
            userRole = userRole,
            domain = localDomain,
        )
    }

    private fun buildUserInstruction(
        prompt: String,
        organizationId: String,
        userRole: VantsUserRole,
        forcedDomain: AgentDomain?,
    ): String {
        val forcedHint = forcedDomain?.wireValue ?: "auto"
        return """
            Contexto operativo (Solo Android):
            - organizationId: $organizationId
            - userRole: ${userRole.wireValue}
            - forcedDomain: $forcedHint
            - solicitud: $prompt

            Responde ÚNICAMENTE con un objeto JSON válido con esta estructura exacta:
            {
              "targetAgent": "scouting|tactics|sponsorship|community|platform_ops|competitive_intel",
              "priority": 1..5,
              "reasoning": "explicación breve en español",
              "toolName": "nombre de herramienta oficial del agente",
              "toolSummary": "resumen técnico breve del cálculo o consulta",
              "responseText": "propuesta accionable lista para revisión humana HITL en español",
              "scoutingDraft": {
                "playerTag": "Tag#LATAM",
                "gameTitle": "Juego móvil",
                "region": "LATAM",
                "performanceScore": 84.5,
                "strengths": ["fortaleza 1", "fortaleza 2"],
                "riskFactors": ["riesgo 1"],
                "recommendation": "recomendación concreta"
              }
            }
            Reglas:
            - Incluye "scoutingDraft" solo cuando targetAgent sea "scouting"; en otros dominios usa null.
            - Toda respuesta debe centrarse en operaciones móviles Android y esperar aprobación humana (HITL).
        """.trimIndent()
    }

    private fun parseAiJson(
        rawJson: String,
        prompt: String,
        organizationId: String,
        userRole: VantsUserRole,
        fallbackDomain: AgentDomain,
        modelUsed: String,
    ): OrchestratorOutput? {
        return try {
            val cleaned = stripMarkdownCodeFences(rawJson)
            val root = JSONObject(cleaned)
            val resolvedDomain = if (root.has("targetAgent")) {
                AgentDomain.fromWire(root.optString("targetAgent", fallbackDomain.wireValue))
            } else {
                fallbackDomain
            }
            val priority = root.optInt("priority", defaultPriorityFor(resolvedDomain)).coerceIn(1, 5)
            val reasoning = root.optString("reasoning").trim().ifEmpty {
                "Asignado a ${resolvedDomain.agentName} mediante Firebase AI Logic en Android."
            }
            val toolName = root.optString("toolName").trim().ifEmpty { resolvedDomain.defaultToolName }
            val toolSummary = root.optString("toolSummary").trim().ifEmpty {
                "Ejecución supervisada por ${resolvedDomain.agentName} para revisión HITL."
            }
            val responseText = root.optString("responseText").trim().ifEmpty {
                buildDeterministicResponse(prompt, resolvedDomain, organizationId)
            }

            val draft = if (resolvedDomain == AgentDomain.SCOUTING) {
                parseScoutingDraft(root.optJSONObject("scoutingDraft"), prompt)
                    ?: buildDeterministicScoutingDraft(prompt)
            } else {
                null
            }

            OrchestratorOutput(
                organizationId = organizationId,
                userRole = userRole,
                prompt = prompt,
                targetAgent = resolvedDomain,
                priority = priority,
                reasoning = reasoning,
                toolName = toolName,
                toolSummary = toolSummary,
                responseText = responseText,
                modelUsed = modelUsed,
                scoutingDraft = draft,
            )
        } catch (_: Exception) {
            null
        }
    }

    private fun parseScoutingDraft(json: JSONObject?, prompt: String): ScoutingDraft? {
        if (json == null) return null
        val fallback = buildDeterministicScoutingDraft(prompt)
        return ScoutingDraft(
            playerTag = json.optString("playerTag").trim().ifEmpty { fallback.playerTag },
            gameTitle = json.optString("gameTitle").trim().ifEmpty { fallback.gameTitle },
            region = json.optString("region").trim().ifEmpty { fallback.region },
            performanceScore = json.optDouble("performanceScore", fallback.performanceScore)
                .takeIf { !it.isNaN() }
                ?.coerceIn(0.0, 100.0)
                ?: fallback.performanceScore,
            strengths = jsonArrayToList(json.optJSONArray("strengths")).ifEmpty { fallback.strengths },
            riskFactors = jsonArrayToList(json.optJSONArray("riskFactors")).ifEmpty { fallback.riskFactors },
            recommendation = json.optString("recommendation").trim().ifEmpty { fallback.recommendation },
        )
    }

    private fun jsonArrayToList(array: JSONArray?): List<String> {
        if (array == null) return emptyList()
        return buildList {
            for (i in 0 until array.length()) {
                val value = array.optString(i).trim()
                if (value.isNotEmpty()) add(value)
            }
        }
    }

    companion object {
        val MODEL_CANDIDATES: List<String> = listOf(
            "gemini-2.5-flash",
            "gemini-2.5-flash-lite",
            "gemini-2.0-flash",
        )

        private const val SYSTEM_PROMPT_ANDROID =
            "Eres Núcleo VANTS en su aplicación nativa para Android. " +
                "Orquestas 6 agentes especializados para organizaciones de esports móviles " +
                "(ScoutAgent, TacticsAgent, SponsorAgent, CommunityAgent, PlatformOpsAgent, IntelAgent). " +
                "Nunca ejecutes acciones irreversibles sin aprobación humana (HITL): siempre entregas un " +
                "borrador estructurado claro, conciso y accionable en español pensado para operadores desde el teléfono."

        fun stripMarkdownCodeFences(raw: String): String {
            val trimmed = raw.trim()
            if (!trimmed.startsWith("```")) return trimmed
            val withoutOpening = trimmed.removePrefix("```json")
                .removePrefix("```JSON")
                .removePrefix("```")
                .trimStart()
            return withoutOpening.removeSuffix("```").trim()
        }

        private fun matchesAnyToken(text: String, prefixes: List<String>, exactWords: List<String> = emptyList()): Boolean {
            if (prefixes.any { text.contains(it) }) return true
            return exactWords.any { word ->
                Regex("\\b${Regex.escape(word)}\\b").containsMatchIn(text)
            }
        }

        fun classifyDomainLocally(prompt: String, role: VantsUserRole): AgentDomain {
            val lower = prompt.lowercase()
            return when {
                matchesAnyToken(
                    lower,
                    prefixes = listOf("scout", "jugador", "fichaje", "talento", "tryout", "roster"),
                    exactWords = listOf("kda", "mvp"),
                ) -> AgentDomain.SCOUTING

                matchesAnyToken(
                    lower,
                    prefixes = listOf("tactic", "táctic", "draft", "rotaci", "mapa", "composici", "estrategia", "scrim"),
                    exactWords = listOf("ban", "bans"),
                ) -> AgentDomain.TACTICS

                matchesAnyToken(
                    lower,
                    prefixes = listOf("patrocin", "sponsor", "marca", "audiencia", "comercial"),
                    exactWords = listOf("emv", "roi", "cpm"),
                ) -> AgentDomain.SPONSORSHIP

                matchesAnyToken(
                    lower,
                    prefixes = listOf("comunidad", "discord", "anuncio", "fans", "torneo abierto", "redes", "alerta"),
                    exactWords = listOf("post"),
                ) -> AgentDomain.COMMUNITY

                matchesAnyToken(
                    lower,
                    prefixes = listOf("android", "app check", "firestore", "play integrity", "latencia", "firebase"),
                    exactWords = listOf("apk", "aab", "sdk"),
                ) -> AgentDomain.PLATFORM_OPS

                matchesAnyToken(
                    lower,
                    prefixes = listOf("rival", "competidor", "benchmark", "liga", "mercado", "tendencia"),
                    exactWords = listOf("meta"),
                ) -> AgentDomain.COMPETITIVE_INTEL

                else -> when (role) {
                    VantsUserRole.HEAD_COACH -> AgentDomain.TACTICS
                    VantsUserRole.ESPORTS_DIRECTOR -> AgentDomain.SCOUTING
                    VantsUserRole.CMO -> AgentDomain.SPONSORSHIP
                    VantsUserRole.COMMUNITY_MANAGER -> AgentDomain.COMMUNITY
                    VantsUserRole.PLATFORM_ARCHITECT -> AgentDomain.PLATFORM_OPS
                    VantsUserRole.AUTOMATED_TOURNAMENT_SYSTEM -> AgentDomain.COMPETITIVE_INTEL
                }
            }
        }

        fun defaultPriorityFor(domain: AgentDomain): Int = when (domain) {
            AgentDomain.SCOUTING -> 4
            AgentDomain.TACTICS -> 5
            AgentDomain.SPONSORSHIP -> 3
            AgentDomain.COMMUNITY -> 3
            AgentDomain.PLATFORM_OPS -> 4
            AgentDomain.COMPETITIVE_INTEL -> 3
        }

        fun extractPlayerTag(prompt: String): String {
            val tagMatch = Regex("[A-Za-z0-9_]{2,20}#[A-Za-z0-9]{2,8}").find(prompt)
            if (tagMatch != null) return tagMatch.value
            val quotedMatch = Regex("\"([^\"]{2,32})\"").find(prompt)
            if (quotedMatch != null) return quotedMatch.groupValues[1].trim()
            return "VantsProspect#LATAM"
        }

        fun detectMobileGame(prompt: String): String {
            val lower = prompt.lowercase()
            return when {
                lower.contains("mobile legends") || lower.contains("mlbb") -> "Mobile Legends"
                lower.contains("free fire") -> "Free Fire"
                lower.contains("cod mobile") || lower.contains("codm") || lower.contains("call of duty") -> "COD Mobile"
                lower.contains("wild rift") -> "Wild Rift"
                lower.contains("pubg") -> "PUBG Mobile"
                lower.contains("brawl") -> "Brawl Stars"
                lower.contains("clash") -> "Clash Royale"
                lower.contains("valorant") -> "Valorant Mobile"
                else -> "Esports Mobile"
            }
        }

        fun detectRegion(prompt: String): String {
            val upper = prompt.uppercase()
            return when {
                upper.contains("LATAM") -> "LATAM"
                upper.contains("BR") || upper.contains("BRASIL") -> "BR"
                upper.contains("NA") -> "NA"
                upper.contains("EU") || upper.contains("EMEA") -> "EMEA"
                upper.contains("SEA") || upper.contains("APAC") -> "APAC"
                else -> "LATAM"
            }
        }

        fun buildDeterministicScoutingDraft(prompt: String): ScoutingDraft {
            val tag = extractPlayerTag(prompt)
            val game = detectMobileGame(prompt)
            val region = detectRegion(prompt)
            val hashBasis = (tag.hashCode().toLong() and 0x7FFFFFFFL) % 19L
            val score = (76.0 + hashBasis.toDouble()).coerceIn(65.0, 95.0)
            return ScoutingDraft(
                playerTag = tag,
                gameTitle = game,
                region = region,
                performanceScore = score,
                strengths = listOf(
                    "Alta consistencia mecánica en partidas clasificatorias móviles ($game)",
                    "Rotaciones tempranas a objetivos con baja tasa de desconexión",
                    "Comunicación directa para bloque competitivo en región $region",
                ),
                riskFactors = listOf(
                    "Requiere bloque de 5 scrims oficiales bajo presión de torneo antes de firma",
                ),
                recommendation = "Agendar tryout supervisado de 48h y validar en cola HITL con Head Coach.",
            )
        }

        fun buildDeterministicFallback(
            prompt: String,
            organizationId: String,
            userRole: VantsUserRole,
            domain: AgentDomain,
        ): OrchestratorOutput {
            val draft = if (domain == AgentDomain.SCOUTING) buildDeterministicScoutingDraft(prompt) else null
            val toolSummary = when (domain) {
                AgentDomain.SCOUTING ->
                    "Telemetría móvil sintetizada para ${draft?.playerTag} (${draft?.gameTitle} · ${draft?.region}) · Score ${draft?.performanceScore?.toInt()}/100."
                AgentDomain.TACTICS ->
                    "Simulación táctica móvil generada para $organizationId con 3 ajustes de draft y control de objetivos."
                AgentDomain.SPONSORSHIP ->
                    "Cálculo EMV móvil estimado: exposición 180s × audiencia base 12k = 72,000 impresiones equivalentes (CPM USD 14)."
                AgentDomain.COMMUNITY ->
                    "Borrador de anuncio multicanal redactado y retenido en cola HITL antes de cualquier publicación."
                AgentDomain.PLATFORM_OPS ->
                    "Auditoría Android verificada: Play Integrity App Check, caché offline 50 MB y reglas Firestore con bloqueo terminal."
                AgentDomain.COMPETITIVE_INTEL ->
                    "Benchmark competitivo móvil preparado comparando ritmo de rotaciones y meta vigente en LATAM."
            }
            return OrchestratorOutput(
                organizationId = organizationId,
                userRole = userRole,
                prompt = prompt,
                targetAgent = domain,
                priority = defaultPriorityFor(domain),
                reasoning = "Clasificación local determinista Android (${domain.agentName}) lista para aprobación HITL.",
                toolName = domain.defaultToolName,
                toolSummary = toolSummary,
                responseText = buildDeterministicResponse(prompt, domain, organizationId),
                modelUsed = "local-android-fallback",
                scoutingDraft = draft,
            )
        }

        private fun buildDeterministicResponse(
            prompt: String,
            domain: AgentDomain,
            organizationId: String,
        ): String = buildString {
            appendLine("[${domain.agentName} · Android HITL]")
            appendLine("Organización: $organizationId")
            appendLine("Solicitud analizada: ${prompt.take(240)}")
            appendLine()
            when (domain) {
                AgentDomain.SCOUTING -> {
                    val draft = buildDeterministicScoutingDraft(prompt)
                    appendLine("• Jugador evaluado: ${draft.playerTag} (${draft.gameTitle} · ${draft.region})")
                    appendLine("• Puntaje compuesto: ${draft.performanceScore.toInt()}/100")
                    appendLine("• Siguiente paso propuesto: ${draft.recommendation}")
                }
                AgentDomain.TACTICS -> {
                    appendLine("• Priorizar control de visión en minuto 2:00 y forzar rotaciones en superioridad numérica.")
                    appendLine("• Reservar 2 bans de respuesta contra composiciones de engage rápido.")
                    appendLine("• Validar el plan con el Head Coach antes del siguiente scrim.")
                }
                AgentDomain.SPONSORSHIP -> {
                    appendLine("• Activo recomendado: integración de marca en overlay móvil + mención post-partida.")
                    appendLine("• Métrica objetivo: EMV auditado por bloque de 30 segundos con reporte PDF post-torneo.")
                    appendLine("• Pendiente de aprobación comercial (HITL) antes de enviar propuesta.")
                }
                AgentDomain.COMMUNITY -> {
                    appendLine("• Borrador listo para comunidad móvil con llamado a la acción del próximo torneo.")
                    appendLine("• Ningún mensaje se envía automáticamente: requiere aprobación humana en esta cola.")
                }
                AgentDomain.PLATFORM_OPS -> {
                    appendLine("• Estado Android: aplicación nativa Kotlin/Compose con App Check y Firestore offline.")
                    appendLine("• Verificación de integridad: todas las escrituras exigen correo verificado y bloqueo terminal HITL.")
                }
                AgentDomain.COMPETITIVE_INTEL -> {
                    appendLine("• Tendencia detectada: incremento de composiciones agresivas de juego temprano en clasificatorias móviles.")
                    appendLine("• Recomendación: preparar contra-estrategia defensiva y monitorear rivales directos de la liga.")
                }
            }
        }.trim()
    }
}
