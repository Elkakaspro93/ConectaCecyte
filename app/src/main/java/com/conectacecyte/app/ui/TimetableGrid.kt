package com.conectacecyte.app.ui

import androidx.compose.foundation.background
import androidx.compose.foundation.border
import androidx.compose.foundation.clickable
import androidx.compose.foundation.horizontalScroll
import androidx.compose.foundation.layout.BoxScope
import androidx.compose.foundation.layout.BoxWithConstraints
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.size
import androidx.compose.foundation.rememberScrollState
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.material3.Icon
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.Text
import androidx.compose.runtime.Composable
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.draw.clip
import androidx.compose.ui.draw.drawBehind
import androidx.compose.ui.geometry.Offset
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.text.style.TextAlign
import androidx.compose.ui.text.style.TextOverflow
import androidx.compose.ui.unit.Dp
import androidx.compose.ui.unit.dp
import androidx.compose.ui.unit.sp
import com.conectacecyte.app.data.Cell
import com.conectacecyte.app.data.Timetable
import com.conectacecyte.app.data.toHHmm

/**
 * Tabla del horario con el mismo formato que el horario escolar: columna "Hora" fija a la izquierda,
 * días con desplazamiento horizontal, y fila de RECESO combinada.
 *
 * - Solo lectura: sin callbacks (resalta el día y la clase actuales).
 * - Editable: [onCellClick] edita materia/maestro y [onHourClick] edita la hora o el receso.
 */
@Composable
fun TimetableGrid(
    timetable: Timetable,
    modifier: Modifier = Modifier,
    highlightDay: Int? = null,
    highlightSlotIndex: Int? = null,
    onCellClick: ((slot: Int, dayIndex: Int) -> Unit)? = null,
    onHourClick: ((slot: Int) -> Unit)? = null
) {
    val scheme = MaterialTheme.colorScheme
    val scroll = rememberScrollState()
    val days = timetable.days.coerceIn(1, 6)
    val line = scheme.outlineVariant
    val hourW = 62.dp
    val rowH = 66.dp
    val breakH = 40.dp
    val headH = 42.dp
    val shape = RoundedCornerShape(16.dp)
    val editable = onCellClick != null

    BoxWithConstraints(
        modifier = modifier
            .fillMaxWidth()
            .clip(shape)
            .border(1.dp, line, shape)
    ) {
        val cellW = maxOf(108.dp, (maxWidth - hourW) / days)

        Column {
            // Cabecera
            Row {
                GridCell(hourW, headH, scheme.primaryContainer, line) {
                    Text(
                        "Hora",
                        style = MaterialTheme.typography.labelMedium,
                        color = scheme.onPrimaryContainer
                    )
                }
                Row(Modifier.horizontalScroll(scroll)) {
                    for (d in 1..days) {
                        val hl = d == highlightDay
                        GridCell(cellW, headH, if (hl) scheme.primary else scheme.primaryContainer, line) {
                            Text(
                                DayShort[d - 1],
                                style = MaterialTheme.typography.labelLarge,
                                color = if (hl) scheme.onPrimary else scheme.onPrimaryContainer
                            )
                        }
                    }
                }
            }

            // Cuerpo
            Row {
                // Columna de horas (fija)
                Column {
                    timetable.slots.forEachIndexed { i, slot ->
                        GridCell(
                            width = hourW,
                            height = if (slot.isBreak) breakH else rowH,
                            bg = scheme.surfaceContainerLow,
                            line = line,
                            onClick = onHourClick?.let { cb -> { cb(i) } }
                        ) {
                            Column(horizontalAlignment = Alignment.CenterHorizontally) {
                                Text(
                                    slot.startMin.toHHmm(),
                                    style = MaterialTheme.typography.labelLarge,
                                    color = scheme.onSurface
                                )
                                if (onHourClick != null) {
                                    Text(
                                        slot.endMin.toHHmm(),
                                        fontSize = 10.sp,
                                        color = scheme.onSurfaceVariant
                                    )
                                }
                            }
                        }
                    }
                }
                // Días (con scroll horizontal sincronizado con la cabecera)
                Column(Modifier.horizontalScroll(scroll)) {
                    timetable.slots.forEachIndexed { i, slot ->
                        if (slot.isBreak) {
                            GridCell(
                                width = cellW * days,
                                height = breakH,
                                bg = scheme.surfaceContainerHigh,
                                line = line,
                                onClick = onHourClick?.let { cb -> { cb(i) } }
                            ) {
                                Text(
                                    "R E C E S O",
                                    style = MaterialTheme.typography.labelMedium,
                                    color = scheme.onSurfaceVariant
                                )
                            }
                        } else {
                            Row {
                                for (d in 1..days) {
                                    val cell = slot.cells.getOrNull(d - 1) ?: Cell()
                                    val current = i == highlightSlotIndex && d == highlightDay
                                    GridCell(
                                        width = cellW,
                                        height = rowH,
                                        bg = when {
                                            current -> scheme.primaryContainer
                                            d == highlightDay -> scheme.primaryContainer.copy(alpha = 0.25f)
                                            else -> scheme.surface
                                        },
                                        line = line,
                                        onClick = onCellClick?.let { cb -> { cb(i, d - 1) } }
                                    ) {
                                        CellContent(cell, current, editable)
                                    }
                                }
                            }
                        }
                    }
                }
            }
        }
    }
}

@Composable
private fun CellContent(cell: Cell, current: Boolean, editable: Boolean) {
    val scheme = MaterialTheme.colorScheme
    if (cell.isEmpty) {
        if (editable) {
            Icon(
                AppIcons.Add,
                contentDescription = "Agregar materia",
                tint = scheme.outlineVariant,
                modifier = Modifier.size(20.dp)
            )
        }
        return
    }
    Column(horizontalAlignment = Alignment.CenterHorizontally) {
        Text(
            cell.subject,
            fontSize = 12.sp,
            fontWeight = FontWeight.SemiBold,
            textAlign = TextAlign.Center,
            maxLines = 2,
            overflow = TextOverflow.Ellipsis,
            color = if (current) scheme.onPrimaryContainer else scheme.onSurface
        )
        if (cell.teacher.isNotBlank()) {
            Text(
                cell.teacher,
                fontSize = 10.5.sp,
                textAlign = TextAlign.Center,
                maxLines = 1,
                overflow = TextOverflow.Ellipsis,
                color = if (current) scheme.onPrimaryContainer else scheme.onSurfaceVariant
            )
        }
    }
}

@Composable
private fun GridCell(
    width: Dp,
    height: Dp,
    bg: Color,
    line: Color,
    onClick: (() -> Unit)? = null,
    content: @Composable BoxScope.() -> Unit
) {
    Box(
        modifier = Modifier
            .size(width, height)
            .background(bg)
            .drawBehind {
                val s = 1.dp.toPx()
                drawLine(line, Offset(size.width - s / 2, 0f), Offset(size.width - s / 2, size.height), s)
                drawLine(line, Offset(0f, size.height - s / 2), Offset(size.width, size.height - s / 2), s)
            }
            .then(if (onClick != null) Modifier.clickable(onClick = onClick) else Modifier)
            .padding(horizontal = 4.dp),
        contentAlignment = Alignment.Center,
        content = content
    )
}
