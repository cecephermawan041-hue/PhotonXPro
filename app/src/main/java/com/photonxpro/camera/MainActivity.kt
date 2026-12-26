package com.photonxpro.camera

import android.Manifest
import android.app.Activity
import android.content.pm.PackageManager
import android.graphics.Color
import android.os.Bundle
import android.view.Gravity
import android.view.View
import android.view.ViewGroup
import android.widget.Button
import android.widget.LinearLayout
import android.widget.TextView

class MainActivity : Activity() {

    private lateinit var info: TextView
    private lateinit var layout: LinearLayout
    private lateinit var cameraArea: LinearLayout
    private var preview: CameraPreview? = null

    private fun dp(value: Int): Int =
        (value * resources.displayMetrics.density).toInt()

    override fun onCreate(savedInstanceState: Bundle?) {
        super.onCreate(savedInstanceState)
        window.statusBarColor = Color.rgb(8, 11, 16)
        window.navigationBarColor = Color.rgb(8, 11, 16)

        layout = LinearLayout(this).apply {
            orientation = LinearLayout.VERTICAL
            setBackgroundColor(Color.rgb(8, 11, 16))
        }

        val header = LinearLayout(this).apply {
            orientation = LinearLayout.VERTICAL
            setPadding(dp(20), dp(16), dp(20), dp(14))
        }

        val title = TextView(this).apply {
            text = "PHOTON X PRO"
            textSize = 23f
            setTextColor(Color.WHITE)
            setTypeface(null, android.graphics.Typeface.BOLD)
        }

        info = TextView(this).apply {
            text = "PRO CAMERA • VERSION 2.0"
            textSize = 11f
            setTextColor(Color.rgb(0, 229, 255))
            setPadding(0, dp(5), 0, 0)
        }

        header.addView(title)
        header.addView(info)
        layout.addView(header)

        cameraArea = LinearLayout(this).apply {
            orientation = LinearLayout.VERTICAL
            setBackgroundColor(Color.BLACK)
        }

        layout.addView(
            cameraArea,
            LinearLayout.LayoutParams(
                ViewGroup.LayoutParams.MATCH_PARENT,
                0,
                1f
            )
        )

        val controls = LinearLayout(this).apply {
            orientation = LinearLayout.HORIZONTAL
            gravity = Gravity.CENTER
            setPadding(dp(10), dp(14), dp(10), dp(24))
        }

        controls.addView(makeButton("FOTO") {
            preview?.takePhoto()
        })

        controls.addView(makeButton("FLASH") {
            info.text = "FLASH: PENGATURAN KAMERA"
        })

        controls.addView(makeButton("GALERI") {
            val intent = android.content.Intent(
                android.content.Intent.ACTION_VIEW
            ).apply {
                type = "image/*"
                data = android.provider.MediaStore.Images.Media.EXTERNAL_CONTENT_URI
            }
            try {
                startActivity(intent)
            } catch (_: Exception) {
                info.text = "GALERI TIDAK TERSEDIA"
            }
        })

        layout.addView(controls)
        setContentView(layout)

        if (checkSelfPermission(Manifest.permission.CAMERA) ==
            PackageManager.PERMISSION_GRANTED) {
            showCamera()
        } else {
            requestPermissions(
                arrayOf(Manifest.permission.CAMERA),
                100
            )
        }
    }

    private fun makeButton(label: String, action: () -> Unit): Button {
        return Button(this).apply {
            text = label
            textSize = 11f
            setTextColor(Color.WHITE)
            setBackgroundColor(Color.rgb(0, 131, 151))
            isAllCaps = false
            setOnClickListener { action() }

            layoutParams = LinearLayout.LayoutParams(
                0,
                dp(52),
                1f
            ).apply {
                setMargins(dp(4), 0, dp(4), 0)
            }
        }
    }

    private fun showCamera() {
        if (preview != null) return

        try {
            val cameraPreview = CameraPreview(this)
            preview = cameraPreview
            cameraPreview.onStatus = { message ->
                runOnUiThread { info.text = message }
            }

            cameraArea.addView(
                cameraPreview,
                LinearLayout.LayoutParams(
                    ViewGroup.LayoutParams.MATCH_PARENT,
                    ViewGroup.LayoutParams.MATCH_PARENT
                )
            )

            info.text = "CAMERA • OPENING..."
        } catch (e: Exception) {
            info.text = "CAMERA ERROR: ${e.message}"
        }
    }

    override fun onRequestPermissionsResult(
        requestCode: Int,
        permissions: Array<out String>,
        grantResults: IntArray
    ) {
        super.onRequestPermissionsResult(
            requestCode,
            permissions,
            grantResults
        )

        if (requestCode == 100) {
            if (grantResults.isNotEmpty() &&
                grantResults[0] == PackageManager.PERMISSION_GRANTED) {
                showCamera()
            } else {
                info.text = "IZIN KAMERA BELUM DIBERIKAN"
            }
        }
    }

    override fun onDestroy() {
        preview = null
        super.onDestroy()
    }
}
