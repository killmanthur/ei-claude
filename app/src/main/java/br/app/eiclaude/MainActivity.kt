package br.app.eiclaude

import android.Manifest
import android.annotation.SuppressLint
import android.app.NotificationManager
import android.content.ComponentName
import android.content.Context
import android.content.Intent
import android.content.pm.PackageManager
import android.net.Uri
import android.os.Bundle
import android.os.PowerManager
import android.provider.Settings
import android.widget.Toast
import androidx.activity.ComponentActivity
import androidx.activity.compose.rememberLauncherForActivityResult
import androidx.activity.compose.setContent
import androidx.activity.enableEdgeToEdge
import androidx.activity.result.contract.ActivityResultContracts
import androidx.compose.foundation.isSystemInDarkTheme
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.rememberScrollState
import androidx.compose.foundation.verticalScroll
import androidx.compose.material3.Button
import androidx.compose.material3.Card
import androidx.compose.material3.LinearProgressIndicator
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.OutlinedButton
import androidx.compose.material3.RadioButton
import androidx.compose.material3.Scaffold
import androidx.compose.material3.SegmentedButton
import androidx.compose.material3.SegmentedButtonDefaults
import androidx.compose.material3.SingleChoiceSegmentedButtonRow
import androidx.compose.material3.Slider
import androidx.compose.material3.Switch
import androidx.compose.material3.Text
import androidx.compose.material3.TextButton
import androidx.compose.material3.dynamicDarkColorScheme
import androidx.compose.material3.dynamicLightColorScheme
import androidx.compose.runtime.Composable
import androidx.compose.runtime.LaunchedEffect
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableFloatStateOf
import androidx.compose.runtime.mutableIntStateOf
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.remember
import androidx.compose.runtime.setValue
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.platform.LocalContext
import androidx.compose.ui.res.stringResource
import androidx.compose.ui.unit.dp
import androidx.lifecycle.Lifecycle
import androidx.lifecycle.compose.LifecycleEventEffect
import androidx.lifecycle.compose.collectAsStateWithLifecycle
import kotlin.math.roundToInt

class MainActivity : ComponentActivity() {
    private var startRequested by mutableStateOf(false)

    override fun onCreate(savedInstanceState: Bundle?) {
        super.onCreate(savedInstanceState)
        enableEdgeToEdge()
        if (savedInstanceState == null) startRequested = intent.getBooleanExtra(EXTRA_START, false)
        setContent {
            val colors = if (isSystemInDarkTheme()) dynamicDarkColorScheme(this) else dynamicLightColorScheme(this)
            MaterialTheme(colors) { Home(startRequested) { startRequested = false } }
        }
    }

    override fun onNewIntent(intent: Intent) {
        super.onNewIntent(intent)
        startRequested = intent.getBooleanExtra(EXTRA_START, false)
    }

    companion object {
        const val EXTRA_START = "start"
    }
}

@Composable
private fun Home(startRequested: Boolean, onStartHandled: () -> Unit) {
    val context = LocalContext.current
    var refresh by remember { mutableIntStateOf(0) }
    LifecycleEventEffect(Lifecycle.Event.ON_RESUME) { refresh++ }
    val setup = remember(refresh) { Setup.read(context) }
    var phrase by remember { mutableStateOf(Prefs(context).phrase) }

    LaunchedEffect(startRequested, setup.mic) {
        if (startRequested && setup.mic) {
            ListenerService.start(context)
            onStartHandled()
        }
    }

    Scaffold { insets ->
        Column(
            Modifier.padding(insets).verticalScroll(rememberScrollState()).padding(16.dp),
            verticalArrangement = Arrangement.spacedBy(16.dp),
        ) {
            Text("Ei Claude", style = MaterialTheme.typography.headlineMedium)
            ListeningCard(setup, phrase) {
                phrase = it
                Prefs(context).phrase = it
                ListenerState.enrolling.value = null
                ListenerState.lastVoice.value = null
                // Se já estiver ouvindo, troca o detector na hora.
                if (ListenerState.status.value !in listOf(Status.OFF, Status.ERROR)) ListenerService.start(context)
            }
            VoiceTrainingCard(setup, phrase)
            SetupCard(setup) { refresh++ }
            VoiceCard(setup)
        }
    }
}

@Composable
private fun Section(title: String, content: @Composable () -> Unit) {
    Card(Modifier.fillMaxWidth()) {
        Column(Modifier.padding(16.dp), verticalArrangement = Arrangement.spacedBy(8.dp)) {
            Text(title, style = MaterialTheme.typography.titleMedium)
            content()
        }
    }
}

@Composable
private fun ListeningCard(setup: Setup, phrase: Phrase, onPhrase: (Phrase) -> Unit) {
    val context = LocalContext.current
    val prefs = remember { Prefs(context) }
    val status by ListenerState.status.collectAsStateWithLifecycle()
    val error by ListenerState.error.collectAsStateWithLifecycle()
    val level by ListenerState.level.collectAsStateWithLifecycle()
    val count by ListenerState.wakeCount.collectAsStateWithLifecycle()
    var screenOff by remember { mutableStateOf(prefs.listenScreenOff) }

    Section(status.label(context)) {
        error?.let { Text(it, color = MaterialTheme.colorScheme.error) }
        if (status == Status.LISTENING) LinearProgressIndicator({ level }, Modifier.fillMaxWidth())
        Text(stringResource(R.string.wake_count, count), style = MaterialTheme.typography.bodySmall)
        if (status == Status.OFF || status == Status.ERROR) {
            Button({
                // Depois de um erro o serviço antigo ainda existe; encerra antes de recomeçar.
                if (status == Status.ERROR) ListenerService.stop(context)
                ListenerService.start(context)
            }, enabled = setup.mic) { Text(stringResource(R.string.start)) }
            if (!setup.mic) Text(stringResource(R.string.mic_first), style = MaterialTheme.typography.bodySmall)
        } else {
            OutlinedButton({ ListenerService.stop(context) }) { Text(stringResource(R.string.stop)) }
        }
        Toggle(stringResource(R.string.screen_off_title), stringResource(R.string.screen_off_why), screenOff) {
            screenOff = it
            prefs.listenScreenOff = it
        }
        Text(stringResource(R.string.phrase_title))
        SingleChoiceSegmentedButtonRow(Modifier.fillMaxWidth()) {
            Phrase.entries.forEachIndexed { i, option ->
                SegmentedButton(
                    option == phrase, { if (option != phrase) onPhrase(option) },
                    SegmentedButtonDefaults.itemShape(i, Phrase.entries.size),
                    icon = {},
                ) { Text(option.text, maxLines = 1) }
            }
        }
        Text(stringResource(R.string.phrase_why), style = MaterialTheme.typography.bodySmall)
    }
}

@Composable
private fun Toggle(title: String, why: String, on: Boolean, onChange: (Boolean) -> Unit) {
    Row(verticalAlignment = Alignment.CenterVertically) {
        Column(Modifier.weight(1f)) {
            Text(title)
            Text(why, style = MaterialTheme.typography.bodySmall)
        }
        Switch(on, onChange)
    }
}

@Composable
private fun VoiceTrainingCard(setup: Setup, phrase: Phrase) {
    val context = LocalContext.current
    val prefs = remember { Prefs(context) }
    val status by ListenerState.status.collectAsStateWithLifecycle()
    val enrolling by ListenerState.enrolling.collectAsStateWithLifecycle()
    val enrollments by ListenerState.enrollments.collectAsStateWithLifecycle()
    val last by ListenerState.lastVoice.collectAsStateWithLifecycle()
    var trained by remember(enrollments, phrase) { mutableStateOf(prefs.voicePrint != null) }
    var only by remember(enrollments, phrase) { mutableStateOf(prefs.onlyMyVoice) }
    var threshold by remember(enrollments, phrase) { mutableFloatStateOf(prefs.voiceThreshold) }
    // Fora desta tela, a frase precisa voltar a abrir o Duet.
    LifecycleEventEffect(Lifecycle.Event.ON_STOP) { ListenerState.enrolling.value = null }

    Section(stringResource(R.string.voice_title)) {
        val done = enrolling
        if (done != null) {
            Text(
                if (status == Status.LISTENING)
                    stringResource(R.string.voice_say_n, phrase.text, done + 1, VoicePrint.SAMPLES)
                else status.label(context),
                style = MaterialTheme.typography.titleLarge,
            )
            LinearProgressIndicator({ done / VoicePrint.SAMPLES.toFloat() }, Modifier.fillMaxWidth())
            Text(
                stringResource(R.string.voice_tips),
                style = MaterialTheme.typography.bodySmall,
            )
            OutlinedButton({ ListenerState.enrolling.value = null }) { Text(stringResource(R.string.voice_cancel)) }
            return@Section
        }
        if (trained) {
            Toggle(stringResource(R.string.voice_only_title), stringResource(R.string.voice_only_why), only) {
                only = it
                prefs.onlyMyVoice = it
            }
            if (only) {
                Text(stringResource(R.string.voice_threshold, percent(threshold)))
                Slider(
                    threshold, { threshold = it },
                    valueRange = VoicePrint.MIN_THRESHOLD..VoicePrint.MAX_THRESHOLD,
                    onValueChangeFinished = { prefs.voiceThreshold = threshold },
                )
                Text(
                    last?.let { (score, ok) -> stringResource(if (ok) R.string.voice_last_ok else R.string.voice_last_no, percent(score)) }
                        ?: stringResource(R.string.voice_last_none, phrase.text),
                )
                Text(
                    stringResource(R.string.voice_adjust),
                    style = MaterialTheme.typography.bodySmall,
                )
            }
        } else {
            Text(stringResource(R.string.voice_intro, phrase.text, VoicePrint.SAMPLES))
        }
        Row(horizontalArrangement = Arrangement.spacedBy(8.dp)) {
            Button({
                ListenerState.enrolling.value = 0
                if (status == Status.ERROR) ListenerService.stop(context)
                if (status == Status.OFF || status == Status.ERROR) ListenerService.start(context)
            }, enabled = setup.mic) { Text(if (trained) stringResource(R.string.voice_retrain) else stringResource(R.string.voice_train)) }
            if (trained) {
                TextButton({
                    prefs.voicePrint = null
                    prefs.onlyMyVoice = false
                    trained = false
                }) { Text(stringResource(R.string.voice_delete)) }
            }
        }
    }
}

private fun percent(value: Float) = (value * 100).roundToInt().coerceAtLeast(0)

@SuppressLint("BatteryLife") // App pessoal: a escuta contínua é a função dele.
@Composable
private fun SetupCard(setup: Setup, onChanged: () -> Unit) {
    val context = LocalContext.current
    val ask = rememberLauncherForActivityResult(ActivityResultContracts.RequestPermission()) { onChanged() }
    val pkg = Uri.parse("package:${context.packageName}")

    Section(stringResource(R.string.setup_title)) {
        Step(stringResource(R.string.setup_mic), stringResource(R.string.setup_mic_why), setup.mic) {
            ask.launch(Manifest.permission.RECORD_AUDIO)
        }
        Step(stringResource(R.string.setup_notifications), stringResource(R.string.setup_notifications_why), setup.notifications) {
            ask.launch(Manifest.permission.POST_NOTIFICATIONS)
        }
        Step(stringResource(R.string.setup_overlay), stringResource(R.string.setup_overlay_why), setup.overlay) {
            context.open(Intent(Settings.ACTION_MANAGE_OVERLAY_PERMISSION, pkg))
        }
        Step(stringResource(R.string.setup_battery), stringResource(R.string.setup_battery_why), setup.battery) {
            context.open(Intent(Settings.ACTION_REQUEST_IGNORE_BATTERY_OPTIMIZATIONS, pkg))
        }
        Step(
            "Claude Duet",
            if (setup.target == DuetLauncher.CLAUDE) stringResource(R.string.setup_duet_missing) else stringResource(R.string.setup_duet_why),
            setup.target == DuetLauncher.DUET,
        ) {
            context.open(Intent(Intent.ACTION_VIEW, Uri.parse("https://play.google.com/store/apps/details?id=${DuetLauncher.DUET}")))
        }
    }
}

@Composable
private fun Step(title: String, why: String, done: Boolean, onClick: () -> Unit) {
    Row(verticalAlignment = Alignment.CenterVertically) {
        Column(Modifier.weight(1f)) {
            Text(title)
            Text(why, style = MaterialTheme.typography.bodySmall)
        }
        if (done) Text(stringResource(R.string.done), color = MaterialTheme.colorScheme.primary, modifier = Modifier.padding(12.dp))
        else TextButton(onClick) { Text(stringResource(R.string.fix)) }
    }
}

@Composable
private fun VoiceCard(setup: Setup) {
    val context = LocalContext.current
    val prefs = remember { Prefs(context) }
    val buttons by ListenerState.buttons.collectAsStateWithLifecycle()
    var chosenButton by remember { mutableStateOf(prefs.voiceButton) }
    var chosenEntry by remember { mutableStateOf(prefs.entryUri) }
    var entries by remember { mutableStateOf<List<Entry>?>(null) }

    Section(stringResource(R.string.direct_title)) {
        Button({ context.startActivity(Intent(context, WakeActivity::class.java).addFlags(Intent.FLAG_ACTIVITY_NEW_TASK)) }) {
            Text(stringResource(R.string.direct_test))
        }

        Text(stringResource(R.string.direct_option1), style = MaterialTheme.typography.titleSmall)
        Step(
            stringResource(R.string.a11y_step),
            stringResource(R.string.a11y_step_why),
            setup.accessibility,
        ) { context.open(Intent(Settings.ACTION_ACCESSIBILITY_SETTINGS)) }
        if (setup.accessibility) {
            Text(
                stringResource(R.string.buttons_help),
                style = MaterialTheme.typography.bodySmall,
            )
            OutlinedButton({
                if (VoiceButtonService.listButtons()) DuetLauncher.open(context)
                else Toast.makeText(context, R.string.buttons_restart, Toast.LENGTH_LONG).show()
            }) { Text(stringResource(R.string.buttons_list)) }
            val labels = (buttons.orEmpty() + chosenButton).filter { it.isNotEmpty() }.distinct()
            if (buttons?.isEmpty() == true) Text(stringResource(R.string.buttons_none))
            if (labels.isNotEmpty()) {
                (listOf("") + labels).forEach { label ->
                    Choice(label.ifEmpty { stringResource(R.string.buttons_auto) }, label == chosenButton) {
                        chosenButton = label
                        prefs.voiceButton = label
                    }
                }
            }
        }

        Text(stringResource(R.string.direct_option2), style = MaterialTheme.typography.titleSmall)
        Text(
            stringResource(R.string.entries_why),
            style = MaterialTheme.typography.bodySmall,
        )
        if (entries == null) {
            OutlinedButton({ entries = DuetLauncher.entries(context) }, enabled = setup.target != null) { Text(stringResource(R.string.entries_find)) }
        }
        entries?.let { list ->
            Choice(stringResource(R.string.entries_normal), chosenEntry.isEmpty()) { chosenEntry = ""; prefs.entryUri = "" }
            list.forEach { entry ->
                Row(verticalAlignment = Alignment.CenterVertically) {
                    Choice(entry.name, chosenEntry == entry.uri, Modifier.weight(1f)) {
                        chosenEntry = entry.uri
                        prefs.entryUri = entry.uri
                    }
                    TextButton({
                        if (!DuetLauncher.start(context, entry.uri)) {
                            Toast.makeText(context, R.string.entries_refused, Toast.LENGTH_SHORT).show()
                        }
                    }) { Text(stringResource(R.string.entries_test)) }
                }
            }
        }
    }
}

@Composable
private fun Choice(label: String, selected: Boolean, modifier: Modifier = Modifier, onClick: () -> Unit) {
    Row(modifier, verticalAlignment = Alignment.CenterVertically) {
        RadioButton(selected, onClick)
        Text(label)
    }
}

private fun Context.open(intent: Intent) {
    runCatching { startActivity(intent) }
        .onFailure { Toast.makeText(this, R.string.open_failed, Toast.LENGTH_SHORT).show() }
}

/** O que já está pronto no aparelho. */
private class Setup(
    val mic: Boolean,
    val notifications: Boolean,
    val overlay: Boolean,
    val battery: Boolean,
    val accessibility: Boolean,
    val target: String?,
) {
    companion object {
        fun read(context: Context) = Setup(
            mic = context.checkSelfPermission(Manifest.permission.RECORD_AUDIO) == PackageManager.PERMISSION_GRANTED,
            notifications = context.getSystemService(NotificationManager::class.java).areNotificationsEnabled(),
            overlay = Settings.canDrawOverlays(context),
            battery = context.getSystemService(PowerManager::class.java).isIgnoringBatteryOptimizations(context.packageName),
            accessibility = Settings.Secure.getString(
                context.contentResolver, Settings.Secure.ENABLED_ACCESSIBILITY_SERVICES,
            ).orEmpty().split(':').any {
                ComponentName.unflattenFromString(it) == ComponentName(context, VoiceButtonService::class.java)
            },
            target = DuetLauncher.target(context),
        )
    }
}
