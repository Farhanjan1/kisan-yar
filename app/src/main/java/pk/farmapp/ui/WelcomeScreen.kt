package pk.farmapp.ui

import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.PaddingValues
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.Spacer
import androidx.compose.foundation.layout.fillMaxSize
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.height
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.rememberScrollState
import androidx.compose.foundation.verticalScroll
import androidx.compose.material3.Button
import androidx.compose.material3.OutlinedButton
import androidx.compose.material3.Text
import androidx.compose.material3.TextButton
import androidx.compose.runtime.Composable
import androidx.compose.runtime.collectAsState
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.remember
import androidx.compose.runtime.setValue
import androidx.compose.ui.Modifier
import androidx.compose.ui.unit.dp
import androidx.compose.ui.unit.sp
import pk.farmapp.data.FarmViewModel

private fun w(lang: String, k: String): String {
    val ru = lang == "ru"
    return when (k) {
        "title" -> if (ru) "Kisan Yar mein khush aamdeed" else "کسان یار میں خوش آمدید"
        "sub" -> if (ru) "Apni kheti ka hisaab, ek jagah" else "اپنی کھیتی کا حساب، ایک جگہ"
        "lang" -> if (ru) "Zaban chunein" else "زبان منتخب کریں"
        "name" -> if (ru) "Aap ka naam" else "آپ کا نام"
        "farm" -> if (ru) "Farm ka naam (zaroori nahi)" else "فارم کا نام (ضروری نہیں)"
        "start" -> if (ru) "Shuru karein" else "شروع کریں"
        "demo" -> if (ru) "Pehle demo data dekhein" else "پہلے ڈیمو ڈیٹا دیکھیں"
        else -> k
    }
}

/** First screen on a fresh install: language + farmer name, then an empty, ready-to-use app. */
@Composable
fun WelcomeScreen(vm: FarmViewModel) {
    val state by vm.state.collectAsState()
    val s = state.settings
    val lang = s.language
    var name by remember { mutableStateOf("") }
    var farm by remember { mutableStateOf("") }
    val langs = listOf("ur" to "اردو", "pa" to "پنجابی", "sk" to "سرائیکی", "ru" to "Roman")

    Column(
        Modifier.fillMaxSize().verticalScroll(rememberScrollState()).padding(20.dp),
        verticalArrangement = Arrangement.spacedBy(8.dp)
    ) {
        VipHeader(w(lang, "title"), w(lang, "sub"), s.theme)
        Spacer(Modifier.height(8.dp))
        Text(w(lang, "lang"), fontSize = 14.sp)
        Row(Modifier.fillMaxWidth(), horizontalArrangement = Arrangement.spacedBy(6.dp)) {
            langs.forEach { (code, label) ->
                val pick = { vm.updateSettings(s.copy(language = code)) }
                if (s.language == code) {
                    Button(onClick = pick, modifier = Modifier.weight(1f), contentPadding = PaddingValues(horizontal = 4.dp)) {
                        Text(label, fontSize = 13.sp, maxLines = 1)
                    }
                } else {
                    OutlinedButton(onClick = pick, modifier = Modifier.weight(1f), contentPadding = PaddingValues(horizontal = 4.dp)) {
                        Text(label, fontSize = 13.sp, maxLines = 1)
                    }
                }
            }
        }
        Field(w(lang, "name"), name, { name = it })
        Field(w(lang, "farm"), farm, { farm = it })
        Spacer(Modifier.height(8.dp))
        GreenButton(w(lang, "start"), onClick = { vm.completeOnboarding(name.trim(), farm.trim()) })
        TextButton(onClick = { vm.loadDemo(name.trim(), farm.trim()) }, modifier = Modifier.fillMaxWidth()) {
            Text(w(lang, "demo"))
        }
    }
}
