package com.photonxpro.camera

import android.app.Activity
import android.os.Bundle
import android.Manifest
import android.content.pm.PackageManager
import android.graphics.Color
import android.view.Gravity
import android.view.ViewGroup
import android.widget.TextView
import android.widget.LinearLayout
import android.widget.Button

class MainActivity : Activity() {

    private lateinit var layout: LinearLayout
    private lateinit var info: TextView
    private var preview: CameraPreview? = null

    override fun onCreate(savedInstanceState: Bundle?) {
        super.onCreate(savedInstanceState)
        createScreen()

        if (checkSelfPermission(Manifest.permission.CAMERA) ==
            PackageManager.PERMISSION_GRANTED
        ) {
            showCamera()
        } else {
            requestPermissions(
                arrayOf(Manifest.permission.CAMERA),
                100
            )
        }
    }

    private fun createScreen() {
        layout = LinearLayout(this).apply {
            orientation = LinearLayout.VERTICAL
            setBackgroundColor(Color.BLACK)
        }

        val title = TextView(this).apply {
            text = "PHOTON X PRO"
            textSize = 23f
            setTextColor(Color.CYAN)
            gravity = Gravity.CENTER
            setPadding(10, 12, 10, 12)
        }

        info = TextView(this).apply {
            text = "Menyiapkan kamera..."
            textSize = 14f
            setTextColor(Color.WHITE)
            gravity = Gravity.CENTER
            setPadding(8, 8, 8, 8)
        }

        val shutter = Button(this).apply {
            text = "●  AMBIL FOTO"
            textSize = 18f
            setOnClickListener {
                preview?.takePhoto()
                    ?: run {
                        info.text = "Kamera belum siap"
                    }
            }
        }

        layout.addView(title)
        layout.addView(info)
        layout.addView(
            shutter,
            LinearLayout.LayoutParams(
                ViewGroup.LayoutParams.MATCH_PARENT,
                ViewGroup.LayoutParams.WRAP_CONTENT
            )
        )

        setContentView(layout)
    }

    private fun showCamera() {
        if (preview != null) return

        try {
            val cameraPreview = CameraPreview(this)

            cameraPreview.onStatus = { message ->
                runOnUiThread {
                    info.text = message
                }
            }

            preview = cameraPreview

            layout.addView(
                cameraPreview,
                1,
                LinearLayout.LayoutParams(
                    ViewGroup.LayoutParams.MATCH_PARENT,
                    0,
                    1f
                )
            )

            info.text = "Kamera sedang dibuka..."
        } catch (e: Exception) {
            info.text = "Kamera gagal dibuka: ${e.message}"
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
                grantResults[0] == PackageManager.PERMISSION_GRANTED
            ) {
                showCamera()
            } else {
                info.text = "Izin kamera belum diberikan."
            }
        }
    }
}
