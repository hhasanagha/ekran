package az.gununekrani

import android.app.Activity
import android.app.WallpaperManager
import android.content.ComponentName
import android.content.Intent
import android.graphics.Color
import android.os.Bundle
import android.widget.Button
import android.widget.LinearLayout
import android.widget.TextView

class MainActivity : Activity() {
    override fun onCreate(savedInstanceState: Bundle?) {
        super.onCreate(savedInstanceState)
        val root = LinearLayout(this).apply {
            orientation = LinearLayout.VERTICAL
            setPadding(56, 140, 56, 56)
            setBackgroundColor(0xFF0B1B3A.toInt())
        }
        root.addView(TextView(this).apply {
            text = "Günün Ekranı"; textSize = 28f; setTextColor(Color.WHITE)
        })
        root.addView(TextView(this).apply {
            text = "Dizaynı seçin, sonra «Ekran kağızı təyin et» düyməsinə basın."
            textSize = 15f; setTextColor(0xCCFFFFFF.toInt()); setPadding(0, 24, 0, 48)
        })
        root.addView(btn("Şəbəkə dizaynı", SebekeService::class.java))
        root.addView(btn("Xalça dizaynı", XalcaService::class.java))
        setContentView(root)
    }

    private fun btn(label: String, cls: Class<*>) = Button(this).apply {
        text = label
        setOnClickListener { open(cls) }
    }

    private fun open(cls: Class<*>) {
        try {
            startActivity(Intent(WallpaperManager.ACTION_CHANGE_LIVE_WALLPAPER)
                .putExtra(WallpaperManager.EXTRA_LIVE_WALLPAPER_COMPONENT, ComponentName(this, cls)))
        } catch (e: Exception) {
            startActivity(Intent(WallpaperManager.ACTION_LIVE_WALLPAPER_CHOOSER))
        }
    }
}
