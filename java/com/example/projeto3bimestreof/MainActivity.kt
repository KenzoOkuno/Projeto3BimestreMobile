package com.example.projeto3bimestreof

import android.Manifest
import android.content.Intent
import android.content.pm.PackageManager
import android.graphics.Bitmap
import android.os.Bundle
import android.provider.MediaStore
import android.speech.tts.TextToSpeech
import android.util.Log
import android.widget.Button
import android.widget.ImageView
import android.widget.TextView
import android.widget.Toast
import androidx.activity.result.contract.ActivityResultContracts
import androidx.appcompat.app.AppCompatActivity
import androidx.core.content.ContextCompat
import com.example.projeto3bimestreof.R
import com.google.mlkit.vision.common.InputImage
import com.google.mlkit.vision.text.TextRecognition
import com.google.mlkit.vision.text.latin.TextRecognizerOptions
import java.util.Locale

class MainActivity : AppCompatActivity(), TextToSpeech.OnInitListener {

    private lateinit var imageView: ImageView
    private lateinit var textViewResult: TextView
    private lateinit var buttonCapture: Button
    private lateinit var textToSpeech: TextToSpeech

    private val CAMERA_PERMISSION_CODE = 100
    private val PICK_IMAGE_CODE = 101

    private val cameraPermissionRequest = registerForActivityResult(
        ActivityResultContracts.RequestPermission()
    ) { isGranted ->
        if (isGranted) {
            openCamera()
        } else {
            Toast.makeText(this, "Permissão da câmera é necessária para usar este recurso", Toast.LENGTH_SHORT).show()
        }
    }

    override fun onCreate(savedInstanceState: Bundle?) {
        super.onCreate(savedInstanceState)
        setContentView(R.layout.activity_main)

        imageView = findViewById(R.id.imageView)
        textViewResult = findViewById(R.id.textViewResult)
        buttonCapture = findViewById(R.id.buttonCapture)

        // Inicializa o TextToSpeech
        textToSpeech = TextToSpeech(this, this)

        buttonCapture.setOnClickListener {
            checkCameraPermission()
        }
    }

    private fun checkCameraPermission() {
        if (ContextCompat.checkSelfPermission(this, Manifest.permission.CAMERA)
            == PackageManager.PERMISSION_GRANTED) {
            openCamera()
        } else {
            cameraPermissionRequest.launch(Manifest.permission.CAMERA)
        }
    }

    private fun openCamera() {
        val takePictureIntent = Intent(MediaStore.ACTION_IMAGE_CAPTURE)
        if (takePictureIntent.resolveActivity(packageManager) != null) {
            startActivityForResult(takePictureIntent, PICK_IMAGE_CODE)
        } else {
            Toast.makeText(this, "Nenhum aplicativo de câmera encontrado", Toast.LENGTH_SHORT).show()
        }
    }

    override fun onActivityResult(requestCode: Int, resultCode: Int, data: Intent?) {
        super.onActivityResult(requestCode, resultCode, data)
        if (requestCode == PICK_IMAGE_CODE && resultCode == RESULT_OK) {
            val imageBitmap = data?.extras?.get("data") as? Bitmap
            if (imageBitmap != null) {
                imageView.setImageBitmap(imageBitmap)
                processImageForText(imageBitmap)
            }
        }
    }

    private fun processImageForText(bitmap: Bitmap) {
        val image = InputImage.fromBitmap(bitmap, 0)
        // Inicializa o cliente de reconhecimento de texto com as opções padrão
        val recognizer = TextRecognition.getClient(TextRecognizerOptions.DEFAULT_OPTIONS)

        textViewResult.text = "Processando imagem..."
        buttonCapture.isEnabled = false

        recognizer.process(image)
            .addOnSuccessListener { visionText ->
                val text = visionText.text
                if (text.isNotEmpty()) {
                    textViewResult.text = text
                    // Lendo o texto em voz alta
                    textToSpeech.speak(text, TextToSpeech.QUEUE_FLUSH, Bundle(), "fala1")
                } else {
                    textViewResult.text = "Nenhum texto encontrado na imagem."
                    textToSpeech.speak("Nenhum texto encontrado na imagem.", TextToSpeech.QUEUE_FLUSH, Bundle(), "fala2")
                }
                buttonCapture.isEnabled = true
            }
            .addOnFailureListener { e ->
                textViewResult.text = "Erro ao processar imagem: ${e.message}"
                textToSpeech.speak("Ocorreu um erro ao processar a imagem.", TextToSpeech.QUEUE_FLUSH, Bundle(), "fala3")
                Log.e("LeitorDeTexto", "Erro no reconhecimento de texto", e)
                buttonCapture.isEnabled = true
            }
    }

    // Inicialização do TextToSpeech
    override fun onInit(status: Int) {
        if (status == TextToSpeech.SUCCESS) {
            val result = textToSpeech.setLanguage(Locale("pt", "BR")) // Define o idioma para português do Brasil

            if (result == TextToSpeech.LANG_MISSING_DATA || result == TextToSpeech.LANG_NOT_SUPPORTED) {
                Log.e("TTS", "Idioma não suportado ou dados ausentes.")
                Toast.makeText(this, "Idioma do Text-to-Speech não suportado. Verifique as configurações do sistema.", Toast.LENGTH_LONG).show()
            }
        } else {
            Log.e("TTS", "Falha na inicialização do TextToSpeech.")
        }
    }

    // Libera os recursos do TextToSpeech quando a atividade é destruída
    override fun onDestroy() {
        if (::textToSpeech.isInitialized) {
            textToSpeech.stop()
            textToSpeech.shutdown()
        }
        super.onDestroy()
    }
}