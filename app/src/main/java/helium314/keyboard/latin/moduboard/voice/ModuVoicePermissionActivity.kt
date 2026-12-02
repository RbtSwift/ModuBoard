// SPDX-License-Identifier: GPL-3.0-only
package helium314.keyboard.latin.moduboard.voice

import android.Manifest
import android.app.Activity
import android.content.Context
import android.content.pm.PackageManager
import android.os.Build
import android.os.Bundle
import android.widget.Toast
import androidx.core.app.ActivityCompat
import androidx.core.content.ContextCompat

/**
 * Trampolim transparente usado pelo teclado (um serviço, que não pode pedir
 * permissões) para solicitar `RECORD_AUDIO` com o diálogo do sistema.
 */
class ModuVoicePermissionActivity : Activity() {
    override fun onCreate(savedInstanceState: Bundle?) {
        super.onCreate(savedInstanceState)
        if (Build.VERSION.SDK_INT < Build.VERSION_CODES.M ||
            ContextCompat.checkSelfPermission(this, Manifest.permission.RECORD_AUDIO) ==
            PackageManager.PERMISSION_GRANTED
        ) {
            finish()
            return
        }
        ActivityCompat.requestPermissions(
            this,
            arrayOf(Manifest.permission.RECORD_AUDIO),
            REQUEST_CODE,
        )
    }

    override fun onRequestPermissionsResult(
        requestCode: Int,
        permissions: Array<out String>,
        grantResults: IntArray,
    ) {
        super.onRequestPermissionsResult(requestCode, permissions, grantResults)
        if (requestCode == REQUEST_CODE) {
            val granted = grantResults.firstOrNull() == PackageManager.PERMISSION_GRANTED
            val message = if (granted) {
                "Microfone liberado — toque no microfone para ditar"
            } else {
                "Sem permissão de microfone a voz offline não funciona"
            }
            Toast.makeText(this, message, Toast.LENGTH_SHORT).show()
            finish()
        }
    }

    override fun onPause() {
        super.onPause()
        // se o usuário sair do diálogo sem responder, a tela some do caminho
        if (!isFinishing && Build.VERSION.SDK_INT >= Build.VERSION_CODES.M) {
            finish()
        }
    }

    companion object {
        private const val REQUEST_CODE = 4210

        fun needsPermission(context: Context): Boolean =
            ContextCompat.checkSelfPermission(context, Manifest.permission.RECORD_AUDIO) !=
                PackageManager.PERMISSION_GRANTED
    }
}
