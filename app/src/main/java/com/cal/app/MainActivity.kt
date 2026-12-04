package com.cal.app

import android.Manifest
import android.app.Activity
import android.content.IntentSender
import android.content.pm.PackageManager
import android.os.Build
import android.os.Bundle
import androidx.activity.ComponentActivity
import androidx.activity.compose.BackHandler
import androidx.activity.compose.rememberLauncherForActivityResult
import androidx.activity.compose.setContent
import androidx.activity.enableEdgeToEdge
import androidx.activity.result.IntentSenderRequest
import androidx.activity.result.contract.ActivityResultContracts
import androidx.activity.viewModels
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.fillMaxSize
import androidx.compose.foundation.layout.padding
import androidx.compose.material3.AlertDialog
import androidx.compose.material3.Scaffold
import androidx.compose.material3.SnackbarHost
import androidx.compose.material3.SnackbarHostState
import androidx.compose.material3.Text
import androidx.compose.material3.TextButton
import androidx.compose.runtime.Composable
import androidx.compose.runtime.LaunchedEffect
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.remember
import androidx.compose.runtime.rememberCoroutineScope
import androidx.compose.runtime.setValue
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.core.content.ContextCompat
import androidx.lifecycle.compose.collectAsStateWithLifecycle
import com.cal.app.data.local.EventEntity
import com.cal.app.data.remote.AuthOutcome
import com.cal.app.ui.CalendarViewModel
import com.cal.app.ui.MainUiState
import com.cal.app.ui.components.FloatingBottomDock
import com.cal.app.ui.components.MainTab
import com.cal.app.ui.screens.AgendaScreen
import com.cal.app.ui.screens.CalendarScreen
import com.cal.app.ui.screens.CalendarsScreen
import com.cal.app.ui.screens.EventDetailsScreen
import com.cal.app.ui.screens.NewEventSheet
import com.cal.app.ui.screens.SearchScreen
import com.cal.app.ui.screens.WelcomeScreen
import com.cal.app.ui.theme.CalTheme
import com.cal.app.ui.theme.CalType
import com.cal.app.util.EventOccurrence
import kotlinx.coroutines.launch

private sealed interface OverlayRoute {
    data object None : OverlayRoute
    data class EventDetails(val occurrence: EventOccurrence) : OverlayRoute
    data class EditEvent(val event: EventEntity?) : OverlayRoute
}

class MainActivity : ComponentActivity() {

    private val viewModel: CalendarViewModel by viewModels {
        CalendarViewModel.Factory((application as CalendarApp).repository)
    }

    override fun onCreate(savedInstanceState: Bundle?) {
        super.onCreate(savedInstanceState)
        enableEdgeToEdge()

        setContent {
            val state by viewModel.uiState.collectAsStateWithLifecycle()
            val authManager = (application as CalendarApp).authManager
            val scope = rememberCoroutineScope()
            val snackbarHostState = remember { SnackbarHostState() }
            var overlay by remember { mutableStateOf<OverlayRoute>(OverlayRoute.None) }
            var showImportChoices by remember { mutableStateOf(false) }

            val authConsentLauncher = rememberLauncherForActivityResult(
                ActivityResultContracts.StartIntentSenderForResult()
            ) { result ->
                if (result.resultCode == Activity.RESULT_OK) {
                    when (val outcome = authManager.parseIntentResult(result.data)) {
                        is AuthOutcome.Authorized -> viewModel.onGoogleTokenAcquired(outcome.accessToken)
                        is AuthOutcome.Error -> viewModel.showMessage(outcome.message)
                        is AuthOutcome.NeedsConsent -> Unit
                    }
                } else {
                    viewModel.showMessage("Google sign-in cancelled — offline preview available")
                }
            }

            val icsPickerLauncher = rememberLauncherForActivityResult(
                ActivityResultContracts.OpenDocument()
            ) { uri ->
                if (uri != null) {
                    val content = runCatching {
                        contentResolver.openInputStream(uri)?.bufferedReader()?.use { it.readText() }
                    }.getOrNull()
                    if (!content.isNullOrBlank()) {
                        viewModel.importIcs(content, "Imported Calendar")
                    } else {
                        viewModel.showMessage("Could not read selected .ics file")
                    }
                }
            }

            val readCalendarPermissionLauncher = rememberLauncherForActivityResult(
                ActivityResultContracts.RequestPermission()
            ) { granted ->
                if (granted) {
                    viewModel.importDeviceCalendars()
                } else {
                    viewModel.showMessage("Calendar permission denied")
                }
            }

            val notificationPermissionLauncher = rememberLauncherForActivityResult(
                ActivityResultContracts.RequestPermission()
            ) { }

            LaunchedEffect(state.settings.onboardingCompleted) {
                if (state.settings.onboardingCompleted && Build.VERSION.SDK_INT >= 33) {
                    val perm = Manifest.permission.POST_NOTIFICATIONS
                    if (ContextCompat.checkSelfPermission(this@MainActivity, perm) != PackageManager.PERMISSION_GRANTED) {
                        notificationPermissionLauncher.launch(perm)
                    }
                }
            }

            LaunchedEffect(state.statusMessage) {
                state.statusMessage?.let { msg ->
                    snackbarHostState.showSnackbar(msg)
                    viewModel.clearMessage()
                }
            }

            fun startGoogleAuth() {
                scope.launch {
                    when (val outcome = authManager.authorize()) {
                        is AuthOutcome.Authorized -> viewModel.onGoogleTokenAcquired(outcome.accessToken)
                        is AuthOutcome.NeedsConsent -> {
                            try {
                                val req = IntentSenderRequest.Builder(outcome.pendingIntent.intentSender).build()
                                authConsentLauncher.launch(req)
                            } catch (e: IntentSender.SendIntentException) {
                                viewModel.showMessage("Unable to open Google sign-in: ${e.localizedMessage}")
                            }
                        }
                        is AuthOutcome.Error -> {
                            viewModel.completeOnboarding()
                            viewModel.showMessage("${outcome.message} Entering offline mode.")
                        }
                    }
                }
            }

            fun triggerDeviceImport() {
                val perm = Manifest.permission.READ_CALENDAR
                if (ContextCompat.checkSelfPermission(this@MainActivity, perm) == PackageManager.PERMISSION_GRANTED) {
                    viewModel.importDeviceCalendars()
                } else {
                    readCalendarPermissionLauncher.launch(perm)
                }
            }

            CalTheme(themeMode = state.settings.themeMode) {
                Scaffold(
                    snackbarHost = { SnackbarHost(snackbarHostState) }
                ) { _ ->
                    if (!state.settings.onboardingCompleted) {
                        WelcomeScreen(
                            onConnectGoogle = { startGoogleAuth() },
                            onImportCalendars = { showImportChoices = true },
                            onContinueOffline = { viewModel.completeOnboarding() }
                        )
                    } else {
                        MainHostContent(
                            state = state,
                            overlay = overlay,
                            onChangeOverlay = { overlay = it },
                            viewModel = viewModel,
                            onConnectGoogle = { startGoogleAuth() },
                            onImportIcs = { icsPickerLauncher.launch(arrayOf("text/calendar", "*/*")) },
                            onImportDevice = { triggerDeviceImport() }
                        )
                    }

                    if (showImportChoices) {
                        AlertDialog(
                            onDismissRequest = { showImportChoices = false },
                            title = { Text("Import calendars", style = CalType.title) },
                            text = {
                                Text(
                                    "Import events from a .ics file or read calendars already synced on this device.",
                                    style = CalType.bodyMedium
                                )
                            },
                            confirmButton = {
                                TextButton(onClick = {
                                    showImportChoices = false
                                    icsPickerLauncher.launch(arrayOf("text/calendar", "*/*"))
                                }) { Text("Choose .ics file") }
                            },
                            dismissButton = {
                                TextButton(onClick = {
                                    showImportChoices = false
                                    triggerDeviceImport()
                                }) { Text("Device calendars") }
                            }
                        )
                    }
                }
            }
        }
    }
}

@Composable
private fun MainHostContent(
    state: MainUiState,
    overlay: OverlayRoute,
    onChangeOverlay: (OverlayRoute) -> Unit,
    viewModel: CalendarViewModel,
    onConnectGoogle: () -> Unit,
    onImportIcs: () -> Unit,
    onImportDevice: () -> Unit
) {
    val calendarMap = remember(state.calendars) { state.calendars.associateBy { it.id } }

    BackHandler(enabled = overlay != OverlayRoute.None) {
        onChangeOverlay(OverlayRoute.None)
    }

    Box(modifier = Modifier.fillMaxSize()) {
        when (val currentOverlay = overlay) {
            OverlayRoute.None -> {
                when (state.selectedTab) {
                    MainTab.CALENDAR -> CalendarScreen(
                        state = state,
                        onSelectMode = viewModel::setCalendarMode,
                        onSelectDate = viewModel::selectDate,
                        onChangeMonth = viewModel::changeMonth,
                        onJumpToToday = viewModel::jumpToToday,
                        onEventClick = { onChangeOverlay(OverlayRoute.EventDetails(it)) }
                    )
                    MainTab.AGENDA -> AgendaScreen(
                        state = state,
                        onEventClick = { onChangeOverlay(OverlayRoute.EventDetails(it)) },
                        onSyncClick = onConnectGoogle
                    )
                    MainTab.CALENDARS -> CalendarsScreen(
                        state = state,
                        onToggleCalendar = viewModel::toggleCalendarVisibility,
                        onCreateCalendar = viewModel::createCalendar,
                        onDeleteCalendar = viewModel::deleteCalendar,
                        onConnectGoogle = onConnectGoogle,
                        onImportIcsClick = onImportIcs,
                        onImportDeviceClick = onImportDevice,
                        onWeekStartChange = viewModel::setWeekStartDay,
                        onShowHijriChange = viewModel::setShowHijriDates,
                        onShowWeekNumbersChange = viewModel::setShowWeekNumbers,
                        onThemeModeChange = viewModel::setThemeMode
                    )
                    MainTab.SEARCH -> SearchScreen(
                        state = state,
                        onEventClick = { onChangeOverlay(OverlayRoute.EventDetails(it)) }
                    )
                }

                FloatingBottomDock(
                    selectedTab = state.selectedTab,
                    onSelectTab = viewModel::selectTab,
                    onAddClick = { onChangeOverlay(OverlayRoute.EditEvent(null)) },
                    modifier = Modifier.align(Alignment.BottomCenter)
                )
            }

            is OverlayRoute.EventDetails -> {
                val occ = currentOverlay.occurrence
                val latestEvent = state.allEvents.firstOrNull { it.id == occ.event.id } ?: occ.event
                EventDetailsScreen(
                    event = latestEvent,
                    occurrenceStartMillis = occ.startMillis,
                    occurrenceEndMillis = occ.endMillis,
                    calendar = calendarMap[latestEvent.calendarId],
                    onBack = { onChangeOverlay(OverlayRoute.None) },
                    onEdit = { onChangeOverlay(OverlayRoute.EditEvent(latestEvent)) },
                    onDelete = {
                        viewModel.deleteEvent(latestEvent) {
                            onChangeOverlay(OverlayRoute.None)
                        }
                    }
                )
            }

            is OverlayRoute.EditEvent -> {
                NewEventSheet(
                    existingEvent = currentOverlay.event,
                    initialDate = state.selectedDate,
                    calendars = state.calendars,
                    isGoogleConnected = state.settings.isGoogleConnected,
                    onCheckConflicts = viewModel::findConflicts,
                    onCancel = { onChangeOverlay(OverlayRoute.None) },
                    onSave = { savedEvent, isNew, addMeet ->
                        viewModel.saveEvent(savedEvent, isNew, addMeet) {
                            onChangeOverlay(OverlayRoute.None)
                        }
                    }
                )
            }
        }
    }
}
