/**
 * ARCHIVO: SealDepasNavHost.kt (Capa: ui/navigation/)
 *
 * ¿Para qué sirve?
 * Contiene el esqueleto principal de la app: la barra de navegación inferior (`NavigationBar`),
 * el `SnackbarHost` global (sobre la barra inferior) y el `NavHost` que cambia entre pantallas
 * con transiciones animadas suaves.
 *
 * Detalle importante:
 * La barra inferior se oculta con `AnimatedVisibility` cuando el usuario entra a una pantalla
 * secundaria como [PeriodDetailRoute], dejando espacio completo para la vista de detalle.
 *
 * Equivalencia en Flutter:
 * Un `Scaffold` raíz con `NavigationBar`, `ScaffoldMessenger` y `GoRouter`.
 */
package com.kev.sealdepas.ui.navigation

import androidx.compose.animation.AnimatedVisibility
import androidx.compose.animation.core.tween
import androidx.compose.animation.fadeIn
import androidx.compose.animation.fadeOut
import androidx.compose.animation.scaleIn
import androidx.compose.animation.slideInVertically
import androidx.compose.animation.slideOutVertically
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.outlined.Apartment
import androidx.compose.material.icons.outlined.Bolt
import androidx.compose.material.icons.rounded.Apartment
import androidx.compose.material.icons.rounded.Bolt
import androidx.compose.material3.Icon
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.NavigationBar
import androidx.compose.material3.NavigationBarItem
import androidx.compose.material3.Scaffold
import androidx.compose.material3.Snackbar
import androidx.compose.material3.SnackbarDuration
import androidx.compose.material3.SnackbarHost
import androidx.compose.material3.SnackbarHostState
import androidx.compose.material3.Text
import androidx.compose.runtime.Composable
import androidx.compose.runtime.getValue
import androidx.compose.runtime.remember
import androidx.compose.runtime.rememberCoroutineScope
import androidx.compose.ui.Modifier
import androidx.compose.ui.graphics.vector.ImageVector
import androidx.compose.ui.unit.dp
import androidx.navigation.NavDestination.Companion.hasRoute
import androidx.navigation.NavGraph.Companion.findStartDestination
import androidx.navigation.compose.NavHost
import androidx.navigation.compose.composable
import androidx.navigation.compose.currentBackStackEntryAsState
import androidx.navigation.compose.rememberNavController
import com.kev.sealdepas.ui.apartments.ApartmentsScreen
import com.kev.sealdepas.ui.perioddetail.PeriodDetailScreen
import com.kev.sealdepas.ui.periods.PeriodsScreen
import kotlinx.coroutines.launch

private data class TopLevelDestination(
    val route: Any,
    val label: String,
    val selectedIcon: ImageVector,
    val unselectedIcon: ImageVector,
)

private val topLevelDestinations = listOf(
    TopLevelDestination(
        route = PeriodsRoute,
        label = "Periodos",
        selectedIcon = Icons.Rounded.Bolt,
        unselectedIcon = Icons.Outlined.Bolt,
    ),
    TopLevelDestination(
        route = ApartmentsRoute,
        label = "Depas",
        selectedIcon = Icons.Rounded.Apartment,
        unselectedIcon = Icons.Outlined.Apartment,
    ),
)

/**
 * Composable raíz de navegación: coordina `NavHost`, la `NavigationBar` (visible solo en pestañas
 * principales) y un único `SnackbarHost` global compartido por todas las pantallas.
 */
@Composable
fun SealDepasNavHost() {
    val navController = rememberNavController()
    val backStackEntry by navController.currentBackStackEntryAsState()
    val currentDestination = backStackEntry?.destination
    val snackbarHostState = remember { SnackbarHostState() }
    val coroutineScope = rememberCoroutineScope()

    val isTopLevel = topLevelDestinations.any { destination ->
        currentDestination?.hasRoute(destination.route::class) == true
    }

    val showMessage: (String) -> Unit = remember(snackbarHostState, coroutineScope) {
        { message ->
            coroutineScope.launch {
                // Descarta un mensaje anterior si el usuario realiza varias acciones seguidas.
                snackbarHostState.currentSnackbarData?.dismiss()
                snackbarHostState.showSnackbar(
                    message = message,
                    duration = SnackbarDuration.Short,
                )
            }
        }
    }

    Scaffold(
        containerColor = MaterialTheme.colorScheme.background,
        snackbarHost = {
            SnackbarHost(hostState = snackbarHostState) { data ->
                Snackbar(
                    snackbarData = data,
                    shape = RoundedCornerShape(14.dp),
                    containerColor = MaterialTheme.colorScheme.inverseSurface,
                    contentColor = MaterialTheme.colorScheme.inverseOnSurface,
                )
            }
        },
        bottomBar = {
            AnimatedVisibility(
                visible = isTopLevel,
                enter = slideInVertically(tween(220)) { it } + fadeIn(tween(220)),
                exit = slideOutVertically(tween(180)) { it } + fadeOut(tween(180)),
            ) {
                NavigationBar(
                    containerColor = MaterialTheme.colorScheme.surfaceContainerLowest,
                ) {
                    topLevelDestinations.forEach { destination ->
                        val isSelected = currentDestination?.hasRoute(destination.route::class) == true
                        NavigationBarItem(
                            selected = isSelected,
                            onClick = {
                                navController.navigate(destination.route) {
                                    // Evita apilar copias repetidas al alternar entre pestañas.
                                    popUpTo(navController.graph.findStartDestination().id) {
                                        saveState = true
                                    }
                                    launchSingleTop = true
                                    restoreState = true
                                }
                            },
                            icon = {
                                Icon(
                                    imageVector = if (isSelected) destination.selectedIcon else destination.unselectedIcon,
                                    contentDescription = destination.label,
                                )
                            },
                            label = { Text(destination.label) },
                        )
                    }
                }
            }
        },
    ) { innerPadding ->
        NavHost(
            navController = navController,
            startDestination = PeriodsRoute,
            modifier = Modifier.padding(innerPadding),
            enterTransition = {
                fadeIn(animationSpec = tween(260)) + scaleIn(
                    initialScale = 0.97f,
                    animationSpec = tween(260),
                )
            },
            exitTransition = { fadeOut(animationSpec = tween(180)) },
            popEnterTransition = {
                fadeIn(animationSpec = tween(260)) + scaleIn(
                    initialScale = 0.97f,
                    animationSpec = tween(260),
                )
            },
            popExitTransition = { fadeOut(animationSpec = tween(180)) },
        ) {
            composable<PeriodsRoute> {
                PeriodsScreen(
                    onOpenPeriod = { period ->
                        navController.navigate(PeriodDetailRoute(periodId = period.id))
                    },
                    onShowMessage = showMessage,
                )
            }
            composable<ApartmentsRoute> {
                ApartmentsScreen(onShowMessage = showMessage)
            }
            composable<PeriodDetailRoute> {
                PeriodDetailScreen(
                    onBack = { navController.popBackStack() },
                    onShowMessage = showMessage,
                )
            }
        }
    }
}
