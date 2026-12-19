/**
 * ARCHIVO: PeriodDetailScreen.kt (Capa: ui/perioddetail/)
 *
 * ¿Para qué sirve?
 * Pantalla completa de trabajo mensual para un periodo específico. Tiene dos pestañas animadas:
 * 1. **Lecturas**: lista de departamentos con su lectura anterior automática, progreso animado
 *    y un `ModalBottomSheet` expandido para ingresar o corregir la lectura actual en kWh.
 * 2. **Resumen**: muestra alertas de negocio, reparto proporcional con barras animadas por
 *    departamento, monto exacto de la casa de adelante (absorbe céntimos), compartir por
 *    WhatsApp (`Intent.ACTION_SEND`), copiar texto y cerrar periodo.
 *
 * Equivalencia en Flutter:
 * Una pantalla con `AppBar`, `SegmentedButton`, `AnimatedSwitcher`, `Share.share(...)` y
 * `Clipboard.setData(...)`.
 */
package com.kev.sealdepas.ui.perioddetail

import android.content.ClipData
import android.content.ClipboardManager
import android.content.Intent
import androidx.compose.animation.AnimatedContent
import androidx.compose.animation.AnimatedVisibility
import androidx.compose.animation.animateColorAsState
import androidx.compose.animation.animateContentSize
import androidx.compose.animation.core.Spring
import androidx.compose.animation.core.animateFloatAsState
import androidx.compose.animation.core.spring
import androidx.compose.animation.core.tween
import androidx.compose.animation.fadeIn
import androidx.compose.animation.fadeOut
import androidx.compose.animation.slideInHorizontally
import androidx.compose.animation.slideOutHorizontally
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
import androidx.compose.foundation.rememberScrollState
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.foundation.text.KeyboardOptions
import androidx.compose.foundation.verticalScroll
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.automirrored.rounded.ArrowBack
import androidx.compose.material.icons.rounded.CheckCircle
import androidx.compose.material.icons.rounded.ContentCopy
import androidx.compose.material.icons.rounded.EditNote
import androidx.compose.material.icons.rounded.ErrorOutline
import androidx.compose.material.icons.rounded.Home
import androidx.compose.material.icons.rounded.Info
import androidx.compose.material.icons.rounded.Lock
import androidx.compose.material.icons.rounded.Share
import androidx.compose.material.icons.rounded.Speed
import androidx.compose.material.icons.rounded.WarningAmber
import androidx.compose.material3.AlertDialog
import androidx.compose.material3.Button
import androidx.compose.material3.ButtonDefaults
import androidx.compose.material3.CircularProgressIndicator
import androidx.compose.material3.ExperimentalMaterial3Api
import androidx.compose.material3.FilledTonalButton
import androidx.compose.material3.HorizontalDivider
import androidx.compose.material3.Icon
import androidx.compose.material3.IconButton
import androidx.compose.material3.LinearProgressIndicator
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.ModalBottomSheet
import androidx.compose.material3.OutlinedButton
import androidx.compose.material3.OutlinedTextField
import androidx.compose.material3.Scaffold
import androidx.compose.material3.SegmentedButton
import androidx.compose.material3.SegmentedButtonDefaults
import androidx.compose.material3.SheetValue
import androidx.compose.material3.SingleChoiceSegmentedButtonRow
import androidx.compose.material3.Surface
import androidx.compose.material3.Text
import androidx.compose.material3.TextButton
import androidx.compose.material3.TopAppBar
import androidx.compose.material3.TopAppBarDefaults
import androidx.compose.material3.rememberBottomSheetState
import androidx.compose.runtime.Composable
import androidx.compose.runtime.LaunchedEffect
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.remember
import androidx.compose.runtime.setValue
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.draw.clip
import androidx.compose.ui.graphics.StrokeCap
import androidx.compose.ui.platform.LocalContext
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.text.input.KeyboardType
import androidx.compose.ui.text.style.TextAlign
import androidx.compose.ui.text.style.TextOverflow
import androidx.compose.ui.tooling.preview.Preview
import androidx.compose.ui.unit.dp
import androidx.hilt.lifecycle.viewmodel.compose.hiltViewModel
import androidx.lifecycle.compose.collectAsStateWithLifecycle
import com.kev.sealdepas.domain.AlertSeverity
import com.kev.sealdepas.domain.Apartment
import com.kev.sealdepas.domain.ApartmentBillResult
import com.kev.sealdepas.domain.BillingAlert
import com.kev.sealdepas.domain.BillingPeriod
import com.kev.sealdepas.domain.BillingResult
import com.kev.sealdepas.domain.MeterReading
import com.kev.sealdepas.domain.PeriodStatus
import com.kev.sealdepas.ui.common.formatKwhDisplay
import com.kev.sealdepas.ui.common.formatPeriodTitle
import com.kev.sealdepas.ui.common.formatSolesDisplay
import com.kev.sealdepas.ui.theme.SealDepasTheme
import java.math.BigDecimal
import java.math.RoundingMode
import java.time.LocalDate

/**
 * Conecta [PeriodDetailViewModel] con los servicios nativos de Android (`Intent.ACTION_SEND` para
 * WhatsApp y `ClipboardManager` para copiar) y delega el dibujado a [PeriodDetailContent].
 */
@Composable
fun PeriodDetailScreen(
    onBack: () -> Unit,
    onShowMessage: (String) -> Unit,
    viewModel: PeriodDetailViewModel = hiltViewModel(),
) {
    val uiState by viewModel.uiState.collectAsStateWithLifecycle()
    val context = LocalContext.current

    LaunchedEffect(uiState.snackbarMessage) {
        val message = uiState.snackbarMessage ?: return@LaunchedEffect
        onShowMessage(message)
        viewModel.onSnackbarShown()
    }

    PeriodDetailContent(
        uiState = uiState,
        onBack = onBack,
        onSelectTab = viewModel::onSelectTab,
        onOpenReadingSheet = viewModel::onOpenReadingSheet,
        onDismissReadingSheet = viewModel::onDismissReadingSheet,
        onReadingInputChanged = viewModel::onReadingInputChanged,
        onSaveReading = viewModel::onSaveReading,
        onShareWhatsApp = { summary ->
            val shareIntent = Intent(Intent.ACTION_SEND).apply {
                type = "text/plain"
                putExtra(Intent.EXTRA_TEXT, summary)
            }
            context.startActivity(Intent.createChooser(shareIntent, "Compartir resumen por WhatsApp"))
        },
        onCopySummary = { summary ->
            val clipboard = context.getSystemService(ClipboardManager::class.java)
            clipboard?.setPrimaryClip(ClipData.newPlainText("Resumen SealDepas", summary))
            onShowMessage("Resumen copiado al portapapeles")
        },
        onRequestClosePeriod = viewModel::onRequestClosePeriod,
        onDismissCloseDialog = viewModel::onDismissCloseDialog,
        onConfirmClosePeriod = viewModel::onConfirmClosePeriod,
    )
}

@OptIn(ExperimentalMaterial3Api::class)
@Composable
private fun PeriodDetailContent(
    uiState: PeriodDetailUiState,
    onBack: () -> Unit,
    onSelectTab: (PeriodDetailTab) -> Unit,
    onOpenReadingSheet: (ApartmentReadingRow) -> Unit,
    onDismissReadingSheet: () -> Unit,
    onReadingInputChanged: (String) -> Unit,
    onSaveReading: () -> Unit,
    onShareWhatsApp: (String) -> Unit,
    onCopySummary: (String) -> Unit,
    onRequestClosePeriod: () -> Unit,
    onDismissCloseDialog: () -> Unit,
    onConfirmClosePeriod: () -> Unit,
) {
    val period = uiState.period

    Scaffold(
        containerColor = MaterialTheme.colorScheme.background,
        contentWindowInsets = WindowInsets(0, 0, 0, 0),
        topBar = {
            TopAppBar(
                colors = TopAppBarDefaults.topAppBarColors(
                    containerColor = MaterialTheme.colorScheme.background,
                ),
                navigationIcon = {
                    IconButton(onClick = onBack) {
                        Icon(
                            imageVector = Icons.AutoMirrored.Rounded.ArrowBack,
                            contentDescription = "Volver",
                        )
                    }
                },
                title = {
                    Column {
                        Text(
                            text = if (period != null) {
                                formatPeriodTitle(period.year, period.month)
                            } else {
                                "Periodo"
                            },
                            style = MaterialTheme.typography.titleLarge,
                        )
                        if (period != null) {
                            Text(
                                text = "${formatKwhDisplay(period.billKwh)} kWh · S/ ${formatSolesDisplay(period.billTotal)}",
                                style = MaterialTheme.typography.labelMedium.copy(fontFeatureSettings = "tnum"),
                                color = MaterialTheme.colorScheme.onSurfaceVariant,
                            )
                        }
                    }
                },
                actions = {
                    if (period != null) {
                        PeriodStatusBadge(
                            isClosed = uiState.isClosed,
                            modifier = Modifier.padding(end = 16.dp),
                        )
                    }
                },
            )
        },
    ) { innerPadding ->
        if (uiState.isLoading) {
            Box(
                modifier = Modifier
                    .fillMaxSize()
                    .padding(innerPadding),
                contentAlignment = Alignment.Center,
            ) {
                CircularProgressIndicator()
            }
            return@Scaffold
        }

        if (period == null) {
            Box(
                modifier = Modifier
                    .fillMaxSize()
                    .padding(innerPadding)
                    .padding(32.dp),
                contentAlignment = Alignment.Center,
            ) {
                Text(
                    text = "No se encontró el periodo solicitado.",
                    style = MaterialTheme.typography.bodyLarge,
                    color = MaterialTheme.colorScheme.onSurfaceVariant,
                    textAlign = TextAlign.Center,
                )
            }
            return@Scaffold
        }

        Column(
            modifier = Modifier
                .fillMaxSize()
                .padding(innerPadding),
        ) {
            SingleChoiceSegmentedButtonRow(
                modifier = Modifier
                    .fillMaxWidth()
                    .padding(horizontal = 16.dp, vertical = 8.dp),
            ) {
                SegmentedButton(
                    selected = uiState.selectedTab == PeriodDetailTab.READINGS,
                    onClick = { onSelectTab(PeriodDetailTab.READINGS) },
                    shape = SegmentedButtonDefaults.itemShape(index = 0, count = 2),
                    label = {
                        Text("Lecturas (${uiState.registeredCount}/${uiState.totalCount})")
                    },
                )
                SegmentedButton(
                    selected = uiState.selectedTab == PeriodDetailTab.SUMMARY,
                    onClick = { onSelectTab(PeriodDetailTab.SUMMARY) },
                    shape = SegmentedButtonDefaults.itemShape(index = 1, count = 2),
                    label = { Text("Resumen") },
                )
            }

            AnimatedContent(
                targetState = uiState.selectedTab,
                transitionSpec = {
                    val direction = if (targetState == PeriodDetailTab.SUMMARY) 1 else -1
                    (slideInHorizontally(tween(240)) { it / 4 * direction } + fadeIn(tween(240)))
                        .togetherWith(slideOutHorizontally(tween(180)) { -it / 4 * direction } + fadeOut(tween(180)))
                },
                label = "period_detail_tabs",
                modifier = Modifier.weight(1f),
            ) { tab ->
                when (tab) {
                    PeriodDetailTab.READINGS -> ReadingsTabContent(
                        uiState = uiState,
                        onOpenReadingSheet = onOpenReadingSheet,
                        onGoToSummary = { onSelectTab(PeriodDetailTab.SUMMARY) },
                    )

                    PeriodDetailTab.SUMMARY -> SummaryTabContent(
                        uiState = uiState,
                        onShareWhatsApp = onShareWhatsApp,
                        onCopySummary = onCopySummary,
                        onRequestClosePeriod = onRequestClosePeriod,
                    )
                }
            }
        }
    }

    val readingSheet = uiState.readingSheet
    if (readingSheet != null) {
        val sheetState = rememberBottomSheetState(
            initialValue = SheetValue.Hidden,
            enabledValues = setOf(SheetValue.Hidden, SheetValue.Expanded),
        )
        ModalBottomSheet(
            onDismissRequest = onDismissReadingSheet,
            sheetState = sheetState,
            containerColor = MaterialTheme.colorScheme.surfaceContainerLowest,
            shape = RoundedCornerShape(topStart = 28.dp, topEnd = 28.dp),
        ) {
            ReadingFormSheetContent(
                form = readingSheet,
                onReadingInputChanged = onReadingInputChanged,
                onDismiss = onDismissReadingSheet,
                onSave = onSaveReading,
            )
        }
    }

    if (uiState.showCloseConfirmDialog && period != null) {
        AlertDialog(
            onDismissRequest = onDismissCloseDialog,
            icon = { Icon(Icons.Rounded.Lock, contentDescription = null) },
            title = { Text("Cerrar ${formatPeriodTitle(period.year, period.month)}") },
            text = {
                Text(
                    "Al cerrar el periodo ya no podrás editar sus lecturas ni el recibo. " +
                        "Estas lecturas pasarán a ser la lectura anterior automática para el siguiente mes.",
                )
            },
            confirmButton = {
                Button(onClick = onConfirmClosePeriod) {
                    Text("Cerrar periodo")
                }
            },
            dismissButton = {
                TextButton(onClick = onDismissCloseDialog) {
                    Text("Cancelar")
                }
            },
        )
    }
}

@Composable
private fun PeriodStatusBadge(
    isClosed: Boolean,
    modifier: Modifier = Modifier,
) {
    val containerColor = if (isClosed) {
        MaterialTheme.colorScheme.tertiaryContainer
    } else {
        MaterialTheme.colorScheme.secondaryContainer
    }
    val contentColor = if (isClosed) {
        MaterialTheme.colorScheme.onTertiaryContainer
    } else {
        MaterialTheme.colorScheme.onSecondaryContainer
    }

    Surface(
        color = containerColor,
        shape = RoundedCornerShape(10.dp),
        modifier = modifier,
    ) {
        Row(
            modifier = Modifier.padding(horizontal = 10.dp, vertical = 5.dp),
            verticalAlignment = Alignment.CenterVertically,
        ) {
            Icon(
                imageVector = if (isClosed) Icons.Rounded.Lock else Icons.Rounded.EditNote,
                contentDescription = null,
                tint = contentColor,
                modifier = Modifier.size(14.dp),
            )
            Spacer(modifier = Modifier.width(4.dp))
            Text(
                text = if (isClosed) "Cerrado" else "Borrador",
                style = MaterialTheme.typography.labelMedium,
                fontWeight = FontWeight.SemiBold,
                color = contentColor,
            )
        }
    }
}

/** Pestaña de Lecturas: muestra el progreso animado y la lista de departamentos del periodo. */
@Composable
private fun ReadingsTabContent(
    uiState: PeriodDetailUiState,
    onOpenReadingSheet: (ApartmentReadingRow) -> Unit,
    onGoToSummary: () -> Unit,
) {
    if (uiState.readingRows.isEmpty()) {
        Box(
            modifier = Modifier
                .fillMaxSize()
                .padding(32.dp),
            contentAlignment = Alignment.Center,
        ) {
            Text(
                text = "No hay departamentos activos para registrar lecturas. Agrega tus departamentos en la pestaña Depas.",
                style = MaterialTheme.typography.bodyLarge,
                color = MaterialTheme.colorScheme.onSurfaceVariant,
                textAlign = TextAlign.Center,
            )
        }
        return
    }

    val targetProgress = if (uiState.totalCount > 0) {
        uiState.registeredCount.toFloat() / uiState.totalCount.toFloat()
    } else {
        0f
    }
    val animatedProgress by animateFloatAsState(
        targetValue = targetProgress,
        animationSpec = tween(400),
        label = "readings_progress",
    )
    val allRegistered = uiState.missingCount == 0

    LazyColumn(
        contentPadding = PaddingValues(16.dp),
        verticalArrangement = Arrangement.spacedBy(12.dp),
        modifier = Modifier.fillMaxSize(),
    ) {
        item(key = "readings_progress_card") {
            Surface(
                shape = RoundedCornerShape(18.dp),
                color = if (allRegistered) {
                    MaterialTheme.colorScheme.tertiaryContainer
                } else {
                    MaterialTheme.colorScheme.surfaceContainerLowest
                },
                border = BorderStroke(
                    width = 1.dp,
                    color = if (allRegistered) {
                        MaterialTheme.colorScheme.tertiary.copy(alpha = 0.35f)
                    } else {
                        MaterialTheme.colorScheme.outlineVariant
                    },
                ),
                modifier = Modifier
                    .fillMaxWidth()
                    .animateContentSize(),
            ) {
                Column(modifier = Modifier.padding(16.dp)) {
                    Row(
                        modifier = Modifier.fillMaxWidth(),
                        horizontalArrangement = Arrangement.SpaceBetween,
                        verticalAlignment = Alignment.CenterVertically,
                    ) {
                        Text(
                            text = if (allRegistered) {
                                "¡Todas las lecturas listas!"
                            } else {
                                "Progreso de lecturas"
                            },
                            style = MaterialTheme.typography.titleMedium,
                            color = if (allRegistered) {
                                MaterialTheme.colorScheme.onTertiaryContainer
                            } else {
                                MaterialTheme.colorScheme.onSurface
                            },
                        )
                        Text(
                            text = "${uiState.registeredCount} de ${uiState.totalCount}",
                            style = MaterialTheme.typography.labelLarge.copy(fontFeatureSettings = "tnum"),
                            color = if (allRegistered) {
                                MaterialTheme.colorScheme.tertiary
                            } else {
                                MaterialTheme.colorScheme.primary
                            },
                        )
                    }

                    Spacer(modifier = Modifier.height(10.dp))

                    LinearProgressIndicator(
                        progress = { animatedProgress },
                        strokeCap = StrokeCap.Round,
                        color = if (allRegistered) {
                            MaterialTheme.colorScheme.tertiary
                        } else {
                            MaterialTheme.colorScheme.primary
                        },
                        modifier = Modifier
                            .fillMaxWidth()
                            .height(8.dp),
                    )

                    AnimatedVisibility(visible = allRegistered) {
                        Row(
                            modifier = Modifier
                                .fillMaxWidth()
                                .padding(top = 12.dp),
                            horizontalArrangement = Arrangement.End,
                        ) {
                            FilledTonalButton(onClick = onGoToSummary) {
                                Text("Ver resumen y montos")
                            }
                        }
                    }
                }
            }
        }

        items(
            items = uiState.readingRows,
            key = { it.apartment.id },
        ) { row ->
            ApartmentReadingCard(
                row = row,
                isEditable = !uiState.isClosed,
                onClick = { onOpenReadingSheet(row) },
                modifier = Modifier.animateItem(
                    fadeInSpec = tween(240),
                    placementSpec = spring(stiffness = Spring.StiffnessLow),
                ),
            )
        }
    }
}

@Composable
private fun ApartmentReadingCard(
    row: ApartmentReadingRow,
    isEditable: Boolean,
    onClick: () -> Unit,
    modifier: Modifier = Modifier,
) {
    val hasReading = row.currentReading != null
    val usageKwh = row.usageKwh
    val isNegativeUsage = (usageKwh ?: BigDecimal.ZERO) < BigDecimal.ZERO

    val badgeColor by animateColorAsState(
        targetValue = when {
            isNegativeUsage -> MaterialTheme.colorScheme.errorContainer
            hasReading -> MaterialTheme.colorScheme.tertiaryContainer
            else -> MaterialTheme.colorScheme.primaryContainer
        },
        animationSpec = tween(240),
        label = "reading_badge_bg",
    )
    val badgeTextColor by animateColorAsState(
        targetValue = when {
            isNegativeUsage -> MaterialTheme.colorScheme.onErrorContainer
            hasReading -> MaterialTheme.colorScheme.onTertiaryContainer
            else -> MaterialTheme.colorScheme.onPrimaryContainer
        },
        animationSpec = tween(240),
        label = "reading_badge_fg",
    )

    Surface(
        onClick = onClick,
        enabled = isEditable,
        shape = RoundedCornerShape(20.dp),
        color = MaterialTheme.colorScheme.surfaceContainerLowest,
        border = BorderStroke(
            width = 1.dp,
            color = if (isNegativeUsage) {
                MaterialTheme.colorScheme.error
            } else {
                MaterialTheme.colorScheme.outlineVariant
            },
        ),
        shadowElevation = 1.dp,
        modifier = modifier
            .fillMaxWidth()
            .animateContentSize(),
    ) {
        Column(modifier = Modifier.padding(16.dp)) {
            Row(
                modifier = Modifier.fillMaxWidth(),
                verticalAlignment = Alignment.CenterVertically,
            ) {
                Box(
                    modifier = Modifier
                        .size(42.dp)
                        .clip(RoundedCornerShape(13.dp))
                        .background(badgeColor),
                    contentAlignment = Alignment.Center,
                ) {
                    Text(
                        text = "#${row.apartment.displayOrder}",
                        style = MaterialTheme.typography.titleMedium,
                        fontWeight = FontWeight.Bold,
                        color = badgeTextColor,
                    )
                }

                Spacer(modifier = Modifier.width(12.dp))

                Column(modifier = Modifier.weight(1f)) {
                    Text(
                        text = row.apartment.name,
                        style = MaterialTheme.typography.titleMedium,
                        color = MaterialTheme.colorScheme.onSurface,
                        maxLines = 1,
                        overflow = TextOverflow.Ellipsis,
                    )
                    if (!row.apartment.meterSerial.isNullOrBlank()) {
                        Text(
                            text = "Medidor: ${row.apartment.meterSerial}",
                            style = MaterialTheme.typography.labelMedium,
                            color = MaterialTheme.colorScheme.onSurfaceVariant,
                        )
                    }
                }

                if (hasReading && usageKwh != null) {
                    Surface(
                        color = if (isNegativeUsage) {
                            MaterialTheme.colorScheme.errorContainer
                        } else {
                            MaterialTheme.colorScheme.tertiaryContainer
                        },
                        shape = RoundedCornerShape(10.dp),
                    ) {
                        Text(
                            text = "${if (usageKwh >= BigDecimal.ZERO) "+" else ""}${formatKwhDisplay(usageKwh)} kWh",
                            style = MaterialTheme.typography.labelLarge.copy(fontFeatureSettings = "tnum"),
                            color = if (isNegativeUsage) {
                                MaterialTheme.colorScheme.onErrorContainer
                            } else {
                                MaterialTheme.colorScheme.onTertiaryContainer
                            },
                            modifier = Modifier.padding(horizontal = 10.dp, vertical = 5.dp),
                        )
                    }
                } else {
                    Surface(
                        color = MaterialTheme.colorScheme.secondaryContainer,
                        shape = RoundedCornerShape(10.dp),
                    ) {
                        Text(
                            text = "Pendiente",
                            style = MaterialTheme.typography.labelMedium,
                            fontWeight = FontWeight.SemiBold,
                            color = MaterialTheme.colorScheme.onSecondaryContainer,
                            modifier = Modifier.padding(horizontal = 10.dp, vertical = 5.dp),
                        )
                    }
                }
            }

            Spacer(modifier = Modifier.height(12.dp))
            HorizontalDivider(color = MaterialTheme.colorScheme.outlineVariant.copy(alpha = 0.7f))
            Spacer(modifier = Modifier.height(10.dp))

            Row(
                modifier = Modifier.fillMaxWidth(),
                horizontalArrangement = Arrangement.SpaceBetween,
                verticalAlignment = Alignment.CenterVertically,
            ) {
                Column {
                    Text(
                        text = "Anterior",
                        style = MaterialTheme.typography.labelMedium,
                        color = MaterialTheme.colorScheme.onSurfaceVariant,
                    )
                    Text(
                        text = "${formatKwhDisplay(row.previousReading)} kWh",
                        style = MaterialTheme.typography.bodyLarge.copy(fontFeatureSettings = "tnum"),
                        color = MaterialTheme.colorScheme.onSurface,
                    )
                }

                Column(horizontalAlignment = Alignment.End) {
                    Text(
                        text = "Actual",
                        style = MaterialTheme.typography.labelMedium,
                        color = MaterialTheme.colorScheme.onSurfaceVariant,
                    )
                    Text(
                        text = if (row.currentReading != null) {
                            "${formatKwhDisplay(row.currentReading.value)} kWh"
                        } else if (isEditable) {
                            "Tocar para ingresar"
                        } else {
                            "—"
                        },
                        style = MaterialTheme.typography.bodyLarge.copy(fontFeatureSettings = "tnum"),
                        fontWeight = if (row.currentReading != null) FontWeight.SemiBold else FontWeight.Normal,
                        color = if (row.currentReading != null) {
                            MaterialTheme.colorScheme.primary
                        } else {
                            MaterialTheme.colorScheme.onSurfaceVariant
                        },
                    )
                }
            }
        }
    }
}

/** Pestaña de Resumen: alertas, reparto proporcional animado, casa de adelante, WhatsApp y cierre. */
@Composable
private fun SummaryTabContent(
    uiState: PeriodDetailUiState,
    onShareWhatsApp: (String) -> Unit,
    onCopySummary: (String) -> Unit,
    onRequestClosePeriod: () -> Unit,
) {
    val result = uiState.billingResult ?: return

    LazyColumn(
        contentPadding = PaddingValues(16.dp),
        verticalArrangement = Arrangement.spacedBy(12.dp),
        modifier = Modifier.fillMaxSize(),
    ) {
        if (uiState.missingCount > 0) {
            item(key = "missing_readings_notice") {
                AlertBannerCard(
                    severity = AlertSeverity.WARNING,
                    message = "Faltan ${uiState.missingCount} lectura(s) por registrar. El cálculo actual es parcial hasta completar todos los depas.",
                )
            }
        }

        items(
            items = result.alerts,
            key = { "${it.type}_${it.apartmentId ?: "global"}" },
        ) { alert ->
            AlertBannerCard(
                severity = alert.severity,
                message = alert.message,
            )
        }

        if (result.apartments.isEmpty()) {
            item(key = "no_readings_yet") {
                Surface(
                    shape = RoundedCornerShape(18.dp),
                    color = MaterialTheme.colorScheme.surfaceContainerLowest,
                    border = BorderStroke(1.dp, MaterialTheme.colorScheme.outlineVariant),
                    modifier = Modifier.fillMaxWidth(),
                ) {
                    Text(
                        text = "Registra al menos una lectura en la pestaña Lecturas para ver el desglose por departamento.",
                        style = MaterialTheme.typography.bodyMedium,
                        color = MaterialTheme.colorScheme.onSurfaceVariant,
                        textAlign = TextAlign.Center,
                        modifier = Modifier.padding(20.dp),
                    )
                }
            }
        } else {
            items(
                items = result.apartments,
                key = { it.apartmentId },
            ) { apartmentResult ->
                ApartmentSummaryCard(apartmentResult = apartmentResult)
            }
        }

        item(key = "main_house_card") {
            MainHouseSummaryCard(result = result)
        }

        item(key = "summary_actions") {
            Column(
                verticalArrangement = Arrangement.spacedBy(10.dp),
                modifier = Modifier
                    .fillMaxWidth()
                    .padding(top = 6.dp, bottom = 16.dp),
            ) {
                val summaryText = uiState.whatsAppSummary
                if (summaryText != null) {
                    Button(
                        onClick = { onShareWhatsApp(summaryText) },
                        shape = RoundedCornerShape(14.dp),
                        contentPadding = PaddingValues(vertical = 14.dp),
                        modifier = Modifier.fillMaxWidth(),
                    ) {
                        Icon(Icons.Rounded.Share, contentDescription = null)
                        Spacer(modifier = Modifier.width(8.dp))
                        Text("Compartir por WhatsApp")
                    }

                    OutlinedButton(
                        onClick = { onCopySummary(summaryText) },
                        shape = RoundedCornerShape(14.dp),
                        contentPadding = PaddingValues(vertical = 13.dp),
                        modifier = Modifier.fillMaxWidth(),
                    ) {
                        Icon(Icons.Rounded.ContentCopy, contentDescription = null)
                        Spacer(modifier = Modifier.width(8.dp))
                        Text("Copiar resumen")
                    }
                }

                if (!uiState.isClosed) {
                    FilledTonalButton(
                        onClick = onRequestClosePeriod,
                        enabled = uiState.canClosePeriod,
                        shape = RoundedCornerShape(14.dp),
                        contentPadding = PaddingValues(vertical = 13.dp),
                        colors = ButtonDefaults.filledTonalButtonColors(
                            containerColor = MaterialTheme.colorScheme.tertiaryContainer,
                            contentColor = MaterialTheme.colorScheme.onTertiaryContainer,
                        ),
                        modifier = Modifier.fillMaxWidth(),
                    ) {
                        Icon(Icons.Rounded.CheckCircle, contentDescription = null)
                        Spacer(modifier = Modifier.width(8.dp))
                        Text("Cerrar periodo")
                    }

                    if (!uiState.canClosePeriod) {
                        Text(
                            text = when {
                                uiState.totalCount == 0 -> "Agrega departamentos antes de cerrar el periodo."
                                uiState.missingCount > 0 -> "Completa todas las lecturas para poder cerrar el periodo."
                                result.hasErrors -> "Corrige los errores en rojo antes de cerrar el periodo."
                                else -> ""
                            },
                            style = MaterialTheme.typography.labelMedium,
                            color = MaterialTheme.colorScheme.onSurfaceVariant,
                            textAlign = TextAlign.Center,
                            modifier = Modifier.fillMaxWidth(),
                        )
                    }
                }
            }
        }
    }
}

@Composable
private fun AlertBannerCard(
    severity: AlertSeverity,
    message: String,
) {
    val (container, content, icon) = when (severity) {
        AlertSeverity.ERROR -> Triple(
            MaterialTheme.colorScheme.errorContainer,
            MaterialTheme.colorScheme.onErrorContainer,
            Icons.Rounded.ErrorOutline,
        )
        AlertSeverity.WARNING -> Triple(
            MaterialTheme.colorScheme.secondaryContainer,
            MaterialTheme.colorScheme.onSecondaryContainer,
            Icons.Rounded.WarningAmber,
        )
        AlertSeverity.INFO -> Triple(
            MaterialTheme.colorScheme.primaryContainer,
            MaterialTheme.colorScheme.onPrimaryContainer,
            Icons.Rounded.Info,
        )
    }

    Surface(
        color = container,
        shape = RoundedCornerShape(16.dp),
        modifier = Modifier.fillMaxWidth(),
    ) {
        Row(
            modifier = Modifier.padding(14.dp),
            verticalAlignment = Alignment.CenterVertically,
        ) {
            Icon(
                imageVector = icon,
                contentDescription = null,
                tint = content,
                modifier = Modifier.size(22.dp),
            )
            Spacer(modifier = Modifier.width(12.dp))
            Text(
                text = message,
                style = MaterialTheme.typography.bodyMedium,
                color = content,
            )
        }
    }
}

@Composable
private fun ApartmentSummaryCard(
    apartmentResult: ApartmentBillResult,
) {
    val shareFraction = apartmentResult.percentage.toFloat().coerceIn(0f, 1f)
    val animatedFraction by animateFloatAsState(
        targetValue = shareFraction,
        animationSpec = tween(550),
        label = "share_bar_${apartmentResult.apartmentId}",
    )
    val percentageLabel = apartmentResult.percentage
        .multiply(BigDecimal("100"))
        .setScale(1, RoundingMode.HALF_UP)
        .toPlainString()

    Surface(
        shape = RoundedCornerShape(18.dp),
        color = MaterialTheme.colorScheme.surfaceContainerLowest,
        border = BorderStroke(1.dp, MaterialTheme.colorScheme.outlineVariant),
        shadowElevation = 1.dp,
        modifier = Modifier.fillMaxWidth(),
    ) {
        Column(modifier = Modifier.padding(16.dp)) {
            Row(
                modifier = Modifier.fillMaxWidth(),
                horizontalArrangement = Arrangement.SpaceBetween,
                verticalAlignment = Alignment.CenterVertically,
            ) {
                Column(modifier = Modifier.weight(1f)) {
                    Text(
                        text = apartmentResult.name,
                        style = MaterialTheme.typography.titleMedium,
                        color = MaterialTheme.colorScheme.onSurface,
                    )
                    Text(
                        text = "${formatKwhDisplay(apartmentResult.usageKwh)} kWh · $percentageLabel %",
                        style = MaterialTheme.typography.bodyMedium.copy(fontFeatureSettings = "tnum"),
                        color = MaterialTheme.colorScheme.onSurfaceVariant,
                    )
                }

                Text(
                    text = "S/ ${formatSolesDisplay(apartmentResult.amountDue)}",
                    style = MaterialTheme.typography.titleLarge.copy(fontFeatureSettings = "tnum"),
                    fontWeight = FontWeight.Bold,
                    color = MaterialTheme.colorScheme.primary,
                )
            }

            Spacer(modifier = Modifier.height(10.dp))

            LinearProgressIndicator(
                progress = { animatedFraction },
                strokeCap = StrokeCap.Round,
                color = MaterialTheme.colorScheme.secondary,
                trackColor = MaterialTheme.colorScheme.surfaceVariant,
                modifier = Modifier
                    .fillMaxWidth()
                    .height(6.dp),
            )
        }
    }
}

@Composable
private fun MainHouseSummaryCard(
    result: BillingResult,
) {
    val shareFraction = result.mainHousePercentage.toFloat().coerceIn(0f, 1f)
    val animatedFraction by animateFloatAsState(
        targetValue = shareFraction,
        animationSpec = tween(550),
        label = "main_house_bar",
    )
    val percentageLabel = result.mainHousePercentage
        .multiply(BigDecimal("100"))
        .setScale(1, RoundingMode.HALF_UP)
        .toPlainString()

    Surface(
        shape = RoundedCornerShape(20.dp),
        color = MaterialTheme.colorScheme.primaryContainer,
        border = BorderStroke(1.dp, MaterialTheme.colorScheme.primary.copy(alpha = 0.25f)),
        modifier = Modifier.fillMaxWidth(),
    ) {
        Column(modifier = Modifier.padding(18.dp)) {
            Row(
                modifier = Modifier.fillMaxWidth(),
                horizontalArrangement = Arrangement.SpaceBetween,
                verticalAlignment = Alignment.CenterVertically,
            ) {
                Row(
                    verticalAlignment = Alignment.CenterVertically,
                    modifier = Modifier.weight(1f),
                ) {
                    Box(
                        modifier = Modifier
                            .size(40.dp)
                            .clip(RoundedCornerShape(12.dp))
                            .background(MaterialTheme.colorScheme.primary),
                        contentAlignment = Alignment.Center,
                    ) {
                        Icon(
                            imageVector = Icons.Rounded.Home,
                            contentDescription = null,
                            tint = MaterialTheme.colorScheme.onPrimary,
                        )
                    }
                    Spacer(modifier = Modifier.width(12.dp))
                    Column {
                        Text(
                            text = "Casa de adelante",
                            style = MaterialTheme.typography.titleMedium,
                            fontWeight = FontWeight.Bold,
                            color = MaterialTheme.colorScheme.onPrimaryContainer,
                        )
                        Text(
                            text = "${formatKwhDisplay(result.mainHouseUsageKwh)} kWh · $percentageLabel % (resto)",
                            style = MaterialTheme.typography.bodyMedium.copy(fontFeatureSettings = "tnum"),
                            color = MaterialTheme.colorScheme.onPrimaryContainer.copy(alpha = 0.85f),
                        )
                    }
                }

                Text(
                    text = "S/ ${formatSolesDisplay(result.mainHouseAmountDue)}",
                    style = MaterialTheme.typography.headlineMedium.copy(fontFeatureSettings = "tnum"),
                    color = MaterialTheme.colorScheme.primary,
                )
            }

            Spacer(modifier = Modifier.height(12.dp))

            LinearProgressIndicator(
                progress = { animatedFraction },
                strokeCap = StrokeCap.Round,
                color = MaterialTheme.colorScheme.primary,
                trackColor = MaterialTheme.colorScheme.surface.copy(alpha = 0.6f),
                modifier = Modifier
                    .fillMaxWidth()
                    .height(6.dp),
            )
        }
    }
}

/** Hoja inferior para ingresar o corregir la lectura de un depa con consumo calculado en vivo. */
@Composable
private fun ReadingFormSheetContent(
    form: ReadingFormState,
    onReadingInputChanged: (String) -> Unit,
    onDismiss: () -> Unit,
    onSave: () -> Unit,
) {
    // Mantenemos el texto del TextField de forma síncrona en Compose para que el cursor nunca
    // salte al escribir rápido, y propagamos el valor filtrado al ViewModel en paralelo.
    var inputText by remember(form.apartmentId) { mutableStateOf(form.currentReadingInput) }
    val previewUsage = inputText.trim().toBigDecimalOrNull()?.let { it - form.previousReading }

    // Guardamos el último valor válido para que la animación de salida de AnimatedVisibility
    // nunca lea un null (evita NullPointerException al borrar todos los dígitos).
    var lastPreviewUsage by remember(form.apartmentId) { mutableStateOf(previewUsage) }
    if (previewUsage != null) {
        lastPreviewUsage = previewUsage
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
            text = "Lectura de ${form.apartmentName}",
            style = MaterialTheme.typography.titleLarge,
            color = MaterialTheme.colorScheme.onSurface,
        )
        Spacer(modifier = Modifier.height(4.dp))
        Text(
            text = buildString {
                append("Lectura anterior: ${formatKwhDisplay(form.previousReading)} kWh")
                if (!form.meterSerial.isNullOrBlank()) {
                    append(" · Serie ${form.meterSerial}")
                }
            },
            style = MaterialTheme.typography.bodyMedium.copy(fontFeatureSettings = "tnum"),
            color = MaterialTheme.colorScheme.onSurfaceVariant,
        )

        Spacer(modifier = Modifier.height(18.dp))

        OutlinedTextField(
            value = inputText,
            onValueChange = { raw ->
                val normalized = raw.replace(',', '.')
                if (normalized.count { it == '.' } <= 1 && normalized.all { it.isDigit() || it == '.' }) {
                    inputText = normalized
                    onReadingInputChanged(normalized)
                }
            },
            label = { Text("Lectura actual del medidor") },
            placeholder = { Text("Ej. ${formatKwhDisplay(form.previousReading)}") },
            suffix = { Text("kWh") },
            leadingIcon = { Icon(Icons.Rounded.Speed, contentDescription = null) },
            isError = form.readingError != null,
            singleLine = true,
            keyboardOptions = KeyboardOptions(keyboardType = KeyboardType.Decimal),
            shape = RoundedCornerShape(14.dp),
            modifier = Modifier.fillMaxWidth(),
        )

        AnimatedVisibility(visible = form.readingError != null) {
            Text(
                text = form.readingError.orEmpty(),
                style = MaterialTheme.typography.labelMedium,
                color = MaterialTheme.colorScheme.error,
                modifier = Modifier.padding(start = 8.dp, top = 4.dp),
            )
        }

        AnimatedVisibility(visible = previewUsage != null) {
            lastPreviewUsage?.let { usage ->
                val isNegativePreview = usage < BigDecimal.ZERO
                Surface(
                    color = if (isNegativePreview) {
                        MaterialTheme.colorScheme.errorContainer
                    } else {
                        MaterialTheme.colorScheme.tertiaryContainer
                    },
                    shape = RoundedCornerShape(12.dp),
                    modifier = Modifier
                        .fillMaxWidth()
                        .padding(top = 12.dp),
                ) {
                    Row(
                        modifier = Modifier.padding(horizontal = 12.dp, vertical = 10.dp),
                        verticalAlignment = Alignment.CenterVertically,
                    ) {
                        Icon(
                            imageVector = if (isNegativePreview) Icons.Rounded.ErrorOutline else Icons.Rounded.CheckCircle,
                            contentDescription = null,
                            tint = if (isNegativePreview) {
                                MaterialTheme.colorScheme.error
                            } else {
                                MaterialTheme.colorScheme.tertiary
                            },
                            modifier = Modifier.size(18.dp),
                        )
                        Spacer(modifier = Modifier.width(8.dp))
                        Text(
                            text = if (isNegativePreview) {
                                "Consumo negativo (${formatKwhDisplay(usage)} kWh): revisa si el número es correcto o hubo cambio de medidor."
                            } else {
                                "Consumo del mes: +${formatKwhDisplay(usage)} kWh"
                            },
                            style = MaterialTheme.typography.labelLarge.copy(fontFeatureSettings = "tnum"),
                            color = if (isNegativePreview) {
                                MaterialTheme.colorScheme.onErrorContainer
                            } else {
                                MaterialTheme.colorScheme.onTertiaryContainer
                            },
                        )
                    }
                }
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
                Text("Guardar lectura")
            }
        }
    }
}

@Preview(showBackground = true)
@Composable
private fun PeriodDetailSummaryPreview() {
    SealDepasTheme {
        val samplePeriod = BillingPeriod(
            id = 1,
            year = 2026,
            month = 12,
            billKwh = BigDecimal("350"),
            billTotal = BigDecimal("280.00"),
            status = PeriodStatus.DRAFT,
        )
        val depa1 = Apartment(1, "Fio", 1, "20160020389", BigDecimal("14530.1"), LocalDate.of(2026, 12, 1))
        val depa2 = Apartment(2, "Karen", 2, "1707161762", BigDecimal("11190.8"), LocalDate.of(2026, 12, 1))
        val sampleResult = BillingResult(
            billKwh = BigDecimal("350"),
            billTotal = BigDecimal("280.00"),
            apartments = listOf(
                ApartmentBillResult(1, "Fio", BigDecimal("120"), BigDecimal("0.342857"), BigDecimal("96.00")),
                ApartmentBillResult(2, "Karen", BigDecimal("95"), BigDecimal("0.271429"), BigDecimal("76.00")),
            ),
            mainHouseUsageKwh = BigDecimal("135"),
            mainHousePercentage = BigDecimal("0.385714"),
            mainHouseAmountDue = BigDecimal("108.00"),
            alerts = emptyList(),
        )
        PeriodDetailContent(
            uiState = PeriodDetailUiState(
                period = samplePeriod,
                isLoading = false,
                selectedTab = PeriodDetailTab.SUMMARY,
                readingRows = listOf(
                    ApartmentReadingRow(
                        apartment = depa1,
                        previousReading = BigDecimal("14530.1"),
                        currentReading = MeterReading(1, 1, 1, BigDecimal("14650.1"), LocalDate.of(2026, 12, 30)),
                    ),
                    ApartmentReadingRow(
                        apartment = depa2,
                        previousReading = BigDecimal("11190.8"),
                        currentReading = MeterReading(2, 1, 2, BigDecimal("11285.8"), LocalDate.of(2026, 12, 30)),
                    ),
                ),
                billingResult = sampleResult,
            ),
            onBack = {},
            onSelectTab = {},
            onOpenReadingSheet = {},
            onDismissReadingSheet = {},
            onReadingInputChanged = {},
            onSaveReading = {},
            onShareWhatsApp = {},
            onCopySummary = {},
            onRequestClosePeriod = {},
            onDismissCloseDialog = {},
            onConfirmClosePeriod = {},
        )
    }
}
