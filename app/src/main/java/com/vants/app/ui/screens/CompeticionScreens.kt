package com.vants.app.ui.screens

import androidx.compose.foundation.BorderStroke
import androidx.compose.foundation.background
import androidx.compose.foundation.border
import androidx.compose.foundation.clickable
import androidx.compose.foundation.horizontalScroll
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.PaddingValues
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.Spacer
import androidx.compose.foundation.layout.fillMaxSize
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.height
import androidx.compose.foundation.layout.navigationBarsPadding
import androidx.compose.foundation.layout.offset
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.size
import androidx.compose.foundation.layout.width
import androidx.compose.foundation.lazy.LazyColumn
import androidx.compose.foundation.lazy.items
import androidx.compose.foundation.rememberScrollState
import androidx.compose.foundation.shape.CircleShape
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.automirrored.filled.ArrowBack
import androidx.compose.material.icons.filled.AccountTree
import androidx.compose.material.icons.filled.CalendarMonth
import androidx.compose.material.icons.filled.EmojiEvents
import androidx.compose.material.icons.filled.Groups
import androidx.compose.material.icons.filled.Home
import androidx.compose.material.icons.filled.Leaderboard
import androidx.compose.material.icons.filled.Menu
import androidx.compose.material.icons.filled.Public
import androidx.compose.material.icons.filled.Schedule
import androidx.compose.material.icons.filled.Search
import androidx.compose.material.icons.filled.Verified
import androidx.compose.material3.CircularProgressIndicator
import androidx.compose.material3.Icon
import androidx.compose.material3.LinearProgressIndicator
import androidx.compose.material3.OutlinedTextField
import androidx.compose.material3.OutlinedTextFieldDefaults
import androidx.compose.material3.Text
import androidx.compose.runtime.Composable
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableIntStateOf
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.remember
import androidx.compose.runtime.setValue
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.draw.clip
import androidx.compose.ui.draw.shadow
import androidx.compose.ui.graphics.Brush
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.graphics.StrokeCap
import androidx.compose.ui.graphics.vector.ImageVector
import androidx.compose.ui.platform.LocalUriHandler
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.text.style.TextAlign
import androidx.compose.ui.text.style.TextOverflow
import androidx.compose.ui.unit.Dp
import androidx.compose.ui.unit.dp
import androidx.compose.ui.unit.sp
import com.vants.app.domain.FilaRanking
import com.vants.app.domain.TorneoVants
import com.vants.app.domain.VantsCompeticion
import com.vants.app.ui.CompeticionState

/* ============================================================
   Competición VANTS (Android): torneos, ficha de torneo y ranking.
   Estilo de transmisión: negro profundo, rojo VANTS, oro para premios.
   ============================================================ */

private val Rojo = Color(0xFFFF1F3D)
private val RojoOscuro = Color(0xFF3A0A12)
private val Oro = Color(0xFFF5C044)
private val Verde = Color(0xFF3DDC84)
private val Fondo = Color(0xFF07070A)
private val Tarjeta = Color(0xFF111116)
private val Borde = Color(0xFF24242C)
private val Gris = Color(0xFF8E8E9A)

/* ---------- Piezas comunes ---------- */

@Composable
private fun Cabecera(etiqueta: String, titulo: String, subtitulo: String?) {
    Box(
        modifier = Modifier
            .fillMaxWidth()
            .background(Brush.verticalGradient(listOf(RojoOscuro, Fondo)))
            .padding(horizontal = 18.dp, vertical = 20.dp),
    ) {
        Column {
            Text(etiqueta.uppercase(), color = Rojo, fontSize = 10.sp, fontWeight = FontWeight.Bold, letterSpacing = 1.6.sp)
            Spacer(Modifier.height(6.dp))
            Text(titulo.uppercase(), color = Color.White, fontSize = 30.sp, fontWeight = FontWeight.Black, letterSpacing = 0.5.sp)
            if (subtitulo != null) {
                Spacer(Modifier.height(4.dp))
                Text(subtitulo, color = Gris, fontSize = 13.sp)
            }
        }
    }
}

@Composable
private fun Chip(texto: String, color: Color, fondo: Color = color.copy(alpha = 0.14f), punto: Boolean = false) {
    Row(
        modifier = Modifier
            .clip(RoundedCornerShape(6.dp))
            .background(fondo)
            .border(1.dp, color.copy(alpha = 0.45f), RoundedCornerShape(6.dp))
            .padding(horizontal = 8.dp, vertical = 3.dp),
        verticalAlignment = Alignment.CenterVertically,
    ) {
        if (punto) {
            Box(Modifier.size(6.dp).clip(CircleShape).background(color))
            Spacer(Modifier.width(5.dp))
        }
        Text(texto.uppercase(), color = color, fontSize = 10.sp, fontWeight = FontWeight.Bold, letterSpacing = 0.6.sp)
    }
}

@Composable
private fun Iniciales(texto: String, tam: Dp, borde: Color = Borde, fondo: Color = Color(0xFF1C1C24)) {
    Box(
        modifier = Modifier
            .size(tam)
            .clip(CircleShape)
            .background(fondo)
            .border(2.dp, borde, CircleShape),
        contentAlignment = Alignment.Center,
    ) {
        Text(texto.take(2).uppercase(), color = Color.White, fontWeight = FontWeight.Black, fontSize = (tam.value * 0.32f).sp)
    }
}

@Composable
private fun Cargando() {
    Box(Modifier.fillMaxWidth().padding(40.dp), contentAlignment = Alignment.Center) { CircularProgressIndicator(color = Rojo) }
}

@Composable
private fun Vacio(titulo: String, texto: String, accion: String? = null, onAccion: () -> Unit = {}) {
    Column(
        modifier = Modifier
            .fillMaxWidth()
            .padding(16.dp)
            .clip(RoundedCornerShape(14.dp))
            .background(Tarjeta)
            .border(1.dp, Borde, RoundedCornerShape(14.dp))
            .padding(20.dp),
        verticalArrangement = Arrangement.spacedBy(8.dp),
    ) {
        Text(titulo.uppercase(), color = Color.White, fontWeight = FontWeight.Black, fontSize = 15.sp)
        Text(texto, color = Gris, fontSize = 13.sp)
        if (accion != null) {
            Text(accion.uppercase(), color = Rojo, fontWeight = FontWeight.Bold, fontSize = 12.sp, modifier = Modifier.clickable { onAccion() }.padding(top = 4.dp))
        }
    }
}

/** Color de marca por juego móvil para el banner de la tarjeta. */
private fun colorJuego(slug: String): Color = when {
    slug.contains("free") -> Color(0xFFFF7A00)
    slug.contains("wild") -> Color(0xFF2F8CFF)
    slug.contains("mlbb") || slug.contains("legends") -> Color(0xFFB98CFF)
    slug.contains("cod") -> Color(0xFF8BC34A)
    else -> Rojo
}

/* ---------- Lista de torneos ---------- */

@Composable
fun TorneosScreen(
    state: CompeticionState,
    onAbrir: (String) -> Unit,
    onReintentar: () -> Unit,
    urlCrear: String,
) {
    var busqueda by remember { mutableStateOf("") }
    var juego by remember { mutableStateOf<String?>(null) }
    val uri = LocalUriHandler.current
    val resumen = VantsCompeticion.resumen(state.torneos)
    val visibles = VantsCompeticion.buscar(state.torneos, busqueda).filter { juego == null || it.juegoSlug.contains(juego!!) }

    LazyColumn(modifier = Modifier.fillMaxSize().background(Fondo), contentPadding = PaddingValues(bottom = 24.dp)) {
        item { Cabecera("Plataforma competitiva", "Torneos", "Encuentra tu próxima competencia o crea la tuya") }
        item {
            Row(Modifier.fillMaxWidth().padding(horizontal = 16.dp).border(1.dp, Borde, RoundedCornerShape(12.dp))) {
                listOf(
                    Triple(resumen.abiertos, "Inscripción\nabierta", Rojo),
                    Triple(resumen.enCurso, "En curso", Oro),
                    Triple(resumen.total, "Torneos\ntotales", Color.White),
                ).forEachIndexed { i, (n, l, c) ->
                    Column(Modifier.weight(1f).padding(12.dp)) {
                        Text(n.toString(), color = c, fontSize = 24.sp, fontWeight = FontWeight.Black)
                        Text(l.uppercase(), color = Gris, fontSize = 9.sp, fontWeight = FontWeight.Bold, lineHeight = 11.sp, letterSpacing = 0.6.sp)
                    }
                    if (i < 2) Box(Modifier.width(1.dp).height(64.dp).background(Borde))
                }
            }
        }
        item {
            OutlinedTextField(
                value = busqueda,
                onValueChange = { busqueda = it },
                placeholder = { Text("Torneo, juego o región", color = Gris, fontSize = 14.sp) },
                leadingIcon = { Icon(Icons.Filled.Search, contentDescription = null, tint = Gris) },
                singleLine = true,
                shape = RoundedCornerShape(24.dp),
                colors = OutlinedTextFieldDefaults.colors(
                    focusedBorderColor = Rojo, unfocusedBorderColor = Borde,
                    focusedContainerColor = Tarjeta, unfocusedContainerColor = Tarjeta,
                    focusedTextColor = Color.White, unfocusedTextColor = Color.White, cursorColor = Rojo,
                ),
                modifier = Modifier.fillMaxWidth().padding(horizontal = 16.dp, vertical = 14.dp),
            )
        }
        item {
            Row(Modifier.horizontalScroll(rememberScrollState()).padding(horizontal = 16.dp), horizontalArrangement = Arrangement.spacedBy(8.dp)) {
                FiltroJuego("Todos", juego == null) { juego = null }
                VantsCompeticion.JUEGOS_MOVIL.forEach { (slug, nombre) -> FiltroJuego(nombre, juego == slug) { juego = slug } }
            }
            Spacer(Modifier.height(12.dp))
        }
        when {
            state.cargandoTorneos -> item { Cargando() }
            state.errorTorneos != null -> item { Vacio("No se pudieron cargar los torneos", "Revisa tu conexión (${state.errorTorneos}).", "Reintentar", onReintentar) }
            visibles.isEmpty() -> item {
                Vacio(
                    "Aún no hay torneos móviles abiertos",
                    "Los torneos de Free Fire, Wild Rift, Mobile Legends y CoD Mobile aparecerán aquí en cuanto abran inscripciones.",
                    "Crear un torneo en vants.cc",
                ) { uri.openUri(urlCrear) }
            }
            else -> items(visibles, key = { it.slug }) { t ->
                TarjetaTorneo(t, state.inscritos[t.slug], onClick = { onAbrir(t.slug) })
            }
        }
    }
}

@Composable
private fun FiltroJuego(texto: String, activo: Boolean, onClick: () -> Unit) {
    Text(
        texto.uppercase(),
        color = if (activo) Color.White else Gris,
        fontSize = 11.sp,
        fontWeight = FontWeight.Bold,
        modifier = Modifier
            .clip(RoundedCornerShape(20.dp))
            .background(if (activo) Rojo else Tarjeta)
            .border(1.dp, if (activo) Rojo else Borde, RoundedCornerShape(20.dp))
            .clickable { onClick() }
            .padding(horizontal = 14.dp, vertical = 8.dp),
    )
}

@Composable
private fun BannerJuego(t: TorneoVants, alto: Dp, esquina: Dp) {
    val c = colorJuego(t.juegoSlug)
    Box(
        modifier = Modifier
            .fillMaxWidth()
            .height(alto)
            .clip(RoundedCornerShape(topStart = esquina, topEnd = esquina))
            .background(Brush.linearGradient(listOf(c.copy(alpha = 0.55f), Color(0xFF14141B), Fondo))),
    ) {
        Text(
            t.juegoNombre.uppercase(),
            color = Color.White.copy(alpha = 0.10f),
            fontSize = 46.sp,
            fontWeight = FontWeight.Black,
            maxLines = 1,
            modifier = Modifier.align(Alignment.CenterEnd).padding(end = 8.dp),
        )
        Row(Modifier.padding(10.dp), horizontalArrangement = Arrangement.spacedBy(6.dp)) {
            Chip(t.juegoNombre, Verde, punto = true)
            if (t.enCurso) Chip("En vivo", Rojo, punto = true)
        }
        VantsCompeticion.fechaCorta(t.inicio)?.let {
            Row(
                Modifier.align(Alignment.BottomEnd).padding(10.dp).clip(RoundedCornerShape(6.dp)).background(Color.Black.copy(alpha = 0.6f)).padding(horizontal = 8.dp, vertical = 4.dp),
                verticalAlignment = Alignment.CenterVertically,
            ) {
                Icon(Icons.Filled.Schedule, null, tint = Color.White, modifier = Modifier.size(12.dp))
                Spacer(Modifier.width(4.dp))
                Text(it, color = Color.White, fontSize = 10.sp, fontWeight = FontWeight.Bold)
            }
        }
    }
}

@Composable
private fun DatoMini(icono: ImageVector, texto: String) {
    Row(verticalAlignment = Alignment.CenterVertically) {
        Icon(icono, null, tint = Gris, modifier = Modifier.size(13.dp))
        Spacer(Modifier.width(4.dp))
        Text(texto, color = Gris, fontSize = 11.sp, maxLines = 1, overflow = TextOverflow.Ellipsis)
    }
}

@Composable
private fun BarraCupos(inscritos: Int?, max: Int?, unidad: String = "equipos") {
    val n = inscritos ?: 0
    LinearProgressIndicator(
        progress = { VantsCompeticion.progresoCupos(n, max) },
        color = Rojo,
        trackColor = Color(0xFF26262E),
        strokeCap = StrokeCap.Round,
        modifier = Modifier.fillMaxWidth().height(5.dp),
    )
    Spacer(Modifier.height(6.dp))
    Row(Modifier.fillMaxWidth(), horizontalArrangement = Arrangement.SpaceBetween) {
        Text(if (max != null) "$n/$max ${unidad.uppercase()}" else "$n ${unidad.uppercase()}", color = Color.White, fontSize = 10.sp, fontWeight = FontWeight.Bold)
        if (max != null) Text("QUEDAN ${(max - n).coerceAtLeast(0)} CUPOS", color = Gris, fontSize = 10.sp, fontWeight = FontWeight.Bold)
    }
}

@Composable
private fun TarjetaTorneo(t: TorneoVants, inscritos: Int?, onClick: () -> Unit) {
    Column(
        modifier = Modifier
            .fillMaxWidth()
            .padding(horizontal = 16.dp, vertical = 7.dp)
            .clip(RoundedCornerShape(14.dp))
            .background(Tarjeta)
            .border(1.dp, if (t.enCurso) Rojo.copy(alpha = 0.6f) else Borde, RoundedCornerShape(14.dp))
            .clickable { onClick() },
    ) {
        BannerJuego(t, alto = 104.dp, esquina = 14.dp)
        Column(Modifier.padding(horizontal = 14.dp)) {
            Box(Modifier.offset(y = (-20).dp)) { Iniciales(t.juegoNombre.ifBlank { t.nombre }, 44.dp, borde = Oro) }
            Text(t.nombre.uppercase(), color = Color.White, fontSize = 16.sp, fontWeight = FontWeight.Black, maxLines = 2, overflow = TextOverflow.Ellipsis, modifier = Modifier.offset(y = (-12).dp))
            Row(Modifier.offset(y = (-6).dp), horizontalArrangement = Arrangement.spacedBy(12.dp)) {
                DatoMini(Icons.Filled.CalendarMonth, VantsCompeticion.fechaCorta(t.inicio) ?: "Fecha por anunciar")
                t.formato?.let { DatoMini(Icons.Filled.AccountTree, it) }
            }
            Spacer(Modifier.height(4.dp))
            BarraCupos(inscritos, t.maxEquipos)
            Spacer(Modifier.height(10.dp))
            Row(Modifier.fillMaxWidth().padding(bottom = 14.dp), horizontalArrangement = Arrangement.SpaceBetween, verticalAlignment = Alignment.CenterVertically) {
                Row(verticalAlignment = Alignment.CenterVertically) {
                    Icon(Icons.Filled.EmojiEvents, null, tint = Oro, modifier = Modifier.size(16.dp))
                    Spacer(Modifier.width(5.dp))
                    Text(t.premioTexto ?: "Por puntos de ranking", color = Oro, fontSize = 13.sp, fontWeight = FontWeight.Black)
                }
                Text("VANTS ESPORTS", color = Rojo, fontSize = 10.sp, fontWeight = FontWeight.Black, letterSpacing = 0.8.sp)
            }
        }
    }
}

/* ---------- Ficha de torneo ---------- */

@Composable
fun TorneoDetalleScreen(
    t: TorneoVants,
    inscritos: Int?,
    urlWeb: String,
    onVolver: () -> Unit,
) {
    val uri = LocalUriHandler.current
    var pestana by remember { mutableIntStateOf(0) }
    val pestanas = listOf("Info", "Equipos", "Bracket", "Partidas")

    Box(Modifier.fillMaxSize().background(Fondo)) {
        LazyColumn(contentPadding = PaddingValues(bottom = 96.dp)) {
            item {
                Box {
                    BannerJuego(t, alto = 170.dp, esquina = 0.dp)
                    Box(
                        Modifier.padding(12.dp).size(36.dp).clip(CircleShape).background(Color.Black.copy(alpha = 0.6f)).clickable { onVolver() },
                        contentAlignment = Alignment.Center,
                    ) { Icon(Icons.AutoMirrored.Filled.ArrowBack, "Volver", tint = Color.White) }
                }
            }
            item {
                Row(Modifier.padding(16.dp), verticalAlignment = Alignment.CenterVertically) {
                    Iniciales(t.juegoNombre.ifBlank { t.nombre }, 58.dp, borde = Oro)
                    Spacer(Modifier.width(12.dp))
                    Column {
                        Row(horizontalArrangement = Arrangement.spacedBy(6.dp)) {
                            Chip(t.juegoNombre, Verde, punto = true)
                            if (t.inscripcionAbierta) Chip("Inscripción abierta", Verde) else if (t.enCurso) Chip("En curso", Rojo, punto = true)
                        }
                        Spacer(Modifier.height(6.dp))
                        Text(t.nombre.uppercase(), color = Color.White, fontSize = 19.sp, fontWeight = FontWeight.Black, lineHeight = 22.sp)
                        Row(verticalAlignment = Alignment.CenterVertically) {
                            Text("por ", color = Gris, fontSize = 12.sp)
                            Text("VANTS Esports", color = Color.White, fontSize = 12.sp, fontWeight = FontWeight.Bold)
                            Spacer(Modifier.width(4.dp))
                            Icon(Icons.Filled.Verified, null, tint = Color(0xFF3B9BFF), modifier = Modifier.size(14.dp))
                        }
                    }
                }
            }
            item {
                Column(Modifier.padding(horizontal = 16.dp).clip(RoundedCornerShape(12.dp)).border(1.dp, Borde, RoundedCornerShape(12.dp))) {
                    Row {
                        CeldaDato(Icons.Filled.CalendarMonth, "Fecha", VantsCompeticion.fechaCorta(t.inicio) ?: "Por anunciar", Modifier.weight(1f))
                        CeldaDato(Icons.Filled.AccountTree, "Formato", t.formato?.substringBefore("·")?.trim() ?: "Por definir", Modifier.weight(1f))
                    }
                    Box(Modifier.fillMaxWidth().height(1.dp).background(Borde))
                    Row {
                        CeldaDato(Icons.Filled.Public, "Región", t.region ?: "Online", Modifier.weight(1f))
                        CeldaDato(Icons.Filled.Groups, "Series", t.formato?.substringAfter("·", "")?.trim()?.ifBlank { null } ?: "BO1", Modifier.weight(1f))
                    }
                }
            }
            item {
                Column(Modifier.padding(16.dp)) { BarraCupos(inscritos, t.maxEquipos) }
            }
            item {
                Row(
                    Modifier.padding(horizontal = 16.dp).fillMaxWidth().clip(RoundedCornerShape(12.dp))
                        .background(Brush.horizontalGradient(listOf(Oro.copy(alpha = 0.18f), Tarjeta)))
                        .border(1.dp, Oro.copy(alpha = 0.45f), RoundedCornerShape(12.dp)).padding(14.dp),
                    verticalAlignment = Alignment.CenterVertically,
                ) {
                    Icon(Icons.Filled.EmojiEvents, null, tint = Oro, modifier = Modifier.size(26.dp))
                    Spacer(Modifier.width(10.dp))
                    Column {
                        Text(t.premioTexto ?: "Premio por puntos", color = Color.White, fontSize = 17.sp, fontWeight = FontWeight.Black)
                        Text("+ puntos de ranking VANTS para el campeón", color = Gris, fontSize = 11.sp)
                    }
                }
            }
            item {
                Row(Modifier.padding(top = 18.dp).padding(horizontal = 8.dp)) {
                    pestanas.forEachIndexed { i, p ->
                        Column(Modifier.weight(1f).clickable { pestana = i }.padding(vertical = 10.dp), horizontalAlignment = Alignment.CenterHorizontally) {
                            Text(p.uppercase(), color = if (pestana == i) Color.White else Gris, fontSize = 11.sp, fontWeight = FontWeight.Black)
                            Spacer(Modifier.height(6.dp))
                            Box(Modifier.width(36.dp).height(2.dp).background(if (pestana == i) Rojo else Color.Transparent))
                        }
                    }
                }
                Box(Modifier.fillMaxWidth().height(1.dp).background(Borde))
            }
            item {
                Column(Modifier.padding(16.dp), verticalArrangement = Arrangement.spacedBy(10.dp)) {
                    if (pestana == 0) {
                        Text(t.descripcion ?: "Pronto más información de este torneo.", color = Color(0xFFD4D4DC), fontSize = 14.sp, lineHeight = 20.sp)
                    } else {
                        Text("${pestanas[pestana]} en directo en vants.cc", color = Gris, fontSize = 13.sp)
                        Text("ABRIR EN VANTS.CC →", color = Rojo, fontWeight = FontWeight.Black, fontSize = 12.sp, modifier = Modifier.clickable { uri.openUri(urlWeb) })
                    }
                }
            }
        }
        Row(
            modifier = Modifier
                .align(Alignment.BottomCenter)
                .fillMaxWidth()
                .background(Color(0xF20B0B0F))
                .border(BorderStroke(1.dp, Borde))
                .navigationBarsPadding()
                .padding(horizontal = 16.dp, vertical = 12.dp),
            verticalAlignment = Alignment.CenterVertically,
            horizontalArrangement = Arrangement.SpaceBetween,
        ) {
            Column {
                Text("INSCRIPCIÓN", color = Gris, fontSize = 10.sp, fontWeight = FontWeight.Bold)
                Text(if (t.cuota > 0) "${t.cuota} USD" else "Gratis", color = Verde, fontSize = 16.sp, fontWeight = FontWeight.Black)
            }
            Text(
                if (t.inscripcionAbierta) "INSCRIBIRME" else "VER EN VANTS.CC",
                color = Color.White,
                fontWeight = FontWeight.Black,
                fontSize = 14.sp,
                textAlign = TextAlign.Center,
                modifier = Modifier
                    .shadow(12.dp, RoundedCornerShape(10.dp), ambientColor = Rojo, spotColor = Rojo)
                    .clip(RoundedCornerShape(10.dp))
                    .background(Rojo)
                    .clickable { uri.openUri(urlWeb) }
                    .padding(horizontal = 26.dp, vertical = 13.dp),
            )
        }
    }
}

@Composable
private fun CeldaDato(icono: ImageVector, etiqueta: String, valor: String, modifier: Modifier) {
    Row(modifier.padding(12.dp), verticalAlignment = Alignment.CenterVertically) {
        Icon(icono, null, tint = Rojo, modifier = Modifier.size(16.dp))
        Spacer(Modifier.width(8.dp))
        Column {
            Text(etiqueta.uppercase(), color = Gris, fontSize = 9.sp, fontWeight = FontWeight.Bold)
            Text(valor, color = Color.White, fontSize = 12.sp, fontWeight = FontWeight.Bold, maxLines = 1, overflow = TextOverflow.Ellipsis)
        }
    }
}

/* ---------- Ranking ---------- */

@Composable
fun RankingScreen(state: CompeticionState, onReintentar: () -> Unit) {
    val filas = state.ranking
    LazyColumn(Modifier.fillMaxSize().background(Fondo), contentPadding = PaddingValues(bottom = 24.dp)) {
        item { Cabecera("Clasificación oficial", "Ranking", "XP de VANTS: torneos, misiones y comunidad") }
        when {
            state.cargandoRanking -> item { Cargando() }
            state.errorRanking != null -> item { Vacio("No se pudo cargar el ranking", "Revisa tu conexión (${state.errorRanking}).", "Reintentar", onReintentar) }
            filas.isEmpty() -> item { Vacio("El ranking se está calculando", "Juega torneos y completa misiones para sumar XP y aparecer aquí.") }
            else -> {
                item { Podio(filas.take(3)) }
                item {
                    Row(Modifier.fillMaxWidth().padding(horizontal = 18.dp, vertical = 8.dp)) {
                        Text("#", color = Gris, fontSize = 10.sp, fontWeight = FontWeight.Bold, modifier = Modifier.width(30.dp))
                        Text("JUGADOR", color = Gris, fontSize = 10.sp, fontWeight = FontWeight.Bold, modifier = Modifier.weight(1f))
                        Text("XP", color = Gris, fontSize = 10.sp, fontWeight = FontWeight.Bold)
                    }
                }
                items(filas.drop(3), key = { it.pos }) { FilaTabla(it) }
            }
        }
    }
}

@Composable
private fun Podio(top: List<FilaRanking>) {
    val orden = listOfNotNull(top.getOrNull(1), top.getOrNull(0), top.getOrNull(2))
    Row(Modifier.fillMaxWidth().padding(horizontal = 14.dp, vertical = 16.dp), verticalAlignment = Alignment.Bottom, horizontalArrangement = Arrangement.spacedBy(8.dp)) {
        orden.forEach { f ->
            val primero = f.pos == 1
            val color = when (f.pos) { 1 -> Oro; 2 -> Color(0xFFC9C9D1); else -> Color(0xFFD08A52) }
            Column(Modifier.weight(1f), horizontalAlignment = Alignment.CenterHorizontally) {
                Iniciales(f.nick, if (primero) 68.dp else 54.dp, borde = color, fondo = if (primero) Color(0xFF2A2210) else Color(0xFF1C1C24))
                Spacer(Modifier.height(6.dp))
                Text(f.nick.uppercase(), color = Color.White, fontSize = 11.sp, fontWeight = FontWeight.Black, maxLines = 1, overflow = TextOverflow.Ellipsis)
                Text(VantsCompeticion.formatoXp(f.xp), color = color, fontSize = 13.sp, fontWeight = FontWeight.Black)
                Spacer(Modifier.height(6.dp))
                Box(
                    Modifier.fillMaxWidth().height(if (primero) 92.dp else if (f.pos == 2) 66.dp else 48.dp)
                        .clip(RoundedCornerShape(topStart = 8.dp, topEnd = 8.dp))
                        .background(Brush.verticalGradient(listOf(color.copy(alpha = 0.35f), Tarjeta))),
                    contentAlignment = Alignment.Center,
                ) {
                    Box(Modifier.size(26.dp).clip(CircleShape).background(color), contentAlignment = Alignment.Center) {
                        Text(f.pos.toString(), color = Color.Black, fontWeight = FontWeight.Black, fontSize = 13.sp)
                    }
                }
            }
        }
    }
}

@Composable
private fun FilaTabla(f: FilaRanking) {
    Row(
        Modifier.fillMaxWidth().padding(horizontal = 14.dp, vertical = 3.dp).clip(RoundedCornerShape(10.dp)).background(Tarjeta).padding(horizontal = 10.dp, vertical = 10.dp),
        verticalAlignment = Alignment.CenterVertically,
    ) {
        Text(f.pos.toString(), color = Gris, fontSize = 13.sp, fontWeight = FontWeight.Bold, modifier = Modifier.width(26.dp))
        Iniciales(f.nick, 30.dp)
        Spacer(Modifier.width(10.dp))
        Column(Modifier.weight(1f)) {
            Text(f.nick.uppercase(), color = Color.White, fontSize = 12.sp, fontWeight = FontWeight.Black, maxLines = 1, overflow = TextOverflow.Ellipsis)
            if (f.equipo != null || f.fundador) {
                Text(listOfNotNull(f.equipo, if (f.fundador) "Fundador" else null).joinToString(" · "), color = Gris, fontSize = 10.sp, maxLines = 1)
            }
        }
        Text(VantsCompeticion.formatoXp(f.xp), color = Color.White, fontSize = 13.sp, fontWeight = FontWeight.Black)
    }
}

/* ---------- Barra inferior con botón central JUGAR ---------- */

enum class PestanaCompeticion(val etiqueta: String) { INICIO("Inicio"), SOCIAL("Social"), JUGAR("Jugar"), RANKING("Ranking"), MAS("Más") }

@Composable
fun BarraCompeticion(actual: PestanaCompeticion?, onElegir: (PestanaCompeticion) -> Unit) {
    Box(Modifier.fillMaxWidth().background(Color(0xFF0B0B0F)).navigationBarsPadding()) {
        Box(Modifier.fillMaxWidth().height(1.dp).background(Borde))
        Row(Modifier.fillMaxWidth().height(64.dp), verticalAlignment = Alignment.CenterVertically) {
            PestanaCompeticion.entries.forEach { p ->
                val activa = p == actual
                Column(
                    Modifier.weight(1f).clickable { onElegir(p) },
                    horizontalAlignment = Alignment.CenterHorizontally,
                ) {
                    if (p == PestanaCompeticion.JUGAR) {
                        Box(
                            Modifier.offset(y = (-14).dp).size(56.dp)
                                .shadow(16.dp, CircleShape, ambientColor = Rojo, spotColor = Rojo)
                                .clip(CircleShape)
                                .background(Brush.verticalGradient(listOf(Color(0xFFFF4560), Rojo)))
                                .border(3.dp, Color(0xFF0B0B0F), CircleShape),
                            contentAlignment = Alignment.Center,
                        ) { Icon(Icons.Filled.EmojiEvents, "Jugar", tint = Color.White, modifier = Modifier.size(28.dp)) }
                        Text("JUGAR", color = if (activa) Rojo else Gris, fontSize = 10.sp, fontWeight = FontWeight.Black, modifier = Modifier.offset(y = (-10).dp))
                    } else {
                        val icono = when (p) {
                            PestanaCompeticion.INICIO -> Icons.Filled.Home
                            PestanaCompeticion.SOCIAL -> Icons.Filled.Groups
                            PestanaCompeticion.RANKING -> Icons.Filled.Leaderboard
                            else -> Icons.Filled.Menu
                        }
                        Icon(icono, p.etiqueta, tint = if (activa) Rojo else Gris, modifier = Modifier.size(22.dp))
                        Spacer(Modifier.height(3.dp))
                        Text(p.etiqueta.uppercase(), color = if (activa) Color.White else Gris, fontSize = 9.sp, fontWeight = FontWeight.Bold)
                    }
                }
            }
        }
    }
}
