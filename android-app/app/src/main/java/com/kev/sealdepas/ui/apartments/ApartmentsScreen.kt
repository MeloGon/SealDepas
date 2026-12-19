/**
 * ARCHIVO: ApartmentsScreen.kt (Capa: ui/apartments/)
 *
 * ¿Para qué sirve?
 * Dibuja la pantalla de gestión de Departamentos en Jetpack Compose (Material 3):
 * lista de depas con sus medidores, resumen superior, estado vacío animado, tarjeta interactiva
 * con animaciones fluidas y una hoja inferior (`ModalBottomSheet`) para crear o editar depas.
 *
 * Patrones clave de Compose que verás aquí:
 * - State Hoisting: `ApartmentsScreen` se conecta a Hilt/ViewModel, y `ApartmentsContent` solo
 *   recibe estado + callbacks (así se puede previsualizar con `@Preview` sin base de datos).
 * - `collectAsStateWithLifecycle()`: escucha el `StateFlow` del ViewModel respetando el ciclo
 *   de vida de Android (como un `StreamBuilder` inteligente).
 * - Animaciones nativas: `AnimatedContent`, `AnimatedVisibility`, `animateItem()`,
 *   `animateColorAsState`, `animateFloatAsState` y `rememberInfiniteTransition`.
 *
 * Equivalencia en Flutter:
 * Un `Scaffold` con `ListView.builder`, `AnimatedSwitcher`, `AnimatedOpacity`,
 * `FloatingActionButton.extended` y `showModalBottomSheet`.
 */
package com.kev.sealdepas.ui.apartments

import androidx.compose.animation.AnimatedContent
import androidx.compose.animation.AnimatedVisibility
import androidx.compose.animation.animateColorAsState
import androidx.compose.animation.animateContentSize
import androidx.compose.animation.core.FastOutSlowInEasing
import androidx.compose.animation.core.RepeatMode
import androidx.compose.animation.core.Spring
import androidx.compose.animation.core.animateFloat
import androidx.compose.animation.core.animateFloatAsState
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
import androidx.compose.material.icons.rounded.Add
import androidx.compose.material.icons.rounded.Apartment
import androidx.compose.material.icons.rounded.Bolt
import androidx.compose.material.icons.rounded.Edit
import androidx.compose.material.icons.rounded.FormatListNumbered
import androidx.compose.material.icons.rounded.QrCode2
import androidx.compose.material.icons.rounded.Speed
import androidx.compose.material3.Button
import androidx.compose.material3.CircularProgressIndicator
import androidx.compose.material3.ExperimentalMaterial3Api
import androidx.compose.material3.ExtendedFloatingActionButton
import androidx.compose.material3.HorizontalDivider
import androidx.compose.material3.Icon
import androidx.compose.material3.IconButton
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.ModalBottomSheet
import androidx.compose.material3.OutlinedTextField
import androidx.compose.material3.Scaffold
import androidx.compose.material3.SheetValue
import androidx.compose.material3.Surface
import androidx.compose.material3.Switch
import androidx.compose.material3.Text
import androidx.compose.material3.TextButton
import androidx.compose.material3.rememberBottomSheetState
import androidx.compose.runtime.Composable
import androidx.compose.runtime.LaunchedEffect
import androidx.compose.runtime.derivedStateOf
import androidx.compose.runtime.getValue
import androidx.compose.runtime.remember
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.draw.alpha
import androidx.compose.ui.draw.clip
import androidx.compose.ui.draw.scale
import androidx.compose.ui.graphics.Brush
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.text.input.KeyboardCapitalization
import androidx.compose.ui.text.input.KeyboardType
import androidx.compose.ui.text.style.TextAlign
import androidx.compose.ui.text.style.TextOverflow
import androidx.compose.ui.tooling.preview.Preview
import androidx.compose.ui.unit.dp
import androidx.hilt.lifecycle.viewmodel.compose.hiltViewModel
import androidx.lifecycle.compose.collectAsStateWithLifecycle
import com.kev.sealdepas.domain.Apartment
import com.kev.sealdepas.ui.theme.SealDepasTheme
import java.math.BigDecimal
import java.time.LocalDate
import java.time.format.DateTimeFormatter

private val dateFormatter: DateTimeFormatter = DateTimeFormatter.ofPattern("dd/MM/yyyy")

/**
 * Punto de entrada conectado a Hilt (`hiltViewModel()`): recolecta el `StateFlow` del ViewModel
 * y delega el dibujado puro a [ApartmentsContent] (patrón State Hoisting).
 */
@Composable
fun ApartmentsScreen(
    onShowMessage: (String) -> Unit,
    viewModel: ApartmentsViewModel = hiltViewModel(),
) {
    val uiState by viewModel.uiState.collectAsStateWithLifecycle()

    // `LaunchedEffect` corre cada vez que cambia `snackbarMessage` y delega al Snackbar raíz.
    LaunchedEffect(uiState.snackbarMessage) {
        val message = uiState.snackbarMessage ?: return@LaunchedEffect
        onShowMessage(message)
        viewModel.onSnackbarShown()
    }

    ApartmentsContent(
        uiState = uiState,
        onOpenCreateSheet = viewModel::onOpenCreateSheet,
        onOpenEditSheet = viewModel::onOpenEditSheet,
        onToggleActive = viewModel::onToggleActive,
        onDismissSheet = viewModel::onDismissSheet,
        onNameChanged = viewModel::onNameChanged,
        onOrderChanged = viewModel::onOrderChanged,
        onMeterSerialChanged = viewModel::onMeterSerialChanged,
        onInitialReadingChanged = viewModel::onInitialReadingChanged,
        onSaveApartment = viewModel::onSaveApartment,
    )
}

@OptIn(ExperimentalMaterial3Api::class)
@Composable
private fun ApartmentsContent(
    uiState: ApartmentsUiState,
    onOpenCreateSheet: () -> Unit,
    onOpenEditSheet: (Apartment) -> Unit,
    onToggleActive: (Apartment) -> Unit,
    onDismissSheet: () -> Unit,
    onNameChanged: (String) -> Unit,
    onOrderChanged: (String) -> Unit,
    onMeterSerialChanged: (String) -> Unit,
    onInitialReadingChanged: (String) -> Unit,
    onSaveApartment: () -> Unit,
) {
    val listState = rememberLazyListState()
    // El botón flotante se contrae suavemente cuando haces scroll hacia abajo.
    val isFabExpanded by remember {
        derivedStateOf { listState.firstVisibleItemIndex == 0 && listState.firstVisibleItemScrollOffset < 40 }
    }

    Scaffold(
        containerColor = MaterialTheme.colorScheme.background,
        // El Scaffold raíz en SealDepasNavHost ya aplica los insets del sistema y la barra inferior.
        contentWindowInsets = WindowInsets(0, 0, 0, 0),
        floatingActionButton = {
            if (uiState.apartments.isNotEmpty()) {
                ExtendedFloatingActionButton(
                    onClick = onOpenCreateSheet,
                    expanded = isFabExpanded,
                    icon = { Icon(Icons.Rounded.Add, contentDescription = null) },
                    text = { Text("Nuevo depa") },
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
            ApartmentsHeaderBanner(
                totalCount = uiState.apartments.size,
                activeCount = uiState.activeCount,
            )

            AnimatedContent(
                targetState = when {
                    uiState.isLoading -> ApartmentsBodyState.LOADING
                    uiState.apartments.isEmpty() -> ApartmentsBodyState.EMPTY
                    else -> ApartmentsBodyState.LIST
                },
                transitionSpec = {
                    (fadeIn(tween(280)) + scaleIn(initialScale = 0.96f, animationSpec = tween(280)))
                        .togetherWith(fadeOut(tween(180)))
                },
                label = "apartments_body_transition",
                modifier = Modifier.weight(1f),
            ) { bodyState ->
                when (bodyState) {
                    ApartmentsBodyState.LOADING -> {
                        Box(
                            modifier = Modifier.fillMaxSize(),
                            contentAlignment = Alignment.Center,
                        ) {
                            CircularProgressIndicator()
                        }
                    }

                    ApartmentsBodyState.EMPTY -> {
                        EmptyApartmentsState(onAddFirst = onOpenCreateSheet)
                    }

                    ApartmentsBodyState.LIST -> {
                        LazyColumn(
                            state = listState,
                            contentPadding = PaddingValues(
                                start = 16.dp,
                                end = 16.dp,
                                top = 16.dp,
                                bottom = 96.dp,
                            ),
                            verticalArrangement = Arrangement.spacedBy(12.dp),
                            modifier = Modifier.fillMaxSize(),
                        ) {
                            items(
                                items = uiState.apartments,
                                key = { it.id },
                            ) { apartment ->
                                ApartmentCard(
                                    apartment = apartment,
                                    onEdit = { onOpenEditSheet(apartment) },
                                    onToggleActive = { onToggleActive(apartment) },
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
        // Deshabilitamos `PartiallyExpanded` para que el sheet abra completo y el teclado nunca tape los campos.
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
            ApartmentFormSheetContent(
                form = formSheet,
                onNameChanged = onNameChanged,
                onOrderChanged = onOrderChanged,
                onMeterSerialChanged = onMeterSerialChanged,
                onInitialReadingChanged = onInitialReadingChanged,
                onDismiss = onDismissSheet,
                onSave = onSaveApartment,
            )
        }
    }
}

private enum class ApartmentsBodyState {
    LOADING,
    EMPTY,
    LIST,
}

@Composable
private fun ApartmentsHeaderBanner(
    totalCount: Int,
    activeCount: Int,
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
                    text = "Departamentos",
                    style = MaterialTheme.typography.headlineMedium,
                    color = MaterialTheme.colorScheme.onPrimary,
                )
                Spacer(modifier = Modifier.height(4.dp))
                Text(
                    text = "Medidores independientes y lecturas base",
                    style = MaterialTheme.typography.bodyMedium,
                    color = MaterialTheme.colorScheme.onPrimary.copy(alpha = 0.85f),
                )
            }

            Spacer(modifier = Modifier.width(12.dp))

            // Contador animado que hace transición suave cuando cambia el número de depas activos.
            Surface(
                color = Color.White.copy(alpha = 0.16f),
                shape = RoundedCornerShape(18.dp),
            ) {
                Column(
                    modifier = Modifier.padding(horizontal = 14.dp, vertical = 10.dp),
                    horizontalAlignment = Alignment.CenterHorizontally,
                ) {
                    AnimatedContent(
                        targetState = activeCount,
                        label = "active_count_anim",
                    ) { count ->
                        Text(
                            text = count.toString(),
                            style = MaterialTheme.typography.headlineMedium,
                            color = MaterialTheme.colorScheme.onPrimary,
                        )
                    }
                    Text(
                        text = if (totalCount == 1) "activo" else "activos",
                        style = MaterialTheme.typography.labelMedium,
                        color = MaterialTheme.colorScheme.onPrimary.copy(alpha = 0.9f),
                    )
                }
            }
        }
    }
}

/** Tarjeta de un departamento: anima opacidad y color del badge al activar o desactivar. */
@Composable
private fun ApartmentCard(
    apartment: Apartment,
    onEdit: () -> Unit,
    onToggleActive: () -> Unit,
    modifier: Modifier = Modifier,
) {
    // Animaciones suaves al activar/desactivar un departamento.
    val cardAlpha by animateFloatAsState(
        targetValue = if (apartment.isActive) 1f else 0.62f,
        animationSpec = tween(240),
        label = "card_alpha",
    )
    val badgeBackground by animateColorAsState(
        targetValue = if (apartment.isActive) {
            MaterialTheme.colorScheme.primaryContainer
        } else {
            MaterialTheme.colorScheme.surfaceVariant
        },
        animationSpec = tween(240),
        label = "badge_bg",
    )
    val badgeTextColor by animateColorAsState(
        targetValue = if (apartment.isActive) {
            MaterialTheme.colorScheme.onPrimaryContainer
        } else {
            MaterialTheme.colorScheme.onSurfaceVariant
        },
        animationSpec = tween(240),
        label = "badge_text",
    )

    Surface(
        onClick = onEdit,
        shape = RoundedCornerShape(20.dp),
        color = MaterialTheme.colorScheme.surfaceContainerLowest,
        border = BorderStroke(1.dp, MaterialTheme.colorScheme.outlineVariant),
        shadowElevation = if (apartment.isActive) 1.dp else 0.dp,
        modifier = modifier
            .fillMaxWidth()
            .alpha(cardAlpha)
            .animateContentSize(spring(stiffness = Spring.StiffnessMediumLow)),
    ) {
        Column(modifier = Modifier.padding(16.dp)) {
            Row(
                modifier = Modifier.fillMaxWidth(),
                verticalAlignment = Alignment.CenterVertically,
            ) {
                Box(
                    modifier = Modifier
                        .size(44.dp)
                        .clip(RoundedCornerShape(14.dp))
                        .background(badgeBackground),
                    contentAlignment = Alignment.Center,
                ) {
                    Text(
                        text = "#${apartment.displayOrder}",
                        style = MaterialTheme.typography.titleMedium,
                        fontWeight = FontWeight.Bold,
                        color = badgeTextColor,
                    )
                }

                Spacer(modifier = Modifier.width(12.dp))

                Column(modifier = Modifier.weight(1f)) {
                    Text(
                        text = apartment.name,
                        style = MaterialTheme.typography.titleMedium,
                        color = MaterialTheme.colorScheme.onSurface,
                        maxLines = 1,
                        overflow = TextOverflow.Ellipsis,
                    )
                    Spacer(modifier = Modifier.height(2.dp))
                    Text(
                        text = if (apartment.meterSerial.isNullOrBlank()) {
                            "Sin serie de medidor registrada"
                        } else {
                            "Serie: ${apartment.meterSerial}"
                        },
                        style = MaterialTheme.typography.bodyMedium,
                        color = MaterialTheme.colorScheme.onSurfaceVariant,
                        maxLines = 1,
                        overflow = TextOverflow.Ellipsis,
                    )
                }

                IconButton(onClick = onEdit) {
                    Icon(
                        imageVector = Icons.Rounded.Edit,
                        contentDescription = "Editar ${apartment.name}",
                        tint = MaterialTheme.colorScheme.primary,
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
                Row(verticalAlignment = Alignment.CenterVertically) {
                    Surface(
                        color = MaterialTheme.colorScheme.secondaryContainer,
                        shape = RoundedCornerShape(10.dp),
                    ) {
                        Row(
                            modifier = Modifier.padding(horizontal = 10.dp, vertical = 6.dp),
                            verticalAlignment = Alignment.CenterVertically,
                        ) {
                            Icon(
                                imageVector = Icons.Rounded.Speed,
                                contentDescription = null,
                                tint = MaterialTheme.colorScheme.secondary,
                                modifier = Modifier.size(16.dp),
                            )
                            Spacer(modifier = Modifier.width(6.dp))
                            Text(
                                text = "${apartment.initialReading.stripTrailingZeros().toPlainString()} kWh",
                                style = MaterialTheme.typography.labelLarge.copy(
                                    fontFeatureSettings = "tnum",
                                ),
                                color = MaterialTheme.colorScheme.onSecondaryContainer,
                            )
                        }
                    }

                    Spacer(modifier = Modifier.width(10.dp))

                    Text(
                        text = "desde ${apartment.initialDate.format(dateFormatter)}",
                        style = MaterialTheme.typography.labelMedium,
                        color = MaterialTheme.colorScheme.onSurfaceVariant,
                    )
                }

                Switch(
                    checked = apartment.isActive,
                    onCheckedChange = { onToggleActive() },
                )
            }
        }
    }
}

@Composable
private fun EmptyApartmentsState(
    onAddFirst: () -> Unit,
) {
    // Pulso suave infinito en el ícono para dar vida al estado vacío sin distraer.
    val infiniteTransition = rememberInfiniteTransition(label = "empty_pulse")
    val pulseScale by infiniteTransition.animateFloat(
        initialValue = 1f,
        targetValue = 1.07f,
        animationSpec = infiniteRepeatable(
            animation = tween(1400, easing = FastOutSlowInEasing),
            repeatMode = RepeatMode.Reverse,
        ),
        label = "pulse_scale",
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
                .background(MaterialTheme.colorScheme.primaryContainer),
            contentAlignment = Alignment.Center,
        ) {
            Icon(
                imageVector = Icons.Rounded.Apartment,
                contentDescription = null,
                tint = MaterialTheme.colorScheme.primary,
                modifier = Modifier.size(46.dp),
            )
        }

        Spacer(modifier = Modifier.height(22.dp))

        Text(
            text = "Aún no hay departamentos",
            style = MaterialTheme.typography.titleLarge,
            color = MaterialTheme.colorScheme.onBackground,
            textAlign = TextAlign.Center,
        )

        Spacer(modifier = Modifier.height(8.dp))

        Text(
            text = "Registra cada departamento con su lectura inicial del medidor LCD para empezar a repartir el recibo de luz.",
            style = MaterialTheme.typography.bodyMedium,
            color = MaterialTheme.colorScheme.onSurfaceVariant,
            textAlign = TextAlign.Center,
        )

        Spacer(modifier = Modifier.height(24.dp))

        Button(
            onClick = onAddFirst,
            shape = RoundedCornerShape(14.dp),
            contentPadding = PaddingValues(horizontal = 24.dp, vertical = 14.dp),
        ) {
            Icon(Icons.Rounded.Add, contentDescription = null)
            Spacer(modifier = Modifier.width(8.dp))
            Text("Agregar primer departamento")
        }
    }
}

/** Contenido del `ModalBottomSheet` de creación/edición; se abre expandido para evitar que el teclado lo tape. */
@Composable
private fun ApartmentFormSheetContent(
    form: ApartmentFormState,
    onNameChanged: (String) -> Unit,
    onOrderChanged: (String) -> Unit,
    onMeterSerialChanged: (String) -> Unit,
    onInitialReadingChanged: (String) -> Unit,
    onDismiss: () -> Unit,
    onSave: () -> Unit,
) {
    Column(
        modifier = Modifier
            .fillMaxWidth()
            .verticalScroll(rememberScrollState())
            .imePadding()
            .padding(horizontal = 24.dp)
            .padding(bottom = 24.dp),
    ) {
        Text(
            text = if (form.isEditing) "Editar departamento" else "Nuevo departamento",
            style = MaterialTheme.typography.titleLarge,
            color = MaterialTheme.colorScheme.onSurface,
        )
        Spacer(modifier = Modifier.height(4.dp))
        Text(
            text = if (form.isEditing) {
                "Si cambiaste el medidor, actualiza la serie y la nueva lectura inicial."
            } else {
                "Esta lectura inicial servirá como punto de partida para el primer mes."
            },
            style = MaterialTheme.typography.bodyMedium,
            color = MaterialTheme.colorScheme.onSurfaceVariant,
        )

        Spacer(modifier = Modifier.height(20.dp))

        OutlinedTextField(
            value = form.name,
            onValueChange = onNameChanged,
            label = { Text("Nombre del departamento") },
            placeholder = { Text("Ej. Depa 1, 2do piso") },
            leadingIcon = { Icon(Icons.Rounded.Apartment, contentDescription = null) },
            isError = form.nameError != null,
            singleLine = true,
            keyboardOptions = KeyboardOptions(capitalization = KeyboardCapitalization.Sentences),
            shape = RoundedCornerShape(14.dp),
            modifier = Modifier.fillMaxWidth(),
        )
        FieldErrorText(error = form.nameError)

        Spacer(modifier = Modifier.height(14.dp))

        Row(
            modifier = Modifier.fillMaxWidth(),
            horizontalArrangement = Arrangement.spacedBy(12.dp),
        ) {
            Column(modifier = Modifier.weight(0.42f)) {
                OutlinedTextField(
                    value = form.displayOrderInput,
                    onValueChange = onOrderChanged,
                    label = { Text("Orden") },
                    leadingIcon = { Icon(Icons.Rounded.FormatListNumbered, contentDescription = null) },
                    isError = form.orderError != null,
                    singleLine = true,
                    keyboardOptions = KeyboardOptions(keyboardType = KeyboardType.Number),
                    shape = RoundedCornerShape(14.dp),
                    modifier = Modifier.fillMaxWidth(),
                )
                FieldErrorText(error = form.orderError)
            }

            Column(modifier = Modifier.weight(0.58f)) {
                OutlinedTextField(
                    value = form.initialReadingInput,
                    onValueChange = onInitialReadingChanged,
                    label = { Text("Lectura inicial") },
                    placeholder = { Text("Ej. 6924.8") },
                    suffix = { Text("kWh") },
                    leadingIcon = { Icon(Icons.Rounded.Speed, contentDescription = null) },
                    isError = form.readingError != null,
                    singleLine = true,
                    keyboardOptions = KeyboardOptions(keyboardType = KeyboardType.Decimal),
                    shape = RoundedCornerShape(14.dp),
                    modifier = Modifier.fillMaxWidth(),
                )
                FieldErrorText(error = form.readingError)
            }
        }

        Spacer(modifier = Modifier.height(14.dp))

        OutlinedTextField(
            value = form.meterSerial,
            onValueChange = onMeterSerialChanged,
            label = { Text("Serie del medidor (opcional)") },
            placeholder = { Text("Ej. 1707162103") },
            supportingText = { Text("Ayuda a detectar fotos cruzadas al escanear medidores.") },
            leadingIcon = { Icon(Icons.Rounded.QrCode2, contentDescription = null) },
            singleLine = true,
            shape = RoundedCornerShape(14.dp),
            modifier = Modifier.fillMaxWidth(),
        )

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
                Text(if (form.isEditing) "Guardar cambios" else "Guardar")
            }
        }
    }
}

@Composable
private fun FieldErrorText(error: String?) {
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
private fun ApartmentsContentPreview() {
    SealDepasTheme {
        ApartmentsContent(
            uiState = ApartmentsUiState(
                isLoading = false,
                apartments = listOf(
                    Apartment(
                        id = 1,
                        name = "Depa 1",
                        displayOrder = 1,
                        meterSerial = "1707162103",
                        initialReading = BigDecimal("6924.8"),
                        initialDate = LocalDate.of(2026, 12, 1),
                        isActive = true,
                    ),
                    Apartment(
                        id = 2,
                        name = "Depa 2",
                        displayOrder = 2,
                        meterSerial = "1707161762",
                        initialReading = BigDecimal("2554.04"),
                        initialDate = LocalDate.of(2026, 12, 1),
                        isActive = true,
                    ),
                    Apartment(
                        id = 3,
                        name = "Depa 3 (Desocupado)",
                        displayOrder = 3,
                        meterSerial = null,
                        initialReading = BigDecimal("14530.0"),
                        initialDate = LocalDate.of(2026, 11, 15),
                        isActive = false,
                    ),
                ),
            ),
            onOpenCreateSheet = {},
            onOpenEditSheet = {},
            onToggleActive = {},
            onDismissSheet = {},
            onNameChanged = {},
            onOrderChanged = {},
            onMeterSerialChanged = {},
            onInitialReadingChanged = {},
            onSaveApartment = {},
        )
    }
}

@Preview(showBackground = true)
@Composable
private fun ApartmentsEmptyPreview() {
    SealDepasTheme {
        ApartmentsContent(
            uiState = ApartmentsUiState(isLoading = false, apartments = emptyList()),
            onOpenCreateSheet = {},
            onOpenEditSheet = {},
            onToggleActive = {},
            onDismissSheet = {},
            onNameChanged = {},
            onOrderChanged = {},
            onMeterSerialChanged = {},
            onInitialReadingChanged = {},
            onSaveApartment = {},
        )
    }
}
