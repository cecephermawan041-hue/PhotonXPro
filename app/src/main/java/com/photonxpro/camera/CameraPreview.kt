package com.photonxpro.camera

import android.content.ContentValues
import android.content.Context
import android.graphics.ImageFormat
import android.hardware.camera2.*
import android.media.ImageReader
import android.os.Environment
import android.os.Handler
import android.os.HandlerThread
import android.provider.MediaStore
import android.util.Size
import android.view.Surface
import android.view.SurfaceHolder
import android.view.SurfaceView
import java.text.SimpleDateFormat
import java.util.Date
import java.util.Locale

class CameraPreview(context: Context) : SurfaceView(context),
    SurfaceHolder.Callback {

    private var camera: CameraDevice? = null
    private var session: CameraCaptureSession? = null
    private var imageReader: ImageReader? = null
    private var handlerThread: HandlerThread? = null
    private var handler: Handler? = null
    private var cameraId: String? = null
    private var photoSize: Size? = null

    var onStatus: ((String) -> Unit)? = null

    init {
        holder.addCallback(this)
    }

    override fun surfaceCreated(holder: SurfaceHolder) {
        startCameraThread()
        openCamera()
    }

    private fun startCameraThread() {
        handlerThread = HandlerThread("PhotonCamera").also {
            it.start()
            handler = Handler(it.looper)
        }
    }

    private fun openCamera() {
        try {
            val manager = context.getSystemService(
                Context.CAMERA_SERVICE
            ) as CameraManager

            cameraId = manager.cameraIdList.firstOrNull {
                manager.getCameraCharacteristics(it).get(
                    CameraCharacteristics.LENS_FACING
                ) == CameraCharacteristics.LENS_FACING_BACK
            } ?: return

            val characteristics =
                manager.getCameraCharacteristics(cameraId!!)

            val map = characteristics.get(
                CameraCharacteristics.SCALER_STREAM_CONFIGURATION_MAP
            )

            photoSize = map?.getOutputSizes(ImageFormat.JPEG)
                ?.maxByOrNull { it.width.toLong() * it.height }

            val size = photoSize ?: Size(1920, 1080)

            imageReader = ImageReader.newInstance(
                size.width,
                size.height,
                ImageFormat.JPEG,
                2
            )

            imageReader?.setOnImageAvailableListener({ reader ->
                val image = reader.acquireNextImage() ?: return@setOnImageAvailableListener
                try {
                    val buffer = image.planes[0].buffer
                    val bytes = ByteArray(buffer.remaining())
                    buffer.get(bytes)
                    savePhoto(bytes)
                } catch (e: Exception) {
                    onStatus?.invoke("Gagal menyimpan foto: ${e.message}")
                } finally {
                    image.close()
                }
            }, handler)

            if (context.checkSelfPermission(
                    android.Manifest.permission.CAMERA
                ) == android.content.pm.PackageManager.PERMISSION_GRANTED
            ) {
                manager.openCamera(
                    cameraId!!,
                    object : CameraDevice.StateCallback() {
                        override fun onOpened(device: CameraDevice) {
                            camera = device
                            startPreview()
                        }

                        override fun onDisconnected(device: CameraDevice) {
                            device.close()
                            camera = null
                        }

                        override fun onError(
                            device: CameraDevice,
                            error: Int
                        ) {
                            device.close()
                            camera = null
                            onStatus?.invoke("Kamera mengalami kesalahan: $error")
                        }
                    },
                    handler
                )
            }
        } catch (e: Exception) {
            onStatus?.invoke("Kamera gagal dibuka: ${e.message}")
        }
    }

    private fun startPreview() {
        val device = camera ?: return
        val previewSurface = holder.surface
        val photoSurface = imageReader?.surface ?: return

        try {
            val request = device.createCaptureRequest(
                CameraDevice.TEMPLATE_PREVIEW
            ).apply {
                addTarget(previewSurface)
                set(
                    CaptureRequest.CONTROL_MODE,
                    CaptureRequest.CONTROL_MODE_AUTO
                )
                set(
                    CaptureRequest.CONTROL_AF_MODE,
                    CaptureRequest.CONTROL_AF_MODE_CONTINUOUS_PICTURE
                )
            }

            device.createCaptureSession(
                listOf(previewSurface, photoSurface),
                object : CameraCaptureSession.StateCallback() {
                    override fun onConfigured(
                        cameraSession: CameraCaptureSession
                    ) {
                        session = cameraSession
                        try {
                            cameraSession.setRepeatingRequest(
                                request.build(),
                                null,
                                handler
                            )
                            onStatus?.invoke("Kamera siap")
                        } catch (e: Exception) {
                            onStatus?.invoke("Preview gagal: ${e.message}")
                        }
                    }

                    override fun onConfigureFailed(
                        cameraSession: CameraCaptureSession
                    ) {
                        onStatus?.invoke("Konfigurasi kamera gagal")
                        cameraSession.close()
                    }
                },
                handler
            )
        } catch (e: Exception) {
            onStatus?.invoke("Preview gagal: ${e.message}")
        }
    }

    fun takePhoto() {
        val device = camera
        val cameraSession = session
        val target = imageReader?.surface

        if (device == null || cameraSession == null || target == null) {
            onStatus?.invoke("Kamera belum siap")
            return
        }

        try {
            val request = device.createCaptureRequest(
                CameraDevice.TEMPLATE_STILL_CAPTURE
            ).apply {
                addTarget(target)
                set(
                    CaptureRequest.CONTROL_MODE,
                    CaptureRequest.CONTROL_MODE_AUTO
                )
                set(
                    CaptureRequest.CONTROL_AF_MODE,
                    CaptureRequest.CONTROL_AF_MODE_CONTINUOUS_PICTURE
                )
                set(
                    CaptureRequest.JPEG_ORIENTATION,
                    90
                )
            }

            cameraSession.capture(
                request.build(),
                object : CameraCaptureSession.CaptureCallback() {
                    override fun onCaptureCompleted(
                        session: CameraCaptureSession,
                        request: CaptureRequest,
                        result: TotalCaptureResult
                    ) {
                        onStatus?.invoke("Foto berhasil diambil")
                    }

                    override fun onCaptureFailed(
                        session: CameraCaptureSession,
                        request: CaptureRequest,
                        failure: CaptureFailure
                    ) {
                        onStatus?.invoke("Pengambilan foto gagal")
                    }
                },
                handler
            )
        } catch (e: Exception) {
            onStatus?.invoke("Gagal mengambil foto: ${e.message}")
        }
    }

    private fun savePhoto(bytes: ByteArray) {
        try {
            val name = "PHOTON_" +
                SimpleDateFormat(
                    "yyyyMMdd_HHmmss",
                    Locale.US
                ).format(Date()) + ".jpg"

            val values = ContentValues().apply {
                put(MediaStore.Images.Media.DISPLAY_NAME, name)
                put(MediaStore.Images.Media.MIME_TYPE, "image/jpeg")
                put(
                    MediaStore.Images.Media.RELATIVE_PATH,
                    Environment.DIRECTORY_PICTURES + "/PHOTON X PRO"
                )
            }

            val uri = context.contentResolver.insert(
                MediaStore.Images.Media.EXTERNAL_CONTENT_URI,
                values
            ) ?: throw Exception("Galeri tidak menerima foto")

            context.contentResolver.openOutputStream(uri)?.use {
                it.write(bytes)
            } ?: throw Exception("Tidak bisa menulis foto")

            onStatus?.invoke("Foto tersimpan di Galeri")
        } catch (e: Exception) {
            onStatus?.invoke("Gagal menyimpan foto: ${e.message}")
        }
    }

    override fun surfaceChanged(
        holder: SurfaceHolder,
        format: Int,
        width: Int,
        height: Int
    ) {}

    override fun surfaceDestroyed(holder: SurfaceHolder) {
        session?.close()
        camera?.close()
        imageReader?.close()

        session = null
        camera = null
        imageReader = null

        handlerThread?.quitSafely()
        handlerThread = null
        handler = null
    }
}
