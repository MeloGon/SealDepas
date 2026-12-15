/**
 * ARCHIVO: PeriodsScreen.kt (Capa: ui/periods/)
 *
 * ¿Para qué sirve?
 * Dibuja la pantalla de Periodos / Historial mensual y el formulario `ModalBottomSheet`
 * para registrar o editar los datos del recibo de luz (mes/año, kWh, monto total y fecha).
 *
 * Detalles de Compose destacados aquí:
 * - `rememberBottomSheetState` sin `PartiallyExpanded`: abre completo para que el teclado
 *   nunca tape los campos.
 * - `DatePickerDialog` de Material 3: usa `ZoneOffset.UTC` al convertir milisegundos <-> `LocalDate`
 *   para evitar el clásico error de desfase de 1 día por zona horaria.
 * - `AnimatedContent` y `AnimatedVisibility` para transiciones suaves en el selector de mes
 *   y el cálculo en vivo de la tarifa por kWh.
 *
 * Equivalencia en Flutter:
 * Un `Scaffold` con `ListView.builder`, `showModalBottomSheet` y `showDatePicker`.
 */
package com.kev.sealdepas.ui.periods

import androidx.compose.animation.AnimatedContent
import androidx.compose.animation.AnimatedVisibility
import androidx.compose.animation.animateContentSize
import androidx.compose.animation.core.FastOutSlowInEasing
import androidx.compose.animation.core.RepeatMode
import androidx.compose.animation.core.Spring
import androidx.compose.animation.core.animateFloat
import androidx.compose.animation.core.infiniteRepeatable
import androidx.compose.animation.core.rememberInfiniteTransition
import androidx.compose.animation.core.spring
import androidx.compose.animation.core.tween
import androidx.compose.animation.fadeIn
import androidx.compose.animation.fadeOut
import androidx.compose.animation.scaleIn
import androidx.compose.animation.togetherWith
import androidx.compose.foundation.BorderStroke
import androidx.compose.foundation.background
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.PaddingValues
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.Spacer
import androidx.compose.foundation.layout.WindowInsets
import androidx.compose.foundation.layout.fillMaxSize
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.height
import androidx.compose.foundation.layout.imePadding
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.size
import androidx.compose.foundation.layout.width
import androidx.compose.foundation.lazy.LazyColumn
import androidx.compose.foundation.lazy.items
import androidx.compose.foundation.lazy.rememberLazyListState
import androidx.compose.foundation.rememberScrollState
import androidx.compose.foundation.shape.CircleShape
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.foundation.text.KeyboardOptions
import androidx.compose.foundation.verticalScroll
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.automirrored.rounded.ReceiptLong
import androidx.compose.material.icons.rounded.Add
import androidx.compose.material.icons.rounded.Bolt
import androidx.compose.material.icons.rounded.CalendarMonth
import androidx.compose.material.icons.rounded.CheckCircle
import androidx.compose.material.icons.rounded.ChevronLeft
import androidx.compose.material.icons.rounded.ChevronRight
import androidx.compose.material.icons.rounded.DeleteOutline
import androidx.compose.material.icons.rounded.Edit
import androidx.compose.material.icons.rounded.EditNote
import androidx.compose.material.icons.rounded.Info
import androidx.compose.material.icons.rounded.Payments
import androidx.compose.material3.AlertDialog
import androidx.compose.material3.Button
import androidx.compose.material3.CircularProgressIndicator
import androidx.compose.material3.DatePicker
import androidx.compose.material3.DatePickerDialog
import androidx.compose.material3.ExperimentalMaterial3Api
import androidx.compose.material3.ExtendedFloatingActionButton
import androidx.compose.material3.HorizontalDivider
import androidx.compose.material3.Icon
import androidx.compose.material3.IconButton
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.ModalBottomSheet
import androidx.compose.material3.OutlinedCard
import androidx.compose.material3.OutlinedTextField
import androidx.compose.material3.Scaffold
import androidx.compose.material3.SheetValue
import androidx.compose.material3.Surface
import androidx.compose.material3.Text
import androidx.compose.material3.TextButton
import androidx.compose.material3.rememberBottomSheetState
import androidx.compose.material3.rememberDatePickerState
import androidx.compose.runtime.Composable
import androidx.compose.runtime.LaunchedEffect
import androidx.compose.runtime.derivedStateOf
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.remember
import androidx.compose.runtime.setValue
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.draw.clip
import androidx.compose.ui.draw.scale
import androidx.compose.ui.graphics.Brush
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.text.input.KeyboardType
import androidx.compose.ui.text.style.TextAlign
import androidx.compose.ui.tooling.preview.Preview
import androidx.compose.ui.unit.dp
import androidx.hilt.lifecycle.viewmodel.compose.hiltViewModel
import androidx.lifecycle.compose.collectAsStateWithLifecycle
import com.kev.sealdepas.domain.BillingPeriod
import com.kev.sealdepas.domain.PeriodStatus
import com.kev.sealdepas.ui.common.formatKwhDisplay
import com.kev.sealdepas.ui.common.formatPeriodTitle
import com.kev.sealdepas.ui.common.formatShortDate
import com.kev.sealdepas.ui.common.formatSolesDisplay
import com.kev.sealdepas.ui.common.formatUnitRatePerKwh
import com.kev.sealdepas.ui.theme.SealDepasTheme
import java.math.BigDecimal
import java.time.Instant
import java.time.LocalDate
import java.time.ZoneOffset

@Composable
fun PeriodsScreen(
    onOpenPeriod: (BillingPeriod) -> Unit,
    onShowMessage: (String) -> Unit,
    viewModel: PeriodsViewModel = hiltViewModel(),
) {
    val uiState by viewModel.uiState.collectAsStateWithLifecycle()

    LaunchedEffect(uiState.snackbarMessage) {
        val message = uiState.snackbarMessage ?: return@LaunchedEffect
        onShowMessage(message)
        viewModel.onSnackbarShown()
    }

    PeriodsContent(
        uiState = uiState,
        onOpenPeriod = onOpenPeriod,
        onOpenCreateSheet = viewModel::onOpenCreateSheet,
        onOpenEditSheet = viewModel::onOpenEditSheet,
        onDismissSheet = viewModel::onDismissSheet,
        onPreviousMonth = viewModel::onPreviousMonth,
        onNextMonth = viewModel::onNextMonth,
        onBillKwhChanged = viewModel::onBillKwhChanged,
        onBillTotalChanged = viewModel::onBillTotalChanged,
        onBillReadingDateChanged = viewModel::onBillReadingDateChanged,
        onSavePeriod = viewModel::onSavePeriod,
        onRequestDeleteDraft = viewModel::onRequestDeleteDraft,
        onDismissDeleteDialog = viewModel::onDismissDeleteDialog,
        onConfirmDeleteDraft = viewModel::onConfirmDeleteDraft,
    )
}

@OptIn(ExperimentalMaterial3Api::class)
@Composable
private fun PeriodsContent(
    uiState: PeriodsUiState,
    onOpenPeriod: (BillingPeriod) -> Unit,
    onOpenCreateSheet: () -> Unit,
    onOpenEditSheet: (BillingPeriod) -> Unit,
    onDismissSheet: () -> Unit,
    onPreviousMonth: () -> Unit,
    onNextMonth: () -> Unit,
    onBillKwhChanged: (String) -> Unit,
    onBillTotalChanged: (String) -> Unit,
    onBillReadingDateChanged: (LocalDate) -> Unit,
    onSavePeriod: () -> Unit,
    onRequestDeleteDraft: (BillingPeriod) -> Unit,
    onDismissDeleteDialog: () -> Unit,
    onConfirmDeleteDraft: () -> Unit,
) {
    val listState = rememberLazyListState()
    val isFabExpanded by remember {
        derivedStateOf { listState.firstVisibleItemIndex == 0 && listState.firstVisibleItemScrollOffset < 40 }
    }

    Scaffold(
        containerColor = MaterialTheme.colorScheme.background,
        contentWindowInsets = WindowInsets(0, 0, 0, 0),
        floatingActionButton = {
            if (uiState.periods.isNotEmpty()) {
                ExtendedFloatingActionButton(
                    onClick = onOpenCreateSheet,
                    expanded = isFabExpanded,
                    icon = { Icon(Icons.Rounded.Add, contentDescription = null) },
                    text = { Text("Nuevo periodo") },
                    containerColor = MaterialTheme.colorScheme.primary,
                    contentColor = MaterialTheme.colorScheme.onPrimary,
                    shape = RoundedCornerShape(18.dp),
                )
            }
        },
    ) { innerPadding ->
        Column(
            modifier = Modifier
                .fillMaxSize()
                .padding(innerPadding),
        ) {
            PeriodsHeaderBanner(
                totalCount = uiState.periods.size,
                draftCount = uiState.draftCount,
            )

            AnimatedVisibility(visible = !uiState.isLoading && uiState.activeApartmentsCount == 0) {
                Surface(
                    color = MaterialTheme.colorScheme.secondaryContainer,
                    shape = RoundedCornerShape(16.dp),
                    modifier = Modifier
                        .fillMaxWidth()
                        .padding(horizontal = 16.dp, vertical = 4.dp),
                ) {
                    Row(
                        modifier = Modifier.padding(horizontal = 14.dp, vertical = 10.dp),
                        verticalAlignment = Alignment.CenterVertically,
                    ) {
                        Icon(
                            imageVector = Icons.Rounded.Info,
                            contentDescription = null,
                            tint = MaterialTheme.colorScheme.secondary,
                            modifier = Modifier.size(20.dp),
                        )
                        Spacer(modifier = Modifier.width(10.dp))
                        Text(
                            text = "Registra tus departamentos en la pestaña Depas para repartir el recibo.",
                            style = MaterialTheme.typography.bodyMedium,
                            color = MaterialTheme.colorScheme.onSecondaryContainer,
                        )
                    }
                }
            }

            AnimatedContent(
                targetState = when {
                    uiState.isLoading -> PeriodsBodyState.LOADING
                    uiState.periods.isEmpty() -> PeriodsBodyState.EMPTY
                    else -> PeriodsBodyState.LIST
                },
                transitionSpec = {
                    (fadeIn(tween(280)) + scaleIn(initialScale = 0.96f, animationSpec = tween(280)))
                        .togetherWith(fadeOut(tween(180)))
                },
                label = "periods_body_transition",
                modifier = Modifier.weight(1f),
            ) { bodyState ->
                when (bodyState) {
                    PeriodsBodyState.LOADING -> {
                        Box(
                            modifier = Modifier.fillMaxSize(),
                            contentAlignment = Alignment.Center,
                        ) {
                            CircularProgressIndicator()
                        }
                    }

                    PeriodsBodyState.EMPTY -> {
                        EmptyPeriodsState(onCreateFirst = onOpenCreateSheet)
                    }

                    PeriodsBodyState.LIST -> {
                        LazyColumn(
                            state = listState,
                            contentPadding = PaddingValues(
                                start = 16.dp,
                                end = 16.dp,
                                top = 12.dp,
                                bottom = 96.dp,
                            ),
                            verticalArrangement = Arrangement.spacedBy(12.dp),
                            modifier = Modifier.fillMaxSize(),
                        ) {
                            items(
                                items = uiState.periods,
                                key = { it.id },
                            ) { period ->
                                PeriodCard(
                                    period = period,
                                    onClick = { onOpenPeriod(period) },
                                    onEdit = { onOpenEditSheet(period) },
                                    onDelete = { onRequestDeleteDraft(period) },
                                    modifier = Modifier.animateItem(
                                        fadeInSpec = tween(260),
                                        placementSpec = spring(
                                            dampingRatio = Spring.DampingRatioMediumBouncy,
                                            stiffness = Spring.StiffnessLow,
                                        ),
                                    ),
                                )
                            }
                        }
                    }
                }
            }
        }
    }

    val formSheet = uiState.formSheet
    if (formSheet != null) {
        val sheetState = rememberBottomSheetState(
            initialValue = SheetValue.Hidden,
            enabledValues = setOf(SheetValue.Hidden, SheetValue.Expanded),
        )
        ModalBottomSheet(
            onDismissRequest = onDismissSheet,
            sheetState = sheetState,
            containerColor = MaterialTheme.colorScheme.surfaceContainerLowest,
            shape = RoundedCornerShape(topStart = 28.dp, topEnd = 28.dp),
        ) {
            PeriodFormSheetContent(
                form = formSheet,
                onPreviousMonth = onPreviousMonth,
                onNextMonth = onNextMonth,
                onBillKwhChanged = onBillKwhChanged,
                onBillTotalChanged = onBillTotalChanged,
                onBillReadingDateChanged = onBillReadingDateChanged,
                onDismiss = onDismissSheet,
                onSave = onSavePeriod,
            )
        }
    }

    val pendingDelete = uiState.pendingDeletePeriod
    if (pendingDelete != null) {
        AlertDialog(
            onDismissRequest = onDismissDeleteDialog,
            title = { Text("Eliminar borrador") },
            text = {
                Text(
                    "¿Seguro que deseas eliminar ${formatPeriodTitle(pendingDelete.year, pendingDelete.month)}? " +
                        "Se borrarán también las lecturas registradas en este borrador.",
                )
            },
            confirmButton = {
                TextButton(onClick = onConfirmDeleteDraft) {
                    Text("Eliminar", color = MaterialTheme.colorScheme.error)
                }
            },
            dismissButton = {
                TextButton(onClick = onDismissDeleteDialog) {
                    Text("Cancelar")
                }
            },
        )
    }
}

private enum class PeriodsBodyState {
    LOADING,
    EMPTY,
    LIST,
}

@Composable
private fun PeriodsHeaderBanner(
    totalCount: Int,
    draftCount: Int,
) {
    val gradient = Brush.linearGradient(
        colors = listOf(
            MaterialTheme.colorScheme.primary,
            MaterialTheme.colorScheme.primary.copy(alpha = 0.85f),
        ),
    )

    Box(
        modifier = Modifier
            .fillMaxWidth()
            .padding(horizontal = 16.dp, vertical = 12.dp)
            .clip(RoundedCornerShape(24.dp))
            .background(gradient)
            .padding(20.dp),
    ) {
        Row(
            modifier = Modifier.fillMaxWidth(),
            horizontalArrangement = Arrangement.SpaceBetween,
            verticalAlignment = Alignment.CenterVertically,
        ) {
            Column(modifier = Modifier.weight(1f)) {
                Row(verticalAlignment = Alignment.CenterVertically) {
                    Icon(
                        imageVector = Icons.Rounded.Bolt,
                        contentDescription = null,
                        tint = MaterialTheme.colorScheme.secondaryContainer,
                        modifier = Modifier.size(18.dp),
                    )
                    Spacer(modifier = Modifier.width(6.dp))
                    Text(
                        text = "SEALDEPAS",
                        style = MaterialTheme.typography.labelMedium,
                        color = MaterialTheme.colorScheme.onPrimary.copy(alpha = 0.82f),
                    )
                }
                Spacer(modifier = Modifier.height(6.dp))
                Text(
                    text = "Periodos",
                    style = MaterialTheme.typography.headlineMedium,
                    color = MaterialTheme.colorScheme.onPrimary,
                )
                Spacer(modifier = Modifier.height(4.dp))
                Text(
                    text = if (draftCount > 0) {
                        "$draftCount en borrador · toca para continuar"
                    } else {
                        "Recibos mensuales e historial de repartos"
                    },
                    style = MaterialTheme.typography.bodyMedium,
                    color = MaterialTheme.colorScheme.onPrimary.copy(alpha = 0.85f),
                )
            }

            Spacer(modifier = Modifier.width(12.dp))

            Surface(
                color = Color.White.copy(alpha = 0.16f),
                shape = RoundedCornerShape(18.dp),
            ) {
                Column(
                    modifier = Modifier.padding(horizontal = 14.dp, vertical = 10.dp),
                    horizontalAlignment = Alignment.CenterHorizontally,
                ) {
                    AnimatedContent(
                        targetState = totalCount,
                        label = "periods_count_anim",
                    ) { count ->
                        Text(
                            text = count.toString(),
                            style = MaterialTheme.typography.headlineMedium,
                            color = MaterialTheme.colorScheme.onPrimary,
                        )
                    }
                    Text(
                        text = if (totalCount == 1) "mes" else "meses",
                        style = MaterialTheme.typography.labelMedium,
                        color = MaterialTheme.colorScheme.onPrimary.copy(alpha = 0.9f),
                    )
                }
            }
        }
    }
}

@Composable
private fun PeriodCard(
    period: BillingPeriod,
    onClick: () -> Unit,
    onEdit: () -> Unit,
    onDelete: () -> Unit,
    modifier: Modifier = Modifier,
) {
    val isDraft = period.status == PeriodStatus.DRAFT
    val statusContainerColor = if (isDraft) {
        MaterialTheme.colorScheme.secondaryContainer
    } else {
        MaterialTheme.colorScheme.tertiaryContainer
    }
    val statusContentColor = if (isDraft) {
        MaterialTheme.colorScheme.onSecondaryContainer
    } else {
        MaterialTheme.colorScheme.onTertiaryContainer
    }
    val unitRate = remember(period.billTotal, period.billKwh) {
        formatUnitRatePerKwh(period.billTotal, period.billKwh)
    }

    Surface(
        onClick = onClick,
        shape = RoundedCornerShape(20.dp),
        color = MaterialTheme.colorScheme.surfaceContainerLowest,
        border = BorderStroke(1.dp, MaterialTheme.colorScheme.outlineVariant),
        shadowElevation = 1.dp,
        modifier = modifier
            .fillMaxWidth()
            .animateContentSize(spring(stiffness = Spring.StiffnessMediumLow)),
    ) {
        Column(modifier = Modifier.padding(16.dp)) {
            Row(
                modifier = Modifier.fillMaxWidth(),
                verticalAlignment = Alignment.CenterVertically,
            ) {
                Column(modifier = Modifier.weight(1f)) {
                    Text(
                        text = formatPeriodTitle(period.year, period.month),
                        style = MaterialTheme.typography.titleLarge,
                        color = MaterialTheme.colorScheme.onSurface,
                    )
                    Spacer(modifier = Modifier.height(4.dp))
                    Row(verticalAlignment = Alignment.CenterVertically) {
                        Surface(
                            color = statusContainerColor,
                            shape = RoundedCornerShape(8.dp),
                        ) {
                            Row(
                                modifier = Modifier.padding(horizontal = 8.dp, vertical = 3.dp),
                                verticalAlignment = Alignment.CenterVertically,
                            ) {
                                Icon(
                                    imageVector = if (isDraft) Icons.Rounded.EditNote else Icons.Rounded.CheckCircle,
                                    contentDescription = null,
                                    tint = statusContentColor,
                                    modifier = Modifier.size(14.dp),
                                )
                                Spacer(modifier = Modifier.width(4.dp))
                                Text(
                                    text = if (isDraft) "Borrador" else "Cerrado",
                                    style = MaterialTheme.typography.labelMedium,
                                    fontWeight = FontWeight.SemiBold,
                                    color = statusContentColor,
                                )
                            }
                        }

                        if (period.billReadingDate != null) {
                            Spacer(modifier = Modifier.width(8.dp))
                            Text(
                                text = "Recibo ${formatShortDate(period.billReadingDate)}",
                                style = MaterialTheme.typography.labelMedium,
                                color = MaterialTheme.colorScheme.onSurfaceVariant,
                            )
                        }
                    }
                }

                if (isDraft) {
                    IconButton(onClick = onEdit) {
                        Icon(
                            imageVector = Icons.Rounded.Edit,
                            contentDescription = "Editar recibo",
                            tint = MaterialTheme.colorScheme.primary,
                        )
                    }
                    IconButton(onClick = onDelete) {
                        Icon(
                            imageVector = Icons.Rounded.DeleteOutline,
                            contentDescription = "Eliminar borrador",
                            tint = MaterialTheme.colorScheme.error,
                        )
                    }
                } else {
                    Icon(
                        imageVector = Icons.Rounded.ChevronRight,
                        contentDescription = null,
                        tint = MaterialTheme.colorScheme.onSurfaceVariant,
                    )
                }
            }

            Spacer(modifier = Modifier.height(12.dp))
            HorizontalDivider(color = MaterialTheme.colorScheme.outlineVariant.copy(alpha = 0.7f))
            Spacer(modifier = Modifier.height(12.dp))

            Row(
                modifier = Modifier.fillMaxWidth(),
                horizontalArrangement = Arrangement.SpaceBetween,
                verticalAlignment = Alignment.CenterVertically,
            ) {
                Row(
                    horizontalArrangement = Arrangement.spacedBy(8.dp),
                    verticalAlignment = Alignment.CenterVertically,
                ) {
                    Surface(
                        color = MaterialTheme.colorScheme.primaryContainer,
                        shape = RoundedCornerShape(10.dp),
                    ) {
                        Row(
                            modifier = Modifier.padding(horizontal = 10.dp, vertical = 6.dp),
                            verticalAlignment = Alignment.CenterVertically,
                        ) {
                            Icon(
                                imageVector = Icons.Rounded.Payments,
                                contentDescription = null,
                                tint = MaterialTheme.colorScheme.primary,
                                modifier = Modifier.size(16.dp),
                            )
                            Spacer(modifier = Modifier.width(6.dp))
                            Text(
                                text = "S/ ${formatSolesDisplay(period.billTotal)}",
                                style = MaterialTheme.typography.labelLarge.copy(fontFeatureSettings = "tnum"),
                                color = MaterialTheme.colorScheme.onPrimaryContainer,
                            )
                        }
                    }

                    Surface(
                        color = MaterialTheme.colorScheme.surfaceVariant,
                        shape = RoundedCornerShape(10.dp),
                    ) {
                        Text(
                            text = "${formatKwhDisplay(period.billKwh)} kWh",
                            style = MaterialTheme.typography.labelLarge.copy(fontFeatureSettings = "tnum"),
                            color = MaterialTheme.colorScheme.onSurfaceVariant,
                            modifier = Modifier.padding(horizontal = 10.dp, vertical = 6.dp),
                        )
                    }
                }

                if (unitRate != null) {
                    Text(
                        text = unitRate,
                        style = MaterialTheme.typography.labelMedium.copy(fontFeatureSettings = "tnum"),
                        color = MaterialTheme.colorScheme.onSurfaceVariant,
                    )
                }
            }
        }
    }
}

@Composable
private fun EmptyPeriodsState(
    onCreateFirst: () -> Unit,
) {
    val infiniteTransition = rememberInfiniteTransition(label = "periods_empty_pulse")
    val pulseScale by infiniteTransition.animateFloat(
        initialValue = 1f,
        targetValue = 1.07f,
        animationSpec = infiniteRepeatable(
            animation = tween(1400, easing = FastOutSlowInEasing),
            repeatMode = RepeatMode.Reverse,
        ),
        label = "periods_pulse_scale",
    )

    Column(
        modifier = Modifier
            .fillMaxSize()
            .padding(horizontal = 32.dp),
        horizontalAlignment = Alignment.CenterHorizontally,
        verticalArrangement = Arrangement.Center,
    ) {
        Box(
            modifier = Modifier
                .size(96.dp)
                .scale(pulseScale)
                .clip(CircleShape)
                .background(MaterialTheme.colorScheme.secondaryContainer),
            contentAlignment = Alignment.Center,
        ) {
            Icon(
                imageVector = Icons.AutoMirrored.Rounded.ReceiptLong,
                contentDescription = null,
                tint = MaterialTheme.colorScheme.secondary,
                modifier = Modifier.size(46.dp),
            )
        }

        Spacer(modifier = Modifier.height(22.dp))

        Text(
            text = "Sin recibos registrados",
            style = MaterialTheme.typography.titleLarge,
            color = MaterialTheme.colorScheme.onBackground,
            textAlign = TextAlign.Center,
        )

        Spacer(modifier = Modifier.height(8.dp))

        Text(
            text = "Crea tu primer periodo mensual con los kWh y el monto total del recibo para calcular cuánto paga cada departamento.",
            style = MaterialTheme.typography.bodyMedium,
            color = MaterialTheme.colorScheme.onSurfaceVariant,
            textAlign = TextAlign.Center,
        )

        Spacer(modifier = Modifier.height(24.dp))

        Button(
            onClick = onCreateFirst,
            shape = RoundedCornerShape(14.dp),
            contentPadding = PaddingValues(horizontal = 24.dp, vertical = 14.dp),
        ) {
            Icon(Icons.Rounded.Add, contentDescription = null)
            Spacer(modifier = Modifier.width(8.dp))
            Text("Crear primer periodo")
        }
    }
}

@OptIn(ExperimentalMaterial3Api::class)
@Composable
private fun PeriodFormSheetContent(
    form: PeriodFormState,
    onPreviousMonth: () -> Unit,
    onNextMonth: () -> Unit,
    onBillKwhChanged: (String) -> Unit,
    onBillTotalChanged: (String) -> Unit,
    onBillReadingDateChanged: (LocalDate) -> Unit,
    onDismiss: () -> Unit,
    onSave: () -> Unit,
) {
    var showDatePicker by remember { mutableStateOf(false) }

    val liveUnitRate = remember(form.billKwhInput, form.billTotalInput) {
        val kwh = form.billKwhInput.trim().toBigDecimalOrNull()
        val total = form.billTotalInput.trim().toBigDecimalOrNull()
        if (kwh != null && total != null && kwh > BigDecimal.ZERO && total >= BigDecimal.ZERO) {
            formatUnitRatePerKwh(total, kwh)
        } else {
            null
        }
    }

    Column(
        modifier = Modifier
            .fillMaxWidth()
            .verticalScroll(rememberScrollState())
            .imePadding()
            .padding(horizontal = 24.dp)
            .padding(bottom = 24.dp),
    ) {
        Text(
            text = if (form.isEditing) "Editar periodo" else "Nuevo periodo",
            style = MaterialTheme.typography.titleLarge,
            color = MaterialTheme.colorScheme.onSurface,
        )
        Spacer(modifier = Modifier.height(4.dp))
        Text(
            text = "Ingresa los datos del recibo mensual. Luego podrás registrar las lecturas de cada depa.",
            style = MaterialTheme.typography.bodyMedium,
            color = MaterialTheme.colorScheme.onSurfaceVariant,
        )

        Spacer(modifier = Modifier.height(18.dp))

        // Selector animado de Mes y Año.
        Surface(
            color = MaterialTheme.colorScheme.surfaceVariant.copy(alpha = 0.6f),
            shape = RoundedCornerShape(16.dp),
            border = if (form.duplicateError != null) {
                BorderStroke(1.dp, MaterialTheme.colorScheme.error)
            } else {
                null
            },
            modifier = Modifier.fillMaxWidth(),
        ) {
            Row(
                modifier = Modifier
                    .fillMaxWidth()
                    .padding(horizontal = 8.dp, vertical = 6.dp),
                verticalAlignment = Alignment.CenterVertically,
                horizontalArrangement = Arrangement.SpaceBetween,
            ) {
                IconButton(onClick = onPreviousMonth) {
                    Icon(Icons.Rounded.ChevronLeft, contentDescription = "Mes anterior")
                }

                AnimatedContent(
                    targetState = formatPeriodTitle(form.year, form.month),
                    label = "month_selector_anim",
                ) { title ->
                    Text(
                        text = title,
                        style = MaterialTheme.typography.titleMedium,
                        color = MaterialTheme.colorScheme.onSurface,
                    )
                }

                IconButton(onClick = onNextMonth) {
                    Icon(Icons.Rounded.ChevronRight, contentDescription = "Mes siguiente")
                }
            }
        }
        PeriodFieldError(error = form.duplicateError)

        Spacer(modifier = Modifier.height(14.dp))

        Row(
            modifier = Modifier.fillMaxWidth(),
            horizontalArrangement = Arrangement.spacedBy(12.dp),
        ) {
            Column(modifier = Modifier.weight(1f)) {
                OutlinedTextField(
                    value = form.billKwhInput,
                    onValueChange = onBillKwhChanged,
                    label = { Text("Consumo recibo") },
                    placeholder = { Text("Ej. 350") },
                    suffix = { Text("kWh") },
                    isError = form.kwhError != null,
                    singleLine = true,
                    keyboardOptions = KeyboardOptions(keyboardType = KeyboardType.Decimal),
                    shape = RoundedCornerShape(14.dp),
                    modifier = Modifier.fillMaxWidth(),
                )
                PeriodFieldError(error = form.kwhError)
            }

            Column(modifier = Modifier.weight(1f)) {
                OutlinedTextField(
                    value = form.billTotalInput,
                    onValueChange = onBillTotalChanged,
                    label = { Text("Total a pagar") },
                    placeholder = { Text("Ej. 280.00") },
                    prefix = { Text("S/ ") },
                    isError = form.totalError != null,
                    singleLine = true,
                    keyboardOptions = KeyboardOptions(keyboardType = KeyboardType.Decimal),
                    shape = RoundedCornerShape(14.dp),
                    modifier = Modifier.fillMaxWidth(),
                )
                PeriodFieldError(error = form.totalError)
            }
        }

        AnimatedVisibility(visible = liveUnitRate != null) {
            Surface(
                color = MaterialTheme.colorScheme.tertiaryContainer,
                shape = RoundedCornerShape(12.dp),
                modifier = Modifier
                    .fillMaxWidth()
                    .padding(top = 12.dp),
            ) {
                Row(
                    modifier = Modifier.padding(horizontal = 12.dp, vertical = 8.dp),
                    verticalAlignment = Alignment.CenterVertically,
                ) {
                    Icon(
                        imageVector = Icons.Rounded.Bolt,
                        contentDescription = null,
                        tint = MaterialTheme.colorScheme.tertiary,
                        modifier = Modifier.size(18.dp),
                    )
                    Spacer(modifier = Modifier.width(8.dp))
                    Text(
                        text = "Tarifa promedio del recibo: ${liveUnitRate.orEmpty()}",
                        style = MaterialTheme.typography.labelLarge.copy(fontFeatureSettings = "tnum"),
                        color = MaterialTheme.colorScheme.onTertiaryContainer,
                    )
                }
            }
        }

        Spacer(modifier = Modifier.height(14.dp))

        OutlinedCard(
            onClick = { showDatePicker = true },
            shape = RoundedCornerShape(14.dp),
            border = BorderStroke(1.dp, MaterialTheme.colorScheme.outline),
            modifier = Modifier.fillMaxWidth(),
        ) {
            Row(
                modifier = Modifier
                    .fillMaxWidth()
                    .padding(horizontal = 16.dp, vertical = 14.dp),
                verticalAlignment = Alignment.CenterVertically,
                horizontalArrangement = Arrangement.SpaceBetween,
            ) {
                Row(verticalAlignment = Alignment.CenterVertically) {
                    Icon(
                        imageVector = Icons.Rounded.CalendarMonth,
                        contentDescription = null,
                        tint = MaterialTheme.colorScheme.primary,
                    )
                    Spacer(modifier = Modifier.width(12.dp))
                    Column {
                        Text(
                            text = "Fecha de lectura del recibo",
                            style = MaterialTheme.typography.labelMedium,
                            color = MaterialTheme.colorScheme.onSurfaceVariant,
                        )
                        Text(
                            text = formatShortDate(form.billReadingDate),
                            style = MaterialTheme.typography.bodyLarge.copy(fontFeatureSettings = "tnum"),
                            color = MaterialTheme.colorScheme.onSurface,
                        )
                    }
                }
                Text(
                    text = "Cambiar",
                    style = MaterialTheme.typography.labelLarge,
                    color = MaterialTheme.colorScheme.primary,
                )
            }
        }

        Spacer(modifier = Modifier.height(22.dp))

        Row(
            modifier = Modifier.fillMaxWidth(),
            horizontalArrangement = Arrangement.End,
            verticalAlignment = Alignment.CenterVertically,
        ) {
            TextButton(
                onClick = onDismiss,
                enabled = !form.isSaving,
            ) {
                Text("Cancelar")
            }
            Spacer(modifier = Modifier.width(8.dp))
            Button(
                onClick = onSave,
                enabled = !form.isSaving,
                shape = RoundedCornerShape(14.dp),
                contentPadding = PaddingValues(horizontal = 22.dp, vertical = 12.dp),
            ) {
                if (form.isSaving) {
                    CircularProgressIndicator(
                        modifier = Modifier.size(18.dp),
                        strokeWidth = 2.dp,
                        color = MaterialTheme.colorScheme.onPrimary,
                    )
                    Spacer(modifier = Modifier.width(8.dp))
                }
                Text(if (form.isEditing) "Guardar cambios" else "Crear periodo")
            }
        }
    }

    if (showDatePicker) {
        val initialMillis = remember(form.billReadingDate) {
            form.billReadingDate.atStartOfDay(ZoneOffset.UTC).toInstant().toEpochMilli()
        }
        val datePickerState = rememberDatePickerState(initialSelectedDateMillis = initialMillis)
        DatePickerDialog(
            onDismissRequest = { showDatePicker = false },
            confirmButton = {
                TextButton(
                    onClick = {
                        datePickerState.selectedDateMillis?.let { millis ->
                            val selectedDate = Instant.ofEpochMilli(millis)
                                .atZone(ZoneOffset.UTC)
                                .toLocalDate()
                            onBillReadingDateChanged(selectedDate)
                        }
                        showDatePicker = false
                    },
                ) {
                    Text("Aceptar")
                }
            },
            dismissButton = {
                TextButton(onClick = { showDatePicker = false }) {
                    Text("Cancelar")
                }
            },
        ) {
            DatePicker(state = datePickerState)
        }
    }
}

@Composable
private fun PeriodFieldError(error: String?) {
    AnimatedVisibility(visible = error != null) {
        Text(
            text = error.orEmpty(),
            style = MaterialTheme.typography.labelMedium,
            color = MaterialTheme.colorScheme.error,
            modifier = Modifier.padding(start = 8.dp, top = 4.dp),
        )
    }
}

@Preview(showBackground = true)
@Composable
private fun PeriodsContentPreview() {
    SealDepasTheme {
        PeriodsContent(
            uiState = PeriodsUiState(
                isLoading = false,
                activeApartmentsCount = 4,
                periods = listOf(
                    BillingPeriod(
                        id = 2,
                        year = 2026,
                        month = 12,
                        billReadingDate = LocalDate.of(2026, 12, 14),
                        billKwh = BigDecimal("350"),
                        billTotal = BigDecimal("280.00"),
                        status = PeriodStatus.DRAFT,
                    ),
                    BillingPeriod(
                        id = 1,
                        year = 2026,
                        month = 11,
                        billReadingDate = LocalDate.of(2026, 11, 14),
                        billKwh = BigDecimal("320.5"),
                        billTotal = BigDecimal("256.40"),
                        status = PeriodStatus.CLOSED,
                    ),
                ),
            ),
            onOpenPeriod = {},
            onOpenCreateSheet = {},
            onOpenEditSheet = {},
            onDismissSheet = {},
            onPreviousMonth = {},
            onNextMonth = {},
            onBillKwhChanged = {},
            onBillTotalChanged = {},
            onBillReadingDateChanged = {},
            onSavePeriod = {},
            onRequestDeleteDraft = {},
            onDismissDeleteDialog = {},
            onConfirmDeleteDraft = {},
        )
    }
}

@Preview(showBackground = true)
@Composable
private fun PeriodsEmptyPreview() {
    SealDepasTheme {
        PeriodsContent(
            uiState = PeriodsUiState(isLoading = false, activeApartmentsCount = 4),
            onOpenPeriod = {},
            onOpenCreateSheet = {},
            onOpenEditSheet = {},
            onDismissSheet = {},
            onPreviousMonth = {},
            onNextMonth = {},
            onBillKwhChanged = {},
            onBillTotalChanged = {},
            onBillReadingDateChanged = {},
            onSavePeriod = {},
            onRequestDeleteDraft = {},
            onDismissDeleteDialog = {},
            onConfirmDeleteDraft = {},
        )
    }
}
