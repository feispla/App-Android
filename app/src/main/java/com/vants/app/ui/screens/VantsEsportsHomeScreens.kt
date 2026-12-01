package com.vants.app.ui.screens

import androidx.compose.foundation.BorderStroke
import androidx.compose.foundation.background
import androidx.compose.foundation.border
import androidx.compose.foundation.clickable
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.PaddingValues
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.Spacer
import androidx.compose.foundation.layout.fillMaxSize
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.height
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.size
import androidx.compose.foundation.layout.width
import androidx.compose.foundation.lazy.LazyColumn
import androidx.compose.foundation.lazy.items
import androidx.compose.foundation.shape.CircleShape
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.automirrored.filled.KeyboardArrowRight
import androidx.compose.material.icons.filled.AddCircleOutline
import androidx.compose.material.icons.filled.ConfirmationNumber
import androidx.compose.material.icons.filled.EmojiEvents
import androidx.compose.material.icons.filled.Group
import androidx.compose.material.icons.filled.Info
import androidx.compose.material.icons.filled.Lock
import androidx.compose.material.icons.filled.Notifications
import androidx.compose.material.icons.filled.PersonAdd
import androidx.compose.material.icons.filled.Public
import androidx.compose.material.icons.filled.Search
import androidx.compose.material.icons.filled.Verified
import androidx.compose.material3.HorizontalDivider
import androidx.compose.material3.Icon
import androidx.compose.material3.IconButton
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.OutlinedTextField
import androidx.compose.material3.OutlinedTextFieldDefaults
import androidx.compose.material3.Surface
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
import androidx.compose.ui.graphics.Brush
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.text.style.TextOverflow
import androidx.compose.ui.unit.dp
import androidx.compose.ui.unit.sp
import androidx.compose.foundation.Image
import androidx.compose.ui.layout.ContentScale
import androidx.compose.ui.res.painterResource
import com.vants.app.R
import com.vants.app.domain.LeaderboardEntryRecord
import com.vants.app.ui.theme.VantsColors

val VantsOrange = Color(0xFFFF5500)
val VantsCardDark = Color(0xFF141417)
val VantsCardBorder = Color(0xFF232329)

@Composable
fun VantsEsportsTopHeader(
    userInitial: String,
    pendingAlerts: Int,
    activeGame: String,
    searchQuery: String,
    onSearchChange: (String) -> Unit,
    onCycleGame: () -> Unit,
    onProfileClick: () -> Unit,
    onAlertsClick: () -> Unit,
) {
    Column(
        modifier = Modifier
            .fillMaxWidth()
            .background(VantsColors.Background)
            .padding(horizontal = 14.dp, vertical = 10.dp),
    ) {
        Row(
            modifier = Modifier.fillMaxWidth(),
            verticalAlignment = Alignment.CenterVertically,
            horizontalArrangement = Arrangement.SpaceBetween,
        ) {
            Row(verticalAlignment = Alignment.CenterVertically, horizontalArrangement = Arrangement.spacedBy(12.dp)) {
                // Logo oficial VANTS con punto verde en línea
                Box(
                    modifier = Modifier
                        .size(36.dp)
                        .clickable { onProfileClick() },
                ) {
                    Box(
                        modifier = Modifier
                            .size(36.dp)
                            .clip(CircleShape)
                            .background(Color(0xFF121216))
                            .border(1.5.dp, VantsColors.CrimsonBright, CircleShape)
                            .padding(6.dp),
                        contentAlignment = Alignment.Center,
                    ) {
                        Image(
                            painter = painterResource(id = R.drawable.vants_logo),
                            contentDescription = "VANTS",
                            contentScale = ContentScale.Fit,
                            modifier = Modifier.fillMaxSize(),
                        )
                    }
                    Box(
                        modifier = Modifier
                            .size(10.dp)
                            .align(Alignment.BottomEnd)
                            .clip(CircleShape)
                            .background(Color(0xFF22C55E))
                            .border(1.5.dp, VantsColors.Background, CircleShape),
                    )
                }

                // Notificaciones con badge rojo
                Box(modifier = Modifier.clickable { onAlertsClick() }) {
                    Icon(Icons.Filled.Notifications, contentDescription = "Notificaciones", tint = Color(0xFFD4D4D8), modifier = Modifier.size(24.dp))
                    if (pendingAlerts > 0) {
                        Box(
                            modifier = Modifier
                                .align(Alignment.TopEnd)
                                .clip(CircleShape)
                                .background(Color(0xFFEF4444))
                                .padding(horizontal = 4.dp),
                        ) {
                            Text("$pendingAlerts", color = Color.White, fontSize = 9.sp, fontWeight = FontWeight.Bold)
                        }
                    }
                }

                Icon(Icons.Filled.Group, contentDescription = "Escuadras", tint = Color(0xFFD4D4D8), modifier = Modifier.size(24.dp))

                Box {
                    Icon(Icons.Filled.PersonAdd, contentDescription = "Amigos", tint = Color(0xFFD4D4D8), modifier = Modifier.size(23.dp))
                    Box(
                        modifier = Modifier
                            .align(Alignment.TopEnd)
                            .clip(CircleShape)
                            .background(Color(0xFF16A34A))
                            .padding(horizontal = 4.dp),
                    ) {
                        Text("2", color = Color.White, fontSize = 9.sp, fontWeight = FontWeight.Bold)
                    }
                }
            }

            // Selector de juego móvil activo (FF / WR / MLBB / CODM)
            Surface(
                onClick = onCycleGame,
                shape = CircleShape,
                color = Color(0xFF1E3A8A),
                border = BorderStroke(1.dp, Color(0xFF3B82F6)),
            ) {
                Text(
                    text = activeGame,
                    color = Color.White,
                    fontWeight = FontWeight.Black,
                    fontSize = 11.sp,
                    modifier = Modifier.padding(horizontal = 11.dp, vertical = 7.dp),
                )
            }
        }

        Spacer(Modifier.height(10.dp))

        OutlinedTextField(
            value = searchQuery,
            onValueChange = onSearchChange,
            singleLine = true,
            placeholder = { Text("Buscar torneos, clubes y jugadores móvil", color = Color(0xFF71717A), fontSize = 14.sp) },
            leadingIcon = { Icon(Icons.Filled.Search, contentDescription = null, tint = Color(0xFFA1A1AA), modifier = Modifier.size(19.dp)) },
            shape = RoundedCornerShape(10.dp),
            colors = OutlinedTextFieldDefaults.colors(
                focusedContainerColor = Color(0xFF16161A),
                unfocusedContainerColor = Color(0xFF16161A),
                focusedBorderColor = VantsOrange,
                unfocusedBorderColor = Color(0xFF222228),
                focusedTextColor = Color.White,
                unfocusedTextColor = Color.White,
            ),
            modifier = Modifier
                .fillMaxWidth()
                .height(48.dp),
        )
    }
}

@Composable
fun VantsInicioScreen(
    operatorName: String,
    activeGame: String,
    leaderboard: List<LeaderboardEntryRecord>,
    onOpenDetails: () -> Unit,
) {
    val demoFriends = remember(leaderboard, operatorName) {
        if (leaderboard.isNotEmpty()) {
            leaderboard.take(6).mapIndexed { idx, e ->
                val sc = e.score.toInt()
                FriendRankRow(
                    rank = "#${idx + 1}",
                    name = e.displayName,
                    level = (sc / 250).coerceIn(1, 10),
                    elo = (800 + sc).coerceAtLeast(850),
                    winPct = "${(48 + (idx * 5) % 30)}%",
                    kd = String.format("%.1f", 0.9 + (idx % 4) * 0.15),
                    kr = String.format("%.1f", 0.65 + (idx % 3) * 0.1),
                    adr = "${74 + (idx * 4) % 25}",
                    rating = String.format("%.2f", 1.15 - idx * 0.08),
                    highlight = idx == 0,
                )
            }
        } else {
            listOf(
                FriendRankRow("#8", "w1wal", 3, 879, "40%", "0.9", "0.7", "77", "1.02", false),
                FriendRankRow("#9", operatorName.ifBlank { "FE1SS" }, 3, 845, "45%", "0.9", "0.7", "72", "0.71", true),
            )
        }
    }

    LazyColumn(
        modifier = Modifier.fillMaxSize(),
        contentPadding = PaddingValues(14.dp),
        verticalArrangement = Arrangement.spacedBy(14.dp),
    ) {
        item {
            Text("Inicio", color = Color.White, fontSize = 26.sp, fontWeight = FontWeight.ExtraBold)
        }

        // Tarjeta de progreso de rango (Sin rango + segmentos naranjas)
        item {
            RankProgressCard(
                title = "Sin rango",
                subtitle = "Juega 4 partidas más en $activeGame para obtener rango",
                completedSegments = 6,
                totalSegments = 10,
            )
        }

        // Tarjeta de partida reciente (Mirage · 5v5)
        item {
            Surface(
                shape = RoundedCornerShape(12.dp),
                color = VantsCardDark,
                border = BorderStroke(1.dp, VantsCardBorder),
                modifier = Modifier.fillMaxWidth(),
            ) {
                Row(modifier = Modifier.fillMaxWidth()) {
                    Box(
                        modifier = Modifier
                            .width(4.dp)
                            .height(106.dp)
                            .background(Color(0xFFEF4444)),
                    )
                    Column(
                        modifier = Modifier
                            .fillMaxWidth()
                            .background(
                                Brush.horizontalGradient(
                                    listOf(Color(0xFF1B1715), Color(0xFF292118), Color(0xFF181412)),
                                ),
                            )
                            .padding(14.dp),
                        verticalArrangement = Arrangement.spacedBy(6.dp),
                    ) {
                        Text("ÚLTIMA PARTIDA MÓVIL · $activeGame", color = Color(0xFFA1A1AA), fontSize = 11.sp, fontWeight = FontWeight.SemiBold)
                        Text("team_VANTS", color = Color.White, fontSize = 16.sp, fontWeight = FontWeight.Bold)
                        Text("Bermuda · Escuadra 4v4", color = Color(0xFFD4D4D8), fontSize = 13.sp)
                        Row(verticalAlignment = Alignment.CenterVertically, horizontalArrangement = Arrangement.spacedBy(8.dp)) {
                            Box(
                                modifier = Modifier
                                    .clip(RoundedCornerShape(4.dp))
                                    .background(Color(0xFFDC2626))
                                    .padding(horizontal = 6.dp, vertical = 2.dp),
                            ) {
                                Text("L", color = Color.White, fontWeight = FontWeight.Black, fontSize = 11.sp)
                            }
                            Text("8 : 13", color = Color.White, fontWeight = FontWeight.Bold, fontSize = 15.sp)
                        }
                    }
                }
            }
        }

        // Encabezado tabla de clasificación de amigos
        item {
            Row(
                modifier = Modifier.fillMaxWidth(),
                horizontalArrangement = Arrangement.SpaceBetween,
                verticalAlignment = Alignment.CenterVertically,
            ) {
                Column {
                    Text("Tabla de clasificación de amigos", color = Color.White, fontWeight = FontWeight.Bold, fontSize = 16.sp)
                    Text("Últimas 30 partidas · 5v5", color = Color(0xFF71717A), fontSize = 12.sp)
                }
                Text(
                    "DETALLES",
                    color = VantsOrange,
                    fontWeight = FontWeight.Bold,
                    fontSize = 12.sp,
                    modifier = Modifier.clickable { onOpenDetails() },
                )
            }
        }

        items(demoFriends) { f ->
            Surface(
                shape = RoundedCornerShape(12.dp),
                color = if (f.highlight) Color(0xFF24140B) else VantsCardDark,
                border = BorderStroke(1.dp, if (f.highlight) Color(0xFF5C2D14) else VantsCardBorder),
                modifier = Modifier.fillMaxWidth(),
            ) {
                Row(
                    modifier = Modifier
                        .fillMaxWidth()
                        .padding(12.dp),
                    verticalAlignment = Alignment.CenterVertically,
                    horizontalArrangement = Arrangement.spacedBy(12.dp),
                ) {
                    // Columna avatar + nivel/ELO
                    Surface(
                        shape = RoundedCornerShape(10.dp),
                        color = Color(0xFF0E0E11),
                        border = BorderStroke(1.dp, Color(0xFF232329)),
                    ) {
                        Column(
                            modifier = Modifier.padding(horizontal = 12.dp, vertical = 10.dp),
                            horizontalAlignment = Alignment.CenterHorizontally,
                            verticalArrangement = Arrangement.spacedBy(6.dp),
                        ) {
                            Box(
                                modifier = Modifier
                                    .size(40.dp)
                                    .clip(CircleShape)
                                    .background(Color(0xFF27272A)),
                                contentAlignment = Alignment.Center,
                            ) {
                                Text(f.name.take(1).uppercase(), color = Color.White, fontWeight = FontWeight.Black)
                            }
                            Row(verticalAlignment = Alignment.CenterVertically, horizontalArrangement = Arrangement.spacedBy(5.dp)) {
                                Box(
                                    modifier = Modifier
                                        .size(20.dp)
                                        .clip(CircleShape)
                                        .border(1.5.dp, Color(0xFF22C55E), CircleShape),
                                    contentAlignment = Alignment.Center,
                                ) {
                                    Text("${f.level}", color = Color.White, fontSize = 10.sp, fontWeight = FontWeight.Bold)
                                }
                                Text("${f.elo}", color = Color.White, fontSize = 12.sp, fontWeight = FontWeight.Bold)
                            }
                        }
                    }

                    // Columna stats
                    Column(modifier = Modifier.weight(1f), verticalArrangement = Arrangement.spacedBy(6.dp)) {
                        Row(
                            modifier = Modifier.fillMaxWidth(),
                            horizontalArrangement = Arrangement.SpaceBetween,
                            verticalAlignment = Alignment.CenterVertically,
                        ) {
                            Column {
                                Text(f.rank, color = Color.White, fontWeight = FontWeight.ExtraBold, fontSize = 15.sp)
                                Row(verticalAlignment = Alignment.CenterVertically, horizontalArrangement = Arrangement.spacedBy(4.dp)) {
                                    Text(f.name, color = Color.White, fontWeight = FontWeight.SemiBold, fontSize = 14.sp, maxLines = 1, overflow = TextOverflow.Ellipsis)
                                    Icon(Icons.Filled.Verified, contentDescription = null, tint = Color.White, modifier = Modifier.size(14.dp))
                                }
                            }
                            Box(
                                modifier = Modifier
                                    .clip(RoundedCornerShape(6.dp))
                                    .background(if (f.highlight) Color(0xFF7F1D1D) else Color(0xFF27272A))
                                    .padding(horizontal = 8.dp, vertical = 4.dp),
                            ) {
                                Text(f.rating, color = if (f.highlight) Color(0xFFFCA5A5) else Color.White, fontWeight = FontWeight.Bold, fontSize = 13.sp)
                            }
                        }
                        Row(modifier = Modifier.fillMaxWidth(), horizontalArrangement = Arrangement.SpaceBetween) {
                            StatMini("WIN", f.winPct)
                            StatMini("K/D", f.kd)
                            StatMini("K/R", f.kr)
                            StatMini("ADR", f.adr)
                        }
                    }
                }
            }
        }
    }
}

private data class FriendRankRow(
    val rank: String,
    val name: String,
    val level: Int,
    val elo: Int,
    val winPct: String,
    val kd: String,
    val kr: String,
    val adr: String,
    val rating: String,
    val highlight: Boolean,
)

@Composable
private fun StatMini(label: String, value: String) {
    Column {
        Text(label, color = Color(0xFF71717A), fontSize = 10.sp, fontWeight = FontWeight.SemiBold)
        Text(value, color = Color.White, fontSize = 13.sp, fontWeight = FontWeight.Bold)
    }
}

@Composable
private fun RankProgressCard(
    title: String,
    subtitle: String,
    completedSegments: Int,
    totalSegments: Int,
) {
    Surface(
        shape = RoundedCornerShape(12.dp),
        color = VantsCardDark,
        border = BorderStroke(1.dp, VantsCardBorder),
        modifier = Modifier.fillMaxWidth(),
    ) {
        Row(
            modifier = Modifier
                .fillMaxWidth()
                .padding(14.dp),
            verticalAlignment = Alignment.CenterVertically,
            horizontalArrangement = Arrangement.spacedBy(14.dp),
        ) {
            Box(
                modifier = Modifier
                    .size(54.dp)
                    .clip(CircleShape)
                    .border(4.dp, Color(0xFF3F3F46), CircleShape),
                contentAlignment = Alignment.Center,
            ) {
                Text("?", color = Color.White, fontSize = 22.sp, fontWeight = FontWeight.ExtraBold)
            }
            Column(modifier = Modifier.weight(1f), verticalArrangement = Arrangement.spacedBy(6.dp)) {
                Text(title, color = Color.White, fontSize = 18.sp, fontWeight = FontWeight.ExtraBold)
                Row(horizontalArrangement = Arrangement.spacedBy(4.dp), verticalAlignment = Alignment.CenterVertically) {
                    repeat(totalSegments) { idx ->
                        val active = idx < completedSegments
                        Box(
                            modifier = Modifier
                                .size(width = 14.dp, height = 8.dp)
                                .clip(RoundedCornerShape(2.dp))
                                .background(if (active) VantsOrange else Color(0xFF27272A)),
                        )
                    }
                }
                Text(subtitle, color = Color(0xFFA1A1AA), fontSize = 12.sp)
            }
        }
    }
}

@Composable
fun VantsJugarScreen(
    activeGame: String,
    tournamentContent: @Composable () -> Unit,
) {
    var selectedSubTab by remember { mutableIntStateOf(0) }
    val subTabs = listOf("EMPAREJAMIENTO", "LIGA", "TORNEOS")

    Column(modifier = Modifier.fillMaxSize()) {
        Text(
            "Jugar",
            color = Color.White,
            fontSize = 26.sp,
            fontWeight = FontWeight.ExtraBold,
            modifier = Modifier.padding(horizontal = 14.dp, vertical = 6.dp),
        )

        Row(
            modifier = Modifier
                .fillMaxWidth()
                .padding(horizontal = 14.dp),
            horizontalArrangement = Arrangement.spacedBy(20.dp),
        ) {
            subTabs.forEachIndexed { idx, label ->
                Column(
                    modifier = Modifier
                        .clickable { selectedSubTab = idx }
                        .padding(vertical = 8.dp),
                    horizontalAlignment = Alignment.CenterHorizontally,
                ) {
                    Text(
                        label,
                        color = if (selectedSubTab == idx) Color.White else Color(0xFF71717A),
                        fontWeight = FontWeight.Bold,
                        fontSize = 13.sp,
                    )
                    Spacer(Modifier.height(6.dp))
                    Box(
                        modifier = Modifier
                            .width(42.dp)
                            .height(2.dp)
                            .background(if (selectedSubTab == idx) VantsOrange else Color.Transparent),
                    )
                }
            }
        }
        HorizontalDivider(color = VantsCardBorder)

        if (selectedSubTab == 2) {
            tournamentContent()
            return
        }

        LazyColumn(
            modifier = Modifier.fillMaxSize(),
            contentPadding = PaddingValues(14.dp),
            verticalArrangement = Arrangement.spacedBy(14.dp),
        ) {
            item {
                Row(
                    modifier = Modifier.fillMaxWidth(),
                    horizontalArrangement = Arrangement.SpaceBetween,
                    verticalAlignment = Alignment.CenterVertically,
                ) {
                    Surface(shape = RoundedCornerShape(999.dp), color = Color(0xFF27272A)) {
                        Text(
                            "Temporada VANTS S4 · $activeGame",
                            color = Color.White,
                            fontSize = 12.sp,
                            fontWeight = FontWeight.SemiBold,
                            modifier = Modifier.padding(horizontal = 12.dp, vertical = 6.dp),
                        )
                    }
                    Icon(Icons.Filled.Info, contentDescription = null, tint = Color(0xFFA1A1AA), modifier = Modifier.size(20.dp))
                }
            }

            item {
                RankProgressCard(
                    title = "Sin rango",
                    subtitle = "Quedan 4 partidas para obtener tu Skill Level",
                    completedSegments = 6,
                    totalSegments = 10,
                )
            }

            // Misión mensual
            item {
                Surface(
                    shape = RoundedCornerShape(12.dp),
                    color = VantsCardDark,
                    border = BorderStroke(1.dp, VantsCardBorder),
                    modifier = Modifier.fillMaxWidth(),
                ) {
                    Row(
                        modifier = Modifier
                            .fillMaxWidth()
                            .padding(14.dp),
                        horizontalArrangement = Arrangement.SpaceBetween,
                        verticalAlignment = Alignment.CenterVertically,
                    ) {
                        Column(modifier = Modifier.weight(1f), verticalArrangement = Arrangement.spacedBy(6.dp)) {
                            Text("S4 MONTHLY MISSION: VANTS SALUTE", color = Color(0xFF71717A), fontSize = 11.sp, fontWeight = FontWeight.SemiBold)
                            Row(modifier = Modifier.fillMaxWidth(), horizontalArrangement = Arrangement.SpaceBetween) {
                                Text("Obtén 1 victoria", color = Color.White, fontWeight = FontWeight.Bold, fontSize = 15.sp)
                                Text("0/1", color = Color.White, fontWeight = FontWeight.Bold, fontSize = 14.sp)
                            }
                            Box(
                                modifier = Modifier
                                    .fillMaxWidth()
                                    .height(5.dp)
                                    .clip(RoundedCornerShape(999.dp))
                                    .background(Color(0xFF2A1810)),
                            )
                            Text("Finaliza en 1D 20H 46M", color = Color(0xFF71717A), fontSize = 11.sp)
                        }
                        Spacer(Modifier.width(12.dp))
                        Surface(
                            shape = RoundedCornerShape(10.dp),
                            color = Color(0xFF0E0E11),
                            border = BorderStroke(1.dp, VantsCardBorder),
                        ) {
                            Column(
                                modifier = Modifier.padding(horizontal = 14.dp, vertical = 10.dp),
                                horizontalAlignment = Alignment.CenterHorizontally,
                            ) {
                                Icon(Icons.Filled.Lock, contentDescription = null, tint = Color(0xFF84CC16), modifier = Modifier.size(14.dp))
                                Text("V", color = VantsOrange, fontWeight = FontWeight.Black, fontSize = 18.sp)
                                Text("30", color = Color.White, fontWeight = FontWeight.Bold, fontSize = 12.sp)
                            }
                        }
                    }
                }
            }

            // Cola en vivo desde el móvil
            item {
                Surface(
                    shape = RoundedCornerShape(12.dp),
                    color = VantsCardDark,
                    border = BorderStroke(1.dp, VantsCardBorder),
                    modifier = Modifier.fillMaxWidth(),
                ) {
                    Column(modifier = Modifier.fillMaxWidth()) {
                        Text(
                            "Únete a salas competitivas desde tu Android.\nSigue tu cola y acepta partidas móvil aquí.",
                            color = Color(0xFFA1A1AA),
                            fontSize = 13.sp,
                            modifier = Modifier
                                .fillMaxWidth()
                                .padding(16.dp),
                        )
                        HorizontalDivider(color = VantsCardBorder)
                        Row(modifier = Modifier.fillMaxWidth().padding(12.dp), horizontalArrangement = Arrangement.SpaceEvenly) {
                            Text("Partidos en directo: 283", color = Color.White, fontSize = 12.sp, fontWeight = FontWeight.SemiBold)
                            Text("Jugadores en la cola: 233", color = Color.White, fontSize = 12.sp, fontWeight = FontWeight.SemiBold)
                        }
                    }
                }
            }

            // Ladders
            item {
                Row(modifier = Modifier.fillMaxWidth(), horizontalArrangement = Arrangement.SpaceBetween, verticalAlignment = Alignment.CenterVertically) {
                    Text("Ladders", color = Color.White, fontSize = 20.sp, fontWeight = FontWeight.ExtraBold)
                    Text("VER TODO", color = Color.White, fontSize = 12.sp, fontWeight = FontWeight.Bold)
                }
                Spacer(Modifier.height(8.dp))
                Surface(
                    shape = RoundedCornerShape(12.dp),
                    color = VantsCardDark,
                    border = BorderStroke(1.dp, VantsCardBorder),
                    modifier = Modifier.fillMaxWidth(),
                ) {
                    Row(
                        modifier = Modifier
                            .fillMaxWidth()
                            .padding(14.dp),
                        verticalAlignment = Alignment.CenterVertically,
                        horizontalArrangement = Arrangement.SpaceBetween,
                    ) {
                        Row(verticalAlignment = Alignment.CenterVertically, horizontalArrangement = Arrangement.spacedBy(8.dp)) {
                            Box(modifier = Modifier.size(8.dp).clip(CircleShape).background(Color(0xFF84CC16)))
                            Text("En curso · VANTS $activeGame Ladder", color = Color.White, fontWeight = FontWeight.SemiBold, fontSize = 14.sp)
                        }
                        Icon(Icons.Filled.EmojiEvents, contentDescription = null, tint = VantsOrange)
                    }
                }
            }
        }
    }
}

@Composable
fun VantsMonitorearScreen(
    aiCommandContent: @Composable () -> Unit,
    approvalsContent: @Composable () -> Unit,
    scoutingContent: @Composable () -> Unit,
) {
    var selectedSubTab by remember { mutableIntStateOf(0) }
    val subTabs = listOf("ESTADÍSTICAS", "HISTORIAL", "VANTS AI", "HITL")

    Column(modifier = Modifier.fillMaxSize()) {
        Text(
            "Monitorear",
            color = Color.White,
            fontSize = 26.sp,
            fontWeight = FontWeight.ExtraBold,
            modifier = Modifier.padding(horizontal = 14.dp, vertical = 6.dp),
        )
        Row(
            modifier = Modifier
                .fillMaxWidth()
                .padding(horizontal = 14.dp),
            horizontalArrangement = Arrangement.spacedBy(14.dp),
            verticalAlignment = Alignment.CenterVertically,
        ) {
            subTabs.forEachIndexed { idx, label ->
                Row(
                    modifier = Modifier
                        .clickable { selectedSubTab = idx }
                        .padding(vertical = 8.dp),
                    verticalAlignment = Alignment.CenterVertically,
                    horizontalArrangement = Arrangement.spacedBy(5.dp),
                ) {
                    Text(
                        label,
                        color = if (selectedSubTab == idx) Color.White else Color(0xFF71717A),
                        fontWeight = FontWeight.Bold,
                        fontSize = 12.sp,
                    )
                    if (idx == 0) {
                        Box(
                            modifier = Modifier
                                .clip(RoundedCornerShape(999.dp))
                                .background(VantsOrange)
                                .padding(horizontal = 6.dp, vertical = 2.dp),
                        ) {
                            Text("BETA", color = Color.Black, fontWeight = FontWeight.Black, fontSize = 9.sp)
                        }
                    }
                }
            }
        }
        HorizontalDivider(color = VantsCardBorder)

        when (selectedSubTab) {
            0 -> scoutingContent()
            1 -> LazyColumn(
                modifier = Modifier.fillMaxSize(),
                contentPadding = PaddingValues(14.dp),
                verticalArrangement = Arrangement.spacedBy(10.dp),
            ) {
                item {
                    Surface(shape = RoundedCornerShape(12.dp), color = VantsCardDark, border = BorderStroke(1.dp, VantsCardBorder), modifier = Modifier.fillMaxWidth()) {
                        Column(modifier = Modifier.padding(14.dp), verticalArrangement = Arrangement.spacedBy(4.dp)) {
                            Text("Bermuda · 4v4 · 4 : 2", color = Color.White, fontWeight = FontWeight.Bold)
                            Text("K/D 1.4 · Daño 2.4k · Circuito Móvil VANTS", color = Color(0xFFA1A1AA), fontSize = 12.sp)
                        }
                    }
                }
            }
            2 -> aiCommandContent()
            else -> approvalsContent()
        }
    }
}

@Composable
fun VantsClubesScreen(
    onOpenLeaderboard: () -> Unit,
    onOpenTournaments: () -> Unit,
) {
    var activeClub by remember { mutableStateOf("VANTSGG") }
    val clubs = listOf("VANTSGG", "VANTS PRO", "LATAM")

    LazyColumn(
        modifier = Modifier.fillMaxSize(),
        contentPadding = PaddingValues(bottom = 20.dp),
    ) {
        item {
            Row(
                modifier = Modifier
                    .fillMaxWidth()
                    .padding(horizontal = 14.dp, vertical = 10.dp),
                horizontalArrangement = Arrangement.SpaceBetween,
                verticalAlignment = Alignment.CenterVertically,
            ) {
                Text("Clubes", color = Color.White, fontSize = 26.sp, fontWeight = FontWeight.ExtraBold)
                Row(horizontalArrangement = Arrangement.spacedBy(14.dp)) {
                    Icon(Icons.Filled.Public, contentDescription = null, tint = Color(0xFFD4D4D8))
                    Icon(Icons.Filled.AddCircleOutline, contentDescription = null, tint = Color(0xFFD4D4D8))
                    Icon(Icons.Filled.ConfirmationNumber, contentDescription = null, tint = Color(0xFFD4D4D8))
                }
            }
        }

        // Selector de avatares de clubes
        item {
            Row(
                modifier = Modifier
                    .fillMaxWidth()
                    .padding(horizontal = 14.dp, vertical = 8.dp),
                horizontalArrangement = Arrangement.spacedBy(14.dp),
            ) {
                clubs.forEach { club ->
                    val selected = club == activeClub
                    Column(
                        horizontalAlignment = Alignment.CenterHorizontally,
                        modifier = Modifier.clickable { activeClub = club },
                    ) {
                        Box(
                            modifier = Modifier
                                .size(44.dp)
                                .clip(CircleShape)
                                .background(if (selected) Color(0xFF1F0B10) else Color(0xFF18181B))
                                .border(1.5.dp, if (selected) VantsColors.CrimsonBright else VantsCardBorder, CircleShape),
                            contentAlignment = Alignment.Center,
                        ) {
                            Text(club.take(1), color = Color.White, fontWeight = FontWeight.Black)
                        }
                        Spacer(Modifier.height(6.dp))
                        Box(
                            modifier = Modifier
                                .width(24.dp)
                                .height(2.dp)
                                .background(if (selected) VantsOrange else Color.Transparent),
                        )
                    }
                }
            }
            HorizontalDivider(color = VantsCardBorder)
        }

        // Hero Banner del Club
        item {
            Box(
                modifier = Modifier
                    .fillMaxWidth()
                    .height(148.dp)
                    .background(
                        Brush.verticalGradient(
                            listOf(Color(0xFF27272A), Color(0xFF141417), Color(0xFF09090B)),
                        ),
                    )
                    .padding(16.dp),
                contentAlignment = Alignment.BottomStart,
            ) {
                Row(verticalAlignment = Alignment.CenterVertically, horizontalArrangement = Arrangement.spacedBy(14.dp)) {
                    Box(
                        modifier = Modifier
                            .size(56.dp)
                            .clip(CircleShape)
                            .background(Color(0xFF09090B))
                            .border(2.dp, VantsColors.CrimsonBright, CircleShape),
                        contentAlignment = Alignment.Center,
                    ) {
                        Text("V", color = Color.White, fontWeight = FontWeight.Black, fontSize = 24.sp)
                    }
                    Column {
                        Text(activeClub, color = Color.White, fontSize = 20.sp, fontWeight = FontWeight.ExtraBold)
                        Text("Organizado por VANTS", color = Color(0xFFD4D4D8), fontSize = 13.sp)
                        Text("4 Miembros", color = Color(0xFFA1A1AA), fontSize = 12.sp)
                    }
                }
            }
        }

        val menuRows = listOf(
            "Equipos" to onOpenTournaments,
            "Tablas de clasificación" to onOpenLeaderboard,
            "Miembros" to {},
            "Reglas" to {},
            "Chat" to {},
        )
        items(menuRows) { (label, onClick) ->
            Row(
                modifier = Modifier
                    .fillMaxWidth()
                    .clickable { onClick() }
                    .padding(horizontal = 16.dp, vertical = 18.dp),
                horizontalArrangement = Arrangement.SpaceBetween,
                verticalAlignment = Alignment.CenterVertically,
            ) {
                Text(label, color = Color(0xFFE4E4E7), fontSize = 16.sp, fontWeight = FontWeight.Medium)
                Icon(Icons.AutoMirrored.Filled.KeyboardArrowRight, contentDescription = null, tint = Color(0xFFA1A1AA))
            }
            HorizontalDivider(color = Color(0xFF18181B))
        }
    }
}
