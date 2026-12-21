package com.example.fridgefriend

import com.example.fridgefriend.data.image.FoodImageDecoder
import com.example.fridgefriend.data.image.FreshnessImageAnalyzer
import com.example.fridgefriend.domain.freshness.FreshnessAssessment
import com.example.fridgefriend.domain.freshness.FreshnessMessageMapper
import com.example.fridgefriend.domain.freshness.SupportedFood
import android.Manifest
import android.content.Intent
import android.content.pm.PackageManager
import android.graphics.Bitmap
import android.graphics.Matrix
import android.net.Uri
import android.os.Bundle
import android.util.Log
import android.view.Surface
import android.view.View
import android.widget.Button
import android.widget.ImageView
import android.widget.TextView
import android.widget.Toast
import androidx.activity.result.contract.ActivityResultContracts
import androidx.appcompat.app.AppCompatActivity
import androidx.appcompat.app.AlertDialog
import androidx.camera.core.CameraSelector
import androidx.camera.core.ImageCapture
import androidx.camera.core.ImageCaptureException
import androidx.camera.core.Preview
import androidx.camera.lifecycle.ProcessCameraProvider
import androidx.camera.view.PreviewView
import androidx.core.content.ContextCompat
import androidx.core.graphics.scale
import org.tensorflow.lite.DataType
import org.tensorflow.lite.Interpreter
import java.io.File
import java.io.FileInputStream
import java.nio.ByteBuffer
import java.nio.ByteOrder
import java.util.concurrent.ExecutorService
import java.util.concurrent.Executors

class CameraActivity : AppCompatActivity() {

    companion object {
        private const val TAG = "FridgeFriend"
        private const val DEFAULT_IMAGE_SIZE = 128
        const val EXTRA_DETECTED_FOOD = "detected_food"
    }

    private lateinit var previewView: PreviewView
    private lateinit var captureButton: Button
    private lateinit var galleryButton: Button
    private lateinit var resultText: TextView
    private lateinit var capturedFoodImage: ImageView
    private lateinit var useFoodButton: Button

    private var imageCapture: ImageCapture? = null
    private var cameraProvider: ProcessCameraProvider? = null
    private lateinit var cameraExecutor: ExecutorService

    private var foodInterpreters: List<Interpreter> = emptyList()
    private var foodLabels: List<String> = emptyList()
    private var modelInputSize = DEFAULT_IMAGE_SIZE
    private var minimumFoodConfidence = 0.5f
    private var modelStatus = ""
    private var detectedFoodName: String? = null
    private var freshnessAnalyzer: FreshnessImageAnalyzer? = null
    private var freshnessLoadAttempted = false

    @Volatile
    private var isAnalysing = false

    private data class FoodRecognition(val message: String, val foodName: String?)

    // ---------------------------------------------------------------------
    // Activity result launchers
    // ---------------------------------------------------------------------

    private val permissionLauncher =
        registerForActivityResult(ActivityResultContracts.RequestPermission()) { granted ->
            if (granted) {
                startCamera()
            } else {
                resultText.setText(R.string.camera_permission_denied)
                Toast.makeText(this, R.string.allow_camera_permission, Toast.LENGTH_LONG).show()
            }
        }

    private val galleryLauncher =
        registerForActivityResult(ActivityResultContracts.GetContent()) { uri: Uri? ->
            if (uri != null) analyseGalleryImage(uri)
        }

    // ---------------------------------------------------------------------
    // Lifecycle
    // ---------------------------------------------------------------------

    override fun onCreate(savedInstanceState: Bundle?) {
        super.onCreate(savedInstanceState)
        setContentView(R.layout.activity_camera)

        // 1. Find all views FIRST
        previewView = findViewById(R.id.previewView)
        captureButton = findViewById(R.id.btnCapture)
        galleryButton = findViewById(R.id.btnGallery)
        resultText = findViewById(R.id.txtResult)
        capturedFoodImage = findViewById(R.id.imgCapturedFood)
        useFoodButton = findViewById(R.id.btnUseFood)

        cameraExecutor = Executors.newSingleThreadExecutor()

        previewView.implementationMode = PreviewView.ImplementationMode.COMPATIBLE
        previewView.scaleType = PreviewView.ScaleType.FILL_CENTER

        capturedFoodImage.visibility = View.GONE
        useFoodButton.visibility = View.GONE
        captureButton.isEnabled = false
        galleryButton.isEnabled = true

        // 2. THEN set the click listeners (only once)
        captureButton.setOnClickListener {
            Log.d(TAG, "CAPTURE CLICKED")
            takePhoto()
        }

        galleryButton.setOnClickListener {
            Log.d(TAG, "GALLERY CLICKED")
            galleryLauncher.launch("image/*")
        }

        useFoodButton.setOnClickListener {
            detectedFoodName?.let { foodName ->
                setResult(RESULT_OK, Intent().putExtra(EXTRA_DETECTED_FOOD, foodName))
                finish()
            }
        }

        resultText.setText(R.string.loading_food_model)
        loadFoodModel()

        checkCameraPermission()
    }

    override fun onDestroy() {
        cameraProvider?.unbindAll()
        imageCapture = null

        if (::cameraExecutor.isInitialized) {
            cameraExecutor.execute {
                freshnessAnalyzer?.close()
                freshnessAnalyzer = null
                foodInterpreters.forEach(Interpreter::close)
                foodInterpreters = emptyList()
            }
            cameraExecutor.shutdown()
        }

        super.onDestroy()
    }

    // ---------------------------------------------------------------------
    // Model loading
    // ---------------------------------------------------------------------

    private fun loadFoodModel() {
        val newInterpreters = mutableListOf<Interpreter>()

        try {
            val modelAssets = listOf(
                "fridgefriend_food_model_large.tflite",
                "fridgefriend_food_model_efficientnet.tflite"
            )
            for (modelAsset in modelAssets) {
                val modelBytes = assets.open(modelAsset).use { it.readBytes() }
                require(modelBytes.isNotEmpty()) { "Food model $modelAsset is empty." }
                val modelBuffer = ByteBuffer
                    .allocateDirect(modelBytes.size)
                    .order(ByteOrder.nativeOrder())
                modelBuffer.put(modelBytes)
                modelBuffer.rewind()
                newInterpreters += Interpreter(
                    modelBuffer,
                    Interpreter.Options().setNumThreads(2)
                )
            }

            val labels = assets
                .open(getString(R.string.food_labels_asset))
                .bufferedReader()
                .use { reader ->
                    reader.readLines().map { it.trim() }.filter { it.isNotEmpty() }
                }
            require(labels.isNotEmpty()) { "Food labels file is empty." }

            // Read the input size from the model instead of hard-coding it
            val inputShape = newInterpreters.first().getInputTensor(0).shape()
            require(
                inputShape.size == 4 &&
                        inputShape[0] == 1 &&
                        inputShape[3] == 3 &&
                        inputShape[1] == inputShape[2]
            ) {
                "Unexpected model input shape: ${inputShape.contentToString()}"
            }

            val outputShape = newInterpreters.first().getOutputTensor(0).shape()
            require(outputShape.size == 2 && outputShape[0] == 1) {
                "Unexpected model output shape: ${outputShape.contentToString()}"
            }
            val outputClasses = outputShape.last()
            require(labels.size == outputClasses) {
                "Model has $outputClasses classes, but labels file has ${labels.size} labels."
            }

            require(newInterpreters.all { interpreter ->
                interpreter.getInputTensor(0).shape().contentEquals(inputShape) &&
                    interpreter.getOutputTensor(0).shape().contentEquals(outputShape) &&
                    interpreter.getOutputTensor(0).dataType() == DataType.FLOAT32
            }) {
                "Food ensemble models have incompatible input/output tensors."
            }

            minimumFoodConfidence = assets
                .open("food_model_config.txt")
                .bufferedReader()
                .useLines { lines ->
                    lines.firstOrNull { it.startsWith("minimum_confidence=") }
                        ?.substringAfter('=')
                        ?.toFloatOrNull()
                } ?: throw IllegalArgumentException("Food model confidence setting is missing.")
            require(minimumFoodConfidence in 0f..1f) {
                "Food model confidence setting must be between 0 and 1."
            }

            modelInputSize = inputShape[1]
            foodInterpreters = newInterpreters.toList()
            foodLabels = labels
            modelStatus = getString(R.string.food_model_loaded)

            Log.d(
                TAG,
                "${foodInterpreters.size}-model food ensemble loaded. " +
                    "Input size=$modelInputSize, labels=$foodLabels"
            )

        } catch (e: Throwable) {
            // Throwable also catches UnsatisfiedLinkError / NoClassDefFoundError from TFLite
            newInterpreters.forEach(Interpreter::close)
            foodInterpreters = emptyList()
            foodLabels = emptyList()
            modelStatus = getString(R.string.food_model_unavailable)

            Log.e(TAG, "Food model loading failed.", e)
            Toast.makeText(
                this,
                getString(R.string.food_model_unavailable_toast),
                Toast.LENGTH_LONG
            ).show()
        }
    }

    // ---------------------------------------------------------------------
    // Camera
    // ---------------------------------------------------------------------

    private fun checkCameraPermission() {
        if (ContextCompat.checkSelfPermission(this, Manifest.permission.CAMERA)
            == PackageManager.PERMISSION_GRANTED
        ) {
            startCamera()
        } else {
            permissionLauncher.launch(Manifest.permission.CAMERA)
        }
    }

    private fun startCamera() {
        resultText.setText(R.string.camera_starting)
        captureButton.isEnabled = false

        val cameraProviderFuture = ProcessCameraProvider.getInstance(this)

        cameraProviderFuture.addListener({
            try {
                val provider = cameraProviderFuture.get()
                cameraProvider = provider

                val preview = Preview.Builder().build()
                preview.setSurfaceProvider(previewView.surfaceProvider)

                val rotation = previewView.display?.rotation ?: Surface.ROTATION_0

                val capture = ImageCapture.Builder()
                    .setCaptureMode(ImageCapture.CAPTURE_MODE_MINIMIZE_LATENCY)
                    .setTargetRotation(rotation)
                    .build()

                // Prefer the back camera (Webcam0 in the emulator), fall back to front
                val cameraSelector = when {
                    provider.hasCamera(CameraSelector.DEFAULT_BACK_CAMERA) ->
                        CameraSelector.DEFAULT_BACK_CAMERA
                    provider.hasCamera(CameraSelector.DEFAULT_FRONT_CAMERA) ->
                        CameraSelector.DEFAULT_FRONT_CAMERA
                    else -> throw IllegalStateException(getString(R.string.no_camera_found))
                }

                provider.unbindAll()
                provider.bindToLifecycle(this, cameraSelector, preview, capture)

                imageCapture = capture

                // Photo capture works even when the food model is unavailable
                captureButton.isEnabled = true
                galleryButton.isEnabled = true

                resultText.text = if (foodInterpreters.isNotEmpty()) {
                    getString(R.string.camera_ready)
                } else {
                    getString(R.string.camera_ready_model_unavailable, modelStatus)
                }

                Log.d(TAG, "Camera started successfully.")

            } catch (e: Exception) {
                imageCapture = null
                captureButton.isEnabled = false

                resultText.setText(R.string.camera_error)
                Log.e(TAG, "Camera startup failed.", e)
                Toast.makeText(this, R.string.camera_error, Toast.LENGTH_LONG).show()
            }
        }, ContextCompat.getMainExecutor(this))
    }

    // ---------------------------------------------------------------------
    // Capture
    // ---------------------------------------------------------------------

    private fun takePhoto() {
        Log.d(TAG, "takePhoto() called. imageCapture=$imageCapture, isAnalysing=$isAnalysing")

        val capture = imageCapture
        if (capture == null) {
            Toast.makeText(this, R.string.camera_not_ready, Toast.LENGTH_SHORT).show()
            return
        }

        if (isAnalysing) return

        setAnalysisInProgress(true)
        capturedFoodImage.visibility = View.GONE
        resultText.setText(R.string.capturing_photo)

        val photoDirectory = File(filesDir, "food_photos")
        if (!photoDirectory.exists() && !photoDirectory.mkdirs()) {
            resultText.setText(R.string.photo_folder_error)
            setAnalysisInProgress(false)
            return
        }

        val photoFile = File(photoDirectory, "food_${System.currentTimeMillis()}.jpg")
        val outputOptions = ImageCapture.OutputFileOptions.Builder(photoFile).build()

        capture.takePicture(
            outputOptions,
            cameraExecutor,
            object : ImageCapture.OnImageSavedCallback {

                override fun onImageSaved(output: ImageCapture.OutputFileResults) {
                    Log.d(TAG, "Image saved: ${photoFile.absolutePath}")
                    try {
                        val bitmap = decodeBitmapFromFile(photoFile)
                            ?: throw IllegalStateException(getString(R.string.photo_read_error))
                        analyseBitmap(bitmap)
                    } catch (e: Exception) {
                        Log.e(TAG, "Photo processing failed.", e)
                        runOnUiThread {
                            resultText.setText(R.string.photo_processing_error)
                            setAnalysisInProgress(false)
                        }
                    }
                }

                override fun onError(exception: ImageCaptureException) {
                    Log.e(TAG, "Image capture failed. code=${exception.imageCaptureError}", exception)
                    runOnUiThread {
                        resultText.setText(R.string.image_capture_error)
                        setAnalysisInProgress(false)
                    }
                }
            }
        )
    }

    // Decode a saved photo, downsampled and corrected for EXIF rotation
    private fun decodeBitmapFromFile(file: File): Bitmap? = FoodImageDecoder.decode {
        FileInputStream(file)
    }

    // ---------------------------------------------------------------------
    // Gallery
    // ---------------------------------------------------------------------

    private fun analyseGalleryImage(uri: Uri) {
        if (isAnalysing) return

        setAnalysisInProgress(true)
        resultText.setText(R.string.loading_selected_image)

        cameraExecutor.execute {
            try {
                val bitmap = FoodImageDecoder.decode {
                    contentResolver.openInputStream(uri)
                }
                    ?: throw IllegalStateException(getString(R.string.selected_image_error))

                analyseBitmap(bitmap)

            } catch (e: Exception) {
                Log.e(TAG, "Gallery processing failed.", e)
                runOnUiThread {
                    resultText.setText(R.string.gallery_processing_error)
                    setAnalysisInProgress(false)
                }
            }
        }
    }

    // ---------------------------------------------------------------------
    // Analysis (runs on cameraExecutor)
    // ---------------------------------------------------------------------

    private fun analyseBitmap(bitmap: Bitmap) {
        try {
            val recognition =
                if (foodInterpreters.isNotEmpty()) {
                    recognizeFood(bitmap)
                } else {
                    FoodRecognition(
                        getString(R.string.photo_captured_model_unavailable, modelStatus),
                        null
                    )
                }

            val freshness = recognition.foodName?.let { name ->
                val food = SupportedFood.entries.find { it.displayName == name }
                if (food == null) null else assessFreshness(bitmap, food)
            }

            runOnUiThread {
                capturedFoodImage.setImageBitmap(bitmap)
                capturedFoodImage.visibility = View.VISIBLE
                detectedFoodName = recognition.foodName
                useFoodButton.visibility = if (detectedFoodName != null) View.VISIBLE else View.GONE
                resultText.text = recognition.message
                setAnalysisInProgress(false)
                if (freshness != null && !isFinishing && !isDestroyed) {
                    val message = FreshnessMessageMapper.map(freshness)
                    AlertDialog.Builder(this)
                        .setTitle(message.title)
                        .setMessage("${message.body}\n\n${message.action}\n\n${getString(R.string.freshness_experimental_note)}")
                        .setPositiveButton(android.R.string.ok, null)
                        .show()
                }
                if (foodInterpreters.isNotEmpty() && recognition.foodName == null) {
                    Toast.makeText(this, R.string.food_not_confident_toast, Toast.LENGTH_LONG).show()
                }
            }

        } catch (e: Exception) {
            Log.e(TAG, "Food recognition failed.", e)
            runOnUiThread {
                capturedFoodImage.setImageBitmap(bitmap)
                capturedFoodImage.visibility = View.VISIBLE
                detectedFoodName = null
                useFoodButton.visibility = View.GONE
                resultText.setText(R.string.food_analysis_error)
                setAnalysisInProgress(false)
            }
        }
    }

    private fun loadFreshnessAnalyzer(): FreshnessImageAnalyzer? {
        if (!freshnessLoadAttempted) {
            freshnessLoadAttempted = true
            freshnessAnalyzer = try {
                FreshnessImageAnalyzer(applicationContext)
            } catch (e: Exception) {
                Log.w(TAG, "Freshness model unavailable", e)
                null
            }
        }
        return freshnessAnalyzer
    }

    private fun assessFreshness(bitmap: Bitmap, food: SupportedFood): FreshnessAssessment {
        return try {
            loadFreshnessAnalyzer()?.assess(bitmap, food) ?: FreshnessAssessment.UnsupportedFood
        } catch (e: Exception) {
            Log.w(TAG, "Freshness assessment failed", e)
            FreshnessAssessment.NeedsRetake(com.example.fridgefriend.domain.freshness.RetakeReason.UNCERTAIN_CONDITION)
        }
    }

    private fun recognizeFood(bitmap: Bitmap): FoodRecognition {
        val interpreters = foodInterpreters
        check(interpreters.isNotEmpty()) { "Food models are not loaded." }

        val size = modelInputSize
        val cropSize = minOf(bitmap.width, bitmap.height)
        val cropLeft = (bitmap.width - cropSize) / 2
        val cropTop = (bitmap.height - cropSize) / 2
        val squareCrop = Bitmap.createBitmap(bitmap, cropLeft, cropTop, cropSize, cropSize)
        val outputClasses = interpreters.first().getOutputTensor(0).shape().last()
        val rotatedPredictions = ArrayList<FloatArray>(4 * interpreters.size)
        try {
            // A produce item may be held or photographed at any angle. Run the
            // four exact quarter-turn views of the same square crop and average
            // their scores so the label does not depend on portrait orientation.
            for (degrees in intArrayOf(0, 90, 180, 270)) {
                val rotatedBitmap = if (degrees == 0) {
                    squareCrop
                } else {
                    val matrix = Matrix().apply { postRotate(degrees.toFloat()) }
                    Bitmap.createBitmap(
                        squareCrop,
                        0,
                        0,
                        cropSize,
                        cropSize,
                        matrix,
                        true
                    )
                }
                val resizedBitmap = if (rotatedBitmap.width == size) {
                    rotatedBitmap
                } else {
                    rotatedBitmap.scale(size, size)
                }

                try {
                    val pixels = IntArray(size * size)
                    resizedBitmap.getPixels(pixels, 0, size, 0, 0, size, size)

                    for (interpreter in interpreters) {
                        val inputType = interpreter.getInputTensor(0).dataType()
                        val bytesPerChannel = when (inputType) {
                            DataType.FLOAT32 -> Float.SIZE_BYTES
                            DataType.UINT8 -> 1
                            else -> throw IllegalStateException(
                                "Unsupported model input type: $inputType"
                            )
                        }
                        val inputBuffer = ByteBuffer
                            .allocateDirect(size * size * 3 * bytesPerChannel)
                            .order(ByteOrder.nativeOrder())
                        for (pixel in pixels) {
                            val red = (pixel shr 16) and 0xFF
                            val green = (pixel shr 8) and 0xFF
                            val blue = pixel and 0xFF
                            when (inputType) {
                                DataType.FLOAT32 -> {
                                    inputBuffer.putFloat(red.toFloat())
                                    inputBuffer.putFloat(green.toFloat())
                                    inputBuffer.putFloat(blue.toFloat())
                                }
                                DataType.UINT8 -> {
                                    inputBuffer.put(red.toByte())
                                    inputBuffer.put(green.toByte())
                                    inputBuffer.put(blue.toByte())
                                }
                                else -> error("Unsupported model input type: $inputType")
                            }
                        }
                        inputBuffer.rewind()
                        val prediction = Array(1) { FloatArray(outputClasses) }
                        interpreter.run(inputBuffer, prediction)
                        rotatedPredictions += prediction[0]
                    }
                } finally {
                    if (resizedBitmap !== rotatedBitmap) resizedBitmap.recycle()
                    if (rotatedBitmap !== squareCrop) rotatedBitmap.recycle()
                }
            }
        } finally {
            if (squareCrop !== bitmap) squareCrop.recycle()
        }

        val probabilities = FoodPredictionSelector.averageRotatedPredictions(rotatedPredictions)
            ?: throw IllegalStateException("The model returned inconsistent rotated predictions.")

        val standardMatch = FoodPredictionSelector.select(
            foodLabels,
            probabilities,
            minimumFoodConfidence
        )
        val match = standardMatch ?: try {
            val analyzer = loadFreshnessAnalyzer()
            val perModel = interpreters.indices.map { modelIndex ->
                checkNotNull(FoodPredictionSelector.averageRotatedPredictions(
                    rotatedPredictions.filterIndexed { index, _ -> index % interpreters.size == modelIndex }
                ))
            }
            if (analyzer == null) null else FoodPredictionSelector.resolveWithJointEvidence(
                foodLabels, perModel, analyzer.foods.map { it.displayName }, analyzer.predict(bitmap)
            )
        } catch (e: Exception) {
            Log.w(TAG, "Joint identity resolution failed", e)
            null
        } ?: return FoodRecognition(getString(R.string.food_not_confident), null)

        return FoodRecognition(
            getString(R.string.food_detected_confidence, match.foodName, match.confidence * 100f),
            match.foodName
        )
    }

    // ---------------------------------------------------------------------
    // UI state
    // ---------------------------------------------------------------------

    private fun setAnalysisInProgress(inProgress: Boolean) {
        isAnalysing = inProgress
        captureButton.isEnabled = !inProgress && imageCapture != null
        galleryButton.isEnabled = !inProgress
    }
}
