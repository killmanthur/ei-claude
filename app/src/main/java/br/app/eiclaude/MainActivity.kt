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
            ListeningCard(setup)
            VoiceTrainingCard(setup)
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
private fun ListeningCard(setup: Setup) {
    val context = LocalContext.current
    val prefs = remember { Prefs(context) }
    val status by ListenerState.status.collectAsStateWithLifecycle()
    val error by ListenerState.error.collectAsStateWithLifecycle()
    val level by ListenerState.level.collectAsStateWithLifecycle()
    val count by ListenerState.wakeCount.collectAsStateWithLifecycle()
    var screenOff by remember { mutableStateOf(prefs.listenScreenOff) }
    var claudio by remember { mutableStateOf(prefs.acceptClaudio) }

    Section(status.label()) {
        error?.let { Text(it, color = MaterialTheme.colorScheme.error) }
        if (status == Status.LISTENING) LinearProgressIndicator({ level }, Modifier.fillMaxWidth())
        Text("Ativações desde que o app abriu: $count", style = MaterialTheme.typography.bodySmall)
        if (status == Status.OFF || status == Status.ERROR) {
            Button({
                // Depois de um erro o serviço antigo ainda existe; encerra antes de recomeçar.
                if (status == Status.ERROR) ListenerService.stop(context)
                ListenerService.start(context)
            }, enabled = setup.mic) { Text("Começar a ouvir") }
            if (!setup.mic) Text("Permita o microfone abaixo para começar.", style = MaterialTheme.typography.bodySmall)
        } else {
            OutlinedButton({ ListenerService.stop(context) }) { Text("Parar") }
        }
        Toggle("Ouvir com a tela apagada", "Gasta mais bateria. O celular ainda pede o desbloqueio.", screenOff) {
            screenOff = it
            prefs.listenScreenOff = it
        }
        Toggle(
            "Aceitar também “Cláudio”",
            "Ligue se ele não entender você. Vai abrir quando alguém disser esse nome. Pare e recomece a escuta para valer.",
            claudio,
        ) {
            claudio = it
            prefs.acceptClaudio = it
        }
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
private fun VoiceTrainingCard(setup: Setup) {
    val context = LocalContext.current
    val prefs = remember { Prefs(context) }
    val status by ListenerState.status.collectAsStateWithLifecycle()
    val enrolling by ListenerState.enrolling.collectAsStateWithLifecycle()
    val enrollments by ListenerState.enrollments.collectAsStateWithLifecycle()
    val last by ListenerState.lastVoice.collectAsStateWithLifecycle()
    var trained by remember(enrollments) { mutableStateOf(prefs.voicePrint != null) }
    var only by remember(enrollments) { mutableStateOf(prefs.onlyMyVoice) }
    var threshold by remember(enrollments) { mutableFloatStateOf(prefs.voiceThreshold) }
    // Fora desta tela, "Ei Claude" precisa voltar a abrir o Duet.
    LifecycleEventEffect(Lifecycle.Event.ON_STOP) { ListenerState.enrolling.value = null }

    Section("Sua voz") {
        val done = enrolling
        if (done != null) {
            Text(
                if (status == Status.LISTENING) "Diga “Ei Claude” (${done + 1} de ${VoicePrint.SAMPLES})" else status.label(),
                style = MaterialTheme.typography.titleLarge,
            )
            LinearProgressIndicator({ done / VoicePrint.SAMPLES.toFloat() }, Modifier.fillMaxWidth())
            Text(
                "Só você falando, em um lugar silencioso. Espere o número mudar antes de repetir. " +
                    "Varie: perto, com o braço esticado e com o celular na mesa.",
                style = MaterialTheme.typography.bodySmall,
            )
            OutlinedButton({ ListenerState.enrolling.value = null }) { Text("Cancelar treino") }
            return@Section
        }
        if (trained) {
            Toggle("Só abrir com a minha voz", "Barra a maioria das outras vozes, mas não é uma senha.", only) {
                only = it
                prefs.onlyMyVoice = it
            }
            if (only) {
                Text("Rigor: ${percent(threshold)} de semelhança")
                Slider(
                    threshold, { threshold = it },
                    valueRange = VoicePrint.MIN_THRESHOLD..VoicePrint.MAX_THRESHOLD,
                    onValueChangeFinished = { prefs.voiceThreshold = threshold },
                )
                Text(
                    last?.let { (score, ok) -> "Última voz: ${percent(score)} (${if (ok) "aceita" else "recusada"})" }
                        ?: "Diga “Ei Claude” para ver a semelhança aqui.",
                )
                Text(
                    "Se ele recusar você, diminua. Se aceitar outras pessoas, aumente.",
                    style = MaterialTheme.typography.bodySmall,
                )
            }
        } else {
            Text("Diga “Ei Claude” ${VoicePrint.SAMPLES} vezes para o app abrir só com a sua voz. Fica tudo no celular.")
        }
        Row(horizontalArrangement = Arrangement.spacedBy(8.dp)) {
            Button({
                ListenerState.enrolling.value = 0
                if (status == Status.ERROR) ListenerService.stop(context)
                if (status == Status.OFF || status == Status.ERROR) ListenerService.start(context)
            }, enabled = setup.mic) { Text(if (trained) "Treinar de novo" else "Treinar minha voz") }
            if (trained) {
                TextButton({
                    prefs.voicePrint = null
                    prefs.onlyMyVoice = false
                    trained = false
                }) { Text("Apagar minha voz") }
            }
        }
    }
}

private fun percent(value: Float) = "${(value * 100).roundToInt().coerceAtLeast(0)}%"

@SuppressLint("BatteryLife") // App pessoal: a escuta contínua é a função dele.
@Composable
private fun SetupCard(setup: Setup, onChanged: () -> Unit) {
    val context = LocalContext.current
    val ask = rememberLauncherForActivityResult(ActivityResultContracts.RequestPermission()) { onChanged() }
    val pkg = Uri.parse("package:${context.packageName}")

    Section("Preparação") {
        Step("Microfone", "Para ouvir a frase. O áudio não sai do celular.", setup.mic) {
            ask.launch(Manifest.permission.RECORD_AUDIO)
        }
        Step("Notificações", "Mostra quando a escuta está ligada.", setup.notifications) {
            ask.launch(Manifest.permission.POST_NOTIFICATIONS)
        }
        Step("Sobrepor a outros apps", "Sem isso o Android não deixa abrir o Duet sozinho.", setup.overlay) {
            context.open(Intent(Settings.ACTION_MANAGE_OVERLAY_PERMISSION, pkg))
        }
        Step("Bateria sem restrição", "Evita que o celular encerre a escuta.", setup.battery) {
            context.open(Intent(Settings.ACTION_REQUEST_IGNORE_BATTERY_OPTIMIZATIONS, pkg))
        }
        Step(
            "Claude Duet",
            if (setup.target == DuetLauncher.CLAUDE) "Duet não encontrado; vou abrir o app Claude." else "Precisa estar instalado e com login.",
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
        if (done) Text("Pronto", color = MaterialTheme.colorScheme.primary, modifier = Modifier.padding(12.dp))
        else TextButton(onClick) { Text("Resolver") }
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

    Section("Direto na conversa de voz") {
        Button({ context.startActivity(Intent(context, WakeActivity::class.java).addFlags(Intent.FLAG_ACTIVITY_NEW_TASK)) }) {
            Text("Testar abertura agora")
        }

        Text("Opção 1: tocar no botão de voz do Duet", style = MaterialTheme.typography.titleSmall)
        Step(
            "Acessibilidade (opcional)",
            "Deixa este app tocar no botão de voz por você. O Android avisa que ele pode ler a tela; ele só age dentro do Duet.",
            setup.accessibility,
        ) { context.open(Intent(Settings.ACTION_ACCESSIBILITY_SETTINGS)) }
        if (setup.accessibility) {
            Text(
                "Se ele não achar o botão sozinho, liste os botões: o Duet abre por 5 segundos e depois você volta aqui para escolher.",
                style = MaterialTheme.typography.bodySmall,
            )
            OutlinedButton({
                if (VoiceButtonService.listButtons()) DuetLauncher.open(context)
                else Toast.makeText(context, "Desligue e ligue a acessibilidade de novo.", Toast.LENGTH_LONG).show()
            }) { Text("Listar botões do Duet") }
            val labels = (buttons.orEmpty() + chosenButton).filter { it.isNotEmpty() }.distinct()
            if (buttons?.isEmpty() == true) Text("Nenhum botão com nome encontrado.")
            if (labels.isNotEmpty()) {
                (listOf("") + labels).forEach { label ->
                    Choice(label.ifEmpty { "Procurar sozinho" }, label == chosenButton) {
                        chosenButton = label
                        prefs.voiceButton = label
                    }
                }
            }
        }

        Text("Opção 2: entradas públicas do Duet", style = MaterialTheme.typography.titleSmall)
        Text(
            "Não há link oficial para a conversa de voz. Teste cada entrada e marque a que abrir a voz, se houver.",
            style = MaterialTheme.typography.bodySmall,
        )
        if (entries == null) {
            OutlinedButton({ entries = DuetLauncher.entries(context) }, enabled = setup.target != null) { Text("Procurar entradas") }
        }
        entries?.let { list ->
            Choice("Abrir normalmente", chosenEntry.isEmpty()) { chosenEntry = ""; prefs.entryUri = "" }
            list.forEach { entry ->
                Row(verticalAlignment = Alignment.CenterVertically) {
                    Choice(entry.name, chosenEntry == entry.uri, Modifier.weight(1f)) {
                        chosenEntry = entry.uri
                        prefs.entryUri = entry.uri
                    }
                    TextButton({
                        if (!DuetLauncher.start(context, entry.uri)) {
                            Toast.makeText(context, "O Duet recusou esta entrada.", Toast.LENGTH_SHORT).show()
                        }
                    }) { Text("Testar") }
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
        .onFailure { Toast.makeText(this, "Não consegui abrir essa tela.", Toast.LENGTH_SHORT).show() }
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
