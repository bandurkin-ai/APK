package app.shlagbaum.call

import android.content.Intent
import android.os.Bundle
import android.widget.Toast
import androidx.activity.ComponentActivity
import androidx.lifecycle.lifecycleScope
import app.shlagbaum.MainActivity
import app.shlagbaum.data.GateRepository
import kotlinx.coroutines.flow.first
import kotlinx.coroutines.launch

/** Невидимая активити: звонок из виджета или ярлыка без открытия приложения. */
class CallActivity : ComponentActivity() {
    override fun onCreate(savedInstanceState: Bundle?) {
        super.onCreate(savedInstanceState)
        val id = intent?.data?.lastPathSegment
        val repo = GateRepository.get(this)
        lifecycleScope.launch {
            val gate = repo.gates.first().firstOrNull { it.id == id }
            val settings = repo.settings.first()
            when {
                gate == null -> toast("Шлагбаум не найден")
                !Caller.hasCallPermission(this@CallActivity) -> {
                    startActivity(Intent(this@CallActivity, MainActivity::class.java).addFlags(Intent.FLAG_ACTIVITY_NEW_TASK))
                    toast("Разрешите приложению звонить")
                }
                Caller.call(this@CallActivity, gate, settings) -> toast("Открываю «${gate.name}»")
                else -> toast("Не удалось позвонить")
            }
            finish()
        }
    }

    private fun toast(text: String) = Toast.makeText(applicationContext, text, Toast.LENGTH_SHORT).show()
}
